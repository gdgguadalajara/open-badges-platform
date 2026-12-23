package com.gdgguadalajara.storage.application;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.storage.model.ImageUsage;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ImageValidator {

    private static final int MAX_RASTER_BYTES = 2 * 1024 * 1024; // 2 MB
    private static final int MAX_SVG_BYTES = 512 * 1024; // 512 KB

    private static final int BADGE_MIN_PX = 256;
    private static final int BADGE_MAX_PX = 1024;

    private static final int LOGO_MIN_PX = 128;
    private static final int LOGO_MAX_PX = 1024;
    private static final double LOGO_MAX_ASPECT_RATIO = 3.0;

    private static final byte[] PNG_SIGNATURE = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private static final byte[] JPEG_SIGNATURE = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
    };

    private static final Set<String> FORBIDDEN_SVG_TAGS = Set.of(
            "script", "foreignobject", "iframe", "object", "embed", "applet", "meta", "link");

    /**
     * Validates image bytes by inspecting actual file headers (magic bytes / XML structure),
     * enforces file size and resolution limits, and returns the verified canonical MIME type.
     */
    public String run(byte[] bytes, ImageUsage usage) {
        if (bytes == null || bytes.length == 0)
            throw DomainException.badRequest("La imagen no puede estar vacía");

        if (hasSignature(bytes, PNG_SIGNATURE)) {
            validateRaster(bytes, "PNG", usage);
            return "image/png";
        }

        if (hasSignature(bytes, JPEG_SIGNATURE)) {
            if (usage == ImageUsage.BADGE)
                throw DomainException.badRequest(
                        "Las insignias deben estar en formato PNG o SVG para cumplir con Open Badges 2.0");
            validateRaster(bytes, "JPG/JPEG", usage);
            return "image/jpeg";
        }

        if (looksLikeSvg(bytes)) {
            if (usage == ImageUsage.AVATAR)
                throw DomainException.badRequest("La foto de perfil debe estar en formato PNG o JPG");
            validateSvg(bytes, usage);
            return "image/svg+xml";
        }

        var supported = switch (usage) {
            case BADGE -> "PNG o SVG";
            case AVATAR -> "PNG o JPG";
            case ORGANIZATION_LOGO -> "PNG, JPG o SVG";
        };
        throw DomainException.badRequest("Formato de archivo no soportado. Usa una imagen " + supported);
    }

    public String run(byte[] bytes, String ignoredDeclaredContentType) {
        return run(bytes, ImageUsage.BADGE);
    }

    private boolean hasSignature(byte[] bytes, byte[] signature) {
        if (bytes.length < signature.length)
            return false;
        for (int i = 0; i < signature.length; i++) {
            if (bytes[i] != signature[i])
                return false;
        }
        return true;
    }

    private boolean looksLikeSvg(byte[] bytes) {
        var prefixLen = Math.min(bytes.length, 512);
        var head = new String(bytes, 0, prefixLen, StandardCharsets.UTF_8).trim().toLowerCase(Locale.ROOT);
        if (head.startsWith("\uFEFF"))
            head = head.substring(1).trim();
        return head.startsWith("<svg") || (head.startsWith("<?xml") && head.contains("<svg"));
    }

    private void validateRaster(byte[] bytes, String formatName, ImageUsage usage) {
        if (bytes.length > MAX_RASTER_BYTES)
            throw DomainException.badRequest("La imagen es demasiado pesada (máximo 2 MB)");

        try {
            var img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img == null)
                throw DomainException.badRequest("El archivo " + formatName + " está corrupto o no es una imagen válida");

            checkDimensions(img.getWidth(), img.getHeight(), usage);
        } catch (Exception e) {
            handleException(e);
        }
    }

    private void validateSvg(byte[] bytes, ImageUsage usage) {
        if (bytes.length > MAX_SVG_BYTES)
            throw DomainException.badRequest("El archivo SVG es demasiado pesado (máximo 512 KB)");

        try {
            var dbf = DocumentBuilderFactory.newInstance();
            dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
            dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            dbf.setXIncludeAware(false);
            dbf.setExpandEntityReferences(false);

            var db = dbf.newDocumentBuilder();
            var doc = db.parse(new ByteArrayInputStream(bytes));
            var svg = doc.getDocumentElement();

            if (svg == null || !"svg".equalsIgnoreCase(svg.getLocalName() != null ? svg.getLocalName() : svg.getNodeName()))
                throw DomainException.badRequest("El archivo no es un SVG válido");

            checkSvgSafety(svg);

            double width = parseDimension(svg.getAttribute("width"));
            double height = parseDimension(svg.getAttribute("height"));

            if (width <= 0 || height <= 0) {
                String viewBox = svg.getAttribute("viewBox");
                if (viewBox != null && !viewBox.isBlank()) {
                    String[] parts = viewBox.trim().split("[\\s,]+");
                    if (parts.length == 4) {
                        width = Double.parseDouble(parts[2]);
                        height = Double.parseDouble(parts[3]);
                    }
                }
            }

            if (width <= 0 || height <= 0)
                throw DomainException.badRequest("El archivo SVG debe definir dimensiones (width/height o viewBox)");

            if (usage == ImageUsage.BADGE) {
                if (Math.abs(width - height) > 0.01)
                    throw DomainException.badRequest("La imagen de la insignia debe ser cuadrada (proporción 1:1)");
            } else {
                double ratio = Math.max(width, height) / Math.min(width, height);
                if (ratio > LOGO_MAX_ASPECT_RATIO)
                    throw DomainException.badRequest("La proporción del logotipo es demasiado alargada (máximo 3:1)");
            }
        } catch (Exception e) {
            handleException(e);
        }
    }

    private void checkSvgSafety(Element root) {
        NodeList nodes = root.getElementsByTagName("*");
        checkElementAttributes(root);
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node instanceof Element element) {
                String tagName = element.getNodeName().toLowerCase(Locale.ROOT);
                int colon = tagName.indexOf(':');
                if (colon >= 0)
                    tagName = tagName.substring(colon + 1);
                if (FORBIDDEN_SVG_TAGS.contains(tagName))
                    throw DomainException.badRequest("El archivo SVG contiene elementos no permitidos por seguridad");
                checkElementAttributes(element);
            }
        }
    }

    private void checkElementAttributes(Element element) {
        NamedNodeMap attrs = element.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Node attr = attrs.item(i);
            String name = attr.getNodeName().toLowerCase(Locale.ROOT);
            String value = attr.getNodeValue() != null ? attr.getNodeValue().trim().toLowerCase(Locale.ROOT) : "";
            if (name.startsWith("on"))
                throw DomainException.badRequest("El archivo SVG contiene eventos interactivos no permitidos");
            if ((name.equals("href") || name.endsWith(":href"))
                    && (value.startsWith("javascript:") || value.startsWith("data:text/html")))
                throw DomainException.badRequest("El archivo SVG contiene enlaces no permitidos por seguridad");
        }
    }

    private double parseDimension(String value) {
        if (value == null || value.isBlank())
            return 0;
        var cleaned = value.replaceAll("[^\\d.]", "");
        if (cleaned.isEmpty())
            return 0;
        return Double.parseDouble(cleaned);
    }

    private void checkDimensions(int width, int height, ImageUsage usage) {
        if (width <= 0 || height <= 0)
            throw DomainException.badRequest("Dimensiones de imagen inválidas");

        if (usage == ImageUsage.BADGE) {
            if (width < BADGE_MIN_PX || height < BADGE_MIN_PX)
                throw DomainException.badRequest(
                        "La resolución de la insignia es muy baja (mínimo " + BADGE_MIN_PX + "×" + BADGE_MIN_PX + " px)");
            if (width > BADGE_MAX_PX || height > BADGE_MAX_PX)
                throw DomainException.badRequest(
                        "La imagen excede el tamaño máximo permitido (" + BADGE_MAX_PX + "×" + BADGE_MAX_PX + " px)");
            if (width != height)
                throw DomainException.badRequest("La imagen de la insignia debe ser cuadrada (1:1)");
            return;
        }

        if (usage == ImageUsage.AVATAR) {
            if (width < LOGO_MIN_PX || height < LOGO_MIN_PX)
                throw DomainException.badRequest(
                        "La resolución de la foto de perfil es muy baja (mínimo " + LOGO_MIN_PX + "×" + LOGO_MIN_PX + " px)");
            if (width > LOGO_MAX_PX || height > LOGO_MAX_PX)
                throw DomainException.badRequest(
                        "La foto de perfil excede el tamaño máximo permitido (" + LOGO_MAX_PX + "×" + LOGO_MAX_PX + " px)");
            if (width != height)
                throw DomainException.badRequest("La foto de perfil debe ser cuadrada (proporción 1:1)");
            return;
        }

        if (width < LOGO_MIN_PX || height < LOGO_MIN_PX)
            throw DomainException.badRequest(
                    "La resolución del logotipo es muy baja (mínimo " + LOGO_MIN_PX + "×" + LOGO_MIN_PX + " px)");
        if (width > LOGO_MAX_PX || height > LOGO_MAX_PX)
            throw DomainException.badRequest(
                    "El logotipo excede el tamaño máximo permitido (" + LOGO_MAX_PX + "×" + LOGO_MAX_PX + " px)");
        double ratio = (double) Math.max(width, height) / Math.min(width, height);
        if (ratio > LOGO_MAX_ASPECT_RATIO)
            throw DomainException.badRequest("La proporción del logotipo es demasiado alargada (máximo 3:1)");
    }

    private void handleException(Exception e) {
        if (e instanceof DomainException domainException)
            throw domainException;
        throw DomainException.badRequest("Imagen inválida o malformada");
    }
}
