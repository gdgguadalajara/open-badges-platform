# HU-05: Creación de clases de insignia (`BadgeClass`)

| Campo | Valor |
| --- | --- |
| **ID** | `HU-05` |
| **Épica** | Épica 3 — Creación y Emisión de Insignias |
| **Estado** | ✅ Implementado |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-03`, `HU-04` |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** crear una insignia con nombre, descripción, imagen (PNG o SVG) y criterios en Markdown,
> **para** definir los logros que otorgará mi organización.

---

## Contexto

Cada `BadgeClass` representa una definición reutilizable de insignia bajo el estándar Open Badges 2.0. Su imagen se valida y almacena en binario en la tabla `Image` para garantizar soberanía y disponibilidad al realizar *Badge Baking*.

---

## Criterios de Aceptación

- [x] Los miembros con rol `OWNER` o `ADMIN` (`@OrgRole`) pueden crear una `BadgeClass` en `POST /api/v2/issuers/{issuerUuid}/badges`.
- [x] La imagen subida se valida (`ImageValidator`) aceptando únicamente formatos soportados (`image/png`, `image/svg+xml`).
- [x] Se persiste `BadgeClass.jsonPayload` conforme a Open Badges 2.0 (referenciando al `Issuer` y la URL pública de la imagen `/api/storage/images/{id}`).
- [x] La definición pública JSON-LD es consultable en `GET /api/v2/badges/{uuid}` y listable por emisor en `GET /api/v2/issuers/{issuerUuid}/badges`.
- [x] Los miembros `OWNER` o `ADMIN` pueden eliminar una `BadgeClass` en `DELETE /api/v2/issuers/{issuerUuid}/badges/{uuid}`.

---

## Referencia Técnica Actual

- **Backend:**
  - `issuer/IssuerBadgeClassResource.java`
  - `badgeclass/BadgeClassResource.java`
  - `badgeclass/application/CreateBadgeClass.java`, `RemoveBadgeClass.java`
  - `storage/application/CreateImage.java`, `ImageValidator.java`
  - `storage/ImageResource.java`
- **Frontend:**
  - `app/pages/organizations/[id]/badges/new.vue`
  - `app/components/organizations/BadgeImageUploader.vue`
  - `app/components/organizations/Badges.vue`

---

[← Anterior: HU-04](HU-04-gestion-miembros-organizacion.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-06 →](HU-06-emision-insignias-correo.md)
