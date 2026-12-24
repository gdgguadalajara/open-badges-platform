# HU-06: Emisión de insignias por correo electrónico

| Campo | Valor |
| --- | --- |
| **ID** | `HU-06` |
| **Épica** | Épica 3 — Creación y Emisión de Insignias |
| **Estado** | ✅ Implementado |
| **Actor** | Org Owner |
| **Dependencias** | `HU-05`, Resend API |

---

## Historia de Usuario

> **Como** Org Owner,
> **quiero** emitir una insignia ingresando una o varias direcciones de correo electrónico (y URL de evidencia opcional),
> **para** reconocer a los participantes y notificarles automáticamente por correo.

---

## Contexto

La emisión crea una o varias `Assertion` protegiendo la privacidad del destinatario mediante hash SHA-256 en `recipientEmail` y dispara el envío de correo con plantilla Qute a través de Resend.

---

## Criterios de Aceptación

- [x] Se valida el formato de cada correo recibido, normalizando en minúsculas y omitiendo entradas vacías o inválidas.
- [x] Se evitan emisiones duplicadas comprobando `(badgeClass, sha256(email))`.
- [x] Se genera `Assertion.jsonPayload` conforme a Open Badges 2.0 (`verify.type = "hosted"`).
- [x] Si el correo ya corresponde a un `Account` registrado, la `Assertion` se vincula directamente a esa cuenta y se pre-renderiza `htmlPayload`.
- [x] Se envía un correo de notificación en lote vía Resend (`SendBadgeMailNotification`).

> **Brechas identificadas (cubiertas en Épica 7 y Roadmap):**
> - Hoy el endpoint restringe la emisión solo a `OWNER` (`@OrgRole({ MemberRole.OWNER })`).
> - No se persiste el estado del envío de correo ni se manejan reintentos (ver `HU-11` y `HU-12`).

---

## Referencia Técnica Actual

- **Backend:**
  - `issuer/IssuerAssertionResource.java` (`POST /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions`)
  - `assertion/application/CreateAssertion.java`
  - `mail/application/SendBadgeMailNotification.java`
  - `src/main/resources/templates/SendBadgeMailNotification/email.html`
- **Frontend:**
  - `app/components/badges/emitBadge.vue`
  - `app/pages/organizations/[id]/badge/[badgeId].vue`

---

[← Anterior: HU-05](HU-05-creacion-clases-insignia.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-07 →](HU-07-gestion-insignias-y-perfil-publico.md)
