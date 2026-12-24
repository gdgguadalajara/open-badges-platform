# HU-08: Descarga de imagen horneada y verificación Open Badges 2.0

| Campo | Valor |
| --- | --- |
| **ID** | `HU-08` |
| **Épica** | Épica 4 — Billetera del Destinatario, Badge Baking y Verificación |
| **Estado** | ✅ Implementado |
| **Actor** | Destinatario / Verificador Externo |
| **Dependencias** | `HU-06`, `HU-07` |

---

## Historia de Usuario

> **Como** destinatario o verificador externo,
> **quiero** descargar la insignia en PNG/SVG con el JSON-LD incrustado (Baked Image) y consultar su URL pública en formato HTML o `application/ld+json`,
> **para** demostrar y validar la autenticidad de la credencial en cualquier plataforma compatible con Open Badges 2.0.

---

## Contexto

El estándar Open Badges 2.0 permite portabilidad real incrustando la `Assertion` dentro de la imagen de la insignia (*Badge Baking*) y verificándola contra la URL alojada en el servidor emisor.

---

## Criterios de Aceptación

- [x] El propietario, un miembro de la organización emisora o un `SuperAdmin` puede descargar la imagen horneada en `GET /api/admin/assertions/{assertionUuid}/bakedimage`.
- [x] Si la imagen es PNG, `BakeImage` incrusta el `jsonPayload` en el chunk `tEXt` bajo la clave `openbadges`.
- [x] Si la imagen es SVG, `BakeImage` inserta el nodo `<openbadges:assertion verify="...">` con el JSON-LD en CDATA.
- [x] `GET /api/v2/assertions/{uuid}` responde con `application/ld+json` cuando el header `Accept` solicita JSON/JSON-LD, o con `text/html` (vista verificable) cuando se abre desde un navegador.
- [x] Si la acreditación no existe, no está reclamada o es privada (`isPublic = false`), responde `404 Not Found`.

---

## Referencia Técnica Actual

- **Backend:**
  - `assertion/AssertionResource.java`
  - `admin/AdminResource.java` (`readAssertionBakedImageByUuid`)
  - `storage/application/BakeImage.java`
  - `src/main/resources/templates/CreateAssertion/htmlPayload.html`

---

[← Anterior: HU-07](HU-07-gestion-insignias-y-perfil-publico.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-09 →](HU-09-revocar-credencial-individual.md)
