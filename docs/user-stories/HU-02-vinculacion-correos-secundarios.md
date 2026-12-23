# HU-02: Vinculación de correos electrónicos secundarios

| Campo | Valor |
| --- | --- |
| **ID** | `HU-02` |
| **Épica** | Épica 1 — Autenticación, Registro y Cuentas |
| **Estado** | ✅ Implementado |
| **Actor** | Destinatario |
| **Dependencias** | `HU-01`, Resend API |

---

## Historia de Usuario

> **Como** destinatario,
> **quiero** vincular correos alternativos (por ejemplo, universitario o laboral) a mi cuenta mediante un código de verificación,
> **para** unificar en un solo perfil las insignias emitidas a diferentes direcciones de correo.

---

## Contexto

Muchos asistentes se registran a eventos con correos institucionales o laborales distintos al de su cuenta personal de Google. La entidad `LinkedEmail` permite verificar la propiedad de esos correos adicionales y reclamar sus credenciales pendientes.

---

## Criterios de Aceptación

- [x] El usuario autenticado puede solicitar la vinculación de un correo secundario desde `/profile` (`POST /api/me/account/linked-emails`).
- [x] El sistema genera un código de verificación temporal (`verificationCode`, `expiresAt`) y envía un correo vía Resend (`SendLinkEmailMailNotification`).
- [x] Al confirmar el código (`GET /api/me/account/confirm-linked-emails/{code}`), el correo queda marcado como `verified = true`.
- [x] Tras la confirmación, `ClaimAssertions` reclama automáticamente las `Assertion` huérfanas asociadas al hash SHA-256 del correo vinculado, evitando duplicados si la cuenta ya posee la misma `BadgeClass`.
- [x] El proceso programado `EmailCleanup` elimina cada hora los registros no verificados cuyo código haya expirado.

---

## Referencia Técnica Actual

- **Backend:**
  - `account/MyAccountResource.java`
  - `account/application/LinkEmail.java`
  - `account/application/ConfirmLinkedEmail.java`
  - `account/application/EmailCleanup.java`
  - `account/model/LinkedEmail.java`
  - `mail/application/SendLinkEmailMailNotification.java`
- **Frontend:**
  - `app/pages/profile/index.vue`

---

[← Anterior: HU-01](HU-01-inicio-sesion-y-registro.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-03 →](HU-03-alta-organizacion-emisora.md)
