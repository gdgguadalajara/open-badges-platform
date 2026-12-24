package com.gdgguadalajara.storage.application;

import java.util.Base64;

import com.gdgguadalajara.common.model.DomainException;
import com.gdgguadalajara.storage.model.Image;
import com.gdgguadalajara.storage.model.ImageUsage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
@Transactional
public class CreateImage {

    private final ImageValidator imageValidator;

    public Image fromBase64(String base64) {
        return fromBase64(base64, ImageUsage.BADGE);
    }

    public Image fromBase64(String base64, ImageUsage usage) {
        if (base64 == null || base64.isBlank())
            throw DomainException.badRequest("Debe proporcionar una imagen válida");

        var commaIdx = base64.indexOf(',');
        var rawBase64 = commaIdx >= 0 ? base64.substring(commaIdx + 1) : base64;

        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(rawBase64.trim());
        } catch (IllegalArgumentException e) {
            throw DomainException.badRequest("Formato Base64 de imagen inválido");
        }

        return run(bytes, usage);
    }

    public Image run(byte[] bytes, ImageUsage usage) {
        var verifiedContentType = imageValidator.run(bytes, usage);
        Image image = new Image();
        image.data = bytes;
        image.contentType = verifiedContentType;
        image.persistAndFlush();
        return image;
    }

    public Image run(byte[] bytes, String declaredContentType) {
        return run(bytes, ImageUsage.BADGE);
    }
}
