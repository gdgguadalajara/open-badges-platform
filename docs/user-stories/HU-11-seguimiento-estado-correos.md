# HU-11: Registro y seguimiento del estado de envío de correos

| Campo | Valor |
| --- | --- |
| **ID** | `HU-11` |
| **Épica** | Épica 7 — Estado de Correos Enviados y Reenvío |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Alta |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-06`, Resend API + Webhooks |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** ver el estado real de cada correo enviado al emitir una insignia (`En cola`, `Enviado`, `Entregado`, `Rebotado`, `Fallido`),
> **para** saber con certeza si los participantes recibieron su notificación o si hubo algún error de entrega.

---

## Contexto

Hoy `SendBadgeMailNotification` invoca a `ResendClient.sendEmail(...)` dentro de un `try/catch` que únicamente imprime el error en consola (`e.printStackTrace()`). No se guarda el ID de mensaje de Resend ni se conoce si el correo rebotó o falló.

---

## Criterios de Aceptación

- [ ] Al emitir credenciales (`CreateAssertion`), se crea un registro `EmailDelivery` por cada `Assertion` con estado inicial `QUEUED`.
- [ ] Al invocar la API de Resend, se captura el `providerMessageId` devuelto y se actualiza el estado a `SENT` (o a `FAILED` almacenando `lastError` si la petición falla).
- [ ] Se implementa un endpoint webhook (`POST /api/webhooks/resend`) que verifica la firma criptográfica de Resend/Svix antes de procesar el payload.
- [ ] El webhook actualiza automáticamente el estado de `EmailDelivery` según el evento recibido: `email.delivered` → `DELIVERED`, `email.bounced` → `BOUNCED`, `email.complained` → `COMPLAINED`.
- [ ] El endpoint `GET /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions` incluye el último estado de correo (`emailStatus`, `attemptCount`, `lastAttemptAt`, `lastError`) y permite filtrar por estado de envío (ej. solo `FAILED` o `BOUNCED`).
- [ ] En la vista de destinatarios (`/organizations/{id}/badge/{badgeId}`), cada fila muestra un badge visual con el estado del correo y tooltip con el detalle del error si aplica.

---

## Flujo

```mermaid
sequenceDiagram
    actor Admin as Org Owner / Admin
    participant UI as Nuxt 4 UI
    participant API as Backend Quarkus
    participant DB as PostgreSQL (EmailDelivery)
    participant Resend as Resend API

    Admin->>UI: Emite insignia a lista de correos
    UI->>API: POST /api/v2/issuers/{id}/badges/{bId}/assertions
    API->>DB: Crea Assertions + EmailDelivery (QUEUED)
    API->>Resend: POST /emails/batch
    alt Resend responde 200 OK
        Resend-->>API: Lista de providerMessageIds
        API->>DB: status = SENT, attemptCount = 1
    else Error de red o API (4xx/5xx)
        Resend-->>API: Error
        API->>DB: status = FAILED, lastError = mensaje
    end

    Note over Resend,API: Evento asíncrono de entrega / rebote
    Resend->>API: POST /api/webhooks/resend (firma Svix)
    API->>API: Valida firma webhook
    API->>DB: Busca por providerMessageId y actualiza a DELIVERED / BOUNCED / COMPLAINED
```

---

## Alcance Técnico Sugerido

- **Base de datos (Flyway):**
  - Nueva migración creando tabla `EmailDelivery` (`id`, `assertion_id`, `providerMessageId`, `recipientEmailHash`, `recipientHint`, `encryptedEmail`, `status`, `lastError`, `attemptCount`, `lastAttemptAt`, `createdAt`).
- **Backend:**
  - Actualizar `ResendClient` para deserializar la respuesta de Resend (IDs de mensajes enviados).
  - Nuevo recurso `mail/ResendWebhookResource.java` (`POST /api/webhooks/resend`) + caso de uso `ProcessResendWebhook`.
  - Extender `BadgeAssertionItem` y `AssertionFilterParams` para exponer y filtrar por `EmailDeliveryStatus`.
- **Frontend:**
  - Actualizar `app/components/organizations/IssuanceRecipients.vue` con columna de estado de correo, filtro rápido "Fallidos / Rebotados" y vista del error.

---

[← Anterior: HU-10](HU-10-revocacion-masiva-y-rehabilitacion.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-12 →](HU-12-reenvio-correos.md)
