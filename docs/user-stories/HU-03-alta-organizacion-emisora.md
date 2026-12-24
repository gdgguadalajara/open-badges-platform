# HU-03: Alta de organización emisora

| Campo | Valor |
| --- | --- |
| **ID** | `HU-03` |
| **Épica** | Épica 2 — Administración de Plataforma y Organizaciones |
| **Estado** | ✅ Implementado |
| **Actor** | SuperAdmin |
| **Dependencias** | `HU-01` |

---

## Historia de Usuario

> **Como** SuperAdmin,
> **quiero** registrar una nueva organización emisora con nombre, descripción, URL, correo de contacto y logotipo,
> **para** habilitar comunidades o instituciones a emitir insignias bajo Open Badges 2.0.

---

## Contexto

Solo los administradores de plataforma pueden dar de alta nuevas organizaciones (`Issuer`). Al crearse, se genera automáticamente su documento Open Badges 2.0 (`IssuerJsonLd`) que será referenciado por todas las `BadgeClass` y `Assertion` que emita.

---

## Criterios de Aceptación

- [x] Únicamente cuentas con `isSuperAdmin = true` (`@SuperAdmin`) pueden invocar `POST /api/v2/issuers`.
- [x] El formulario valida los campos obligatorios: `name`, `description`, `url`, `email`, `logoUrl`.
- [x] Al persistirse, se construye y guarda `Issuer.jsonPayload` con `@context`, `type: "Issuer"`, `id` público y `revocationList`.
- [x] La organización queda disponible públicamente en `GET /api/v2/issuers` y su perfil Open Badges 2.0 en `GET /api/v2/issuers/{issuerUuid}`.

---

## Referencia Técnica Actual

- **Backend:**
  - `issuer/IssuerResource.java` (`POST /api/v2/issuers`, `GET /api/v2/issuers`, `GET /api/v2/issuers/{issuerUuid}`)
  - `issuer/application/CreateIssuer.java`
  - `issuer/model/Issuer.java`, `issuer/model/dto/IssuerJsonLd.java`
- **Frontend:**
  - `app/pages/organizations/index.vue`, `app/pages/organizations/new.vue`
  - `app/components/OnlySuperUsers.vue`

---

[← Anterior: HU-02](HU-02-vinculacion-correos-secundarios.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-04 →](HU-04-gestion-miembros-organizacion.md)
