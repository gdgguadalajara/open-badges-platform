# HU-07: Gestión de mis insignias y perfil público

| Campo | Valor |
| --- | --- |
| **ID** | `HU-07` |
| **Épica** | Épica 4 — Billetera del Destinatario, Badge Baking y Verificación |
| **Estado** | ✅ Implementado |
| **Actor** | Destinatario / Verificador |
| **Dependencias** | `HU-01`, `HU-06` |

---

## Historia de Usuario

> **Como** destinatario,
> **quiero** ver todas mis insignias reclamadas, elegir cuáles son públicas o privadas y compartir mi perfil público (`/u/{accountUuid}`),
> **para** controlar qué credenciales muestro a terceros.

---

## Contexto

Por privacidad, toda `Assertion` reclamada inicia con `isPublic = false`. El dueño decide explícitamente qué insignias exponer tanto en su perfil público como en el endpoint de verificación `/api/v2/assertions/{uuid}`.

---

## Criterios de Aceptación

- [x] El usuario autenticado puede consultar sus insignias paginadas en `GET /api/me/assertions` con filtro opcional `isPublic`.
- [x] El usuario puede alternar la visibilidad de cada insignia mediante `PUT /api/me/assertions/{uuid}/visibility`.
- [x] Cualquier persona puede visitar el perfil público `/u/{accountUuid}` (`GET /api/v2/accounts/{accountUuid}` y `GET /api/v2/accounts/{accountUuid}/assertions`), donde solo aparecen insignias públicas y no revocadas.
- [x] El usuario puede editar su nombre visible en `PUT /api/me/account`.

---

## Referencia Técnica Actual

- **Backend:**
  - `assertion/MyAssertionResource.java`, `assertion/PublicAccountAssertionResource.java`
  - `account/PublicAccountResource.java`, `account/MyAccountResource.java`
  - `assertion/application/ListMyAssertions.java`, `UpdateAssertionVisibility.java`, `ListPublicAssertions.java`
- **Frontend:**
  - `app/pages/badges/index.vue`, `app/pages/badges/[badgeId].vue`
  - `app/pages/u/[accountUuid].vue`
  - `app/pages/profile/index.vue`

---

[← Anterior: HU-06](HU-06-emision-insignias-correo.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-08 →](HU-08-imagen-horneada-y-verificacion-ob2.md)
