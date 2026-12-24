# HU-12: Reenvío individual y masivo de correos

| Campo | Valor |
| --- | --- |
| **ID** | `HU-12` |
| **Épica** | Épica 7 — Estado de Correos Enviados y Reenvío |
| **Estado** | ✅ Implementado |
| **Prioridad** | Alta |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-11` |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** reenviar el correo de notificación a un destinatario específico o en lote a todos los correos fallidos o no reclamados,
> **para** asegurar que nadie pierda su insignia por un fallo temporal de entrega o porque el mensaje se perdió en su bandeja.

---

## Contexto y Privacidad (SHA-256)

Por cumplimiento de Open Badges 2.0, `Assertion.recipientEmail` almacena únicamente el hash SHA-256 del correo. Para permitir reenvíos sin comprometer la privacidad a largo plazo, se contemplan dos casos:

1. **Insignia ya reclamada (`assertion.account != null`):** el correo se toma directamente de `assertion.account.email`.
2. **Insignia aún no reclamada:** `EmailDelivery` almacena el correo cifrado en reposo de forma temporal (ej. purgado automáticamente por scheduler tras 30 días o al reclamarse), exponiendo en UI únicamente una pista enmascarada (`u***@gmail.com`). Si ya fue purgado, el modal de reenvío permite al admin ingresar el correo para validar que su SHA-256 coincide antes de enviar.

---

## Criterios de Aceptación

- [x] En la tabla de destinatarios, cada fila elegible muestra un botón **"Reenviar correo"**.
- [x] Existe una acción masiva **"Reenviar a fallidos"** que reenvía a todas las acreditaciones en estado `FAILED` o `BOUNCED` de esa insignia que cumplan las reglas de cooldown.
- [x] **Reglas anti-spam:**
  - No permitir reenviar a la misma `Assertion` si pasaron menos de `15 minutos` desde `lastAttemptAt`.
  - Límite máximo de intentos configurable (por defecto `5`).
- [x] No permitir reenvío si la `Assertion` está revocada (`isRevoked = true`).
- [x] Cada reenvío actualiza `attemptCount`, `lastAttemptAt`, `providerMessageId`, `status` y registra un evento en `AuditLog`.
- [x] Un scheduler (`EmailRetentionCleanup`) purga periódicamente `recipientEmailRaw` de registros ya reclamados o mayores a 30 días.

---

## Flujo

```mermaid
sequenceDiagram
    actor Admin as Org Owner / Admin
    participant UI as Nuxt 4 UI
    participant API as Backend Quarkus
    participant DB as PostgreSQL
    participant Resend as Resend API

    Admin->>UI: Clic en "Reenviar correo" (individual o lote)
    UI->>API: POST /api/v2/issuers/{id}/badges/{bId}/assertions/{aId}/resend-email
    API->>DB: Verifica: no revocada, cooldown >= 15m, attemptCount < 5
    alt No cumple reglas
        API-->>UI: 400 DomainException (mensaje claro en español)
    else Válido
        API->>API: Obtiene email (de Account o EmailDelivery cifrado)
        API->>Resend: Envía correo vía ResendClient
        Resend-->>API: 200 OK (nuevo providerMessageId)
        API->>DB: attemptCount++, status = SENT, lastAttemptAt = now + AuditLog
        API-->>UI: 200 OK (estado actualizado)
    end
```

---

## Alcance Técnico Sugerido

- **Backend:**
  - Casos de uso `ResendAssertionEmail` y `ResendFailedBadgeEmails` en el módulo `mail` o `assertion`.
  - Endpoints en `IssuerAssertionResource`:
    - `POST /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/{assertionUuid}/resend-email`
    - `POST /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/resend-failed`
  - Utilidad de cifrado simétrico AES-GCM (clave vía variable de entorno) + scheduler de purgado de `encryptedEmail`.
- **Frontend:**
  - Botón de reenvío individual y botón de lote en `app/components/organizations/IssuanceRecipients.vue` con feedback de toast y estado deshabilitado durante cooldown.

---

[← Anterior: HU-11](HU-11-seguimiento-estado-correos.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-13 →](HU-13-crear-campana-qr.md)
