# HU-09: Revocar una credencial individual con motivo y trazabilidad

| Campo | Valor |
| --- | --- |
| **ID** | `HU-09` |
| **Épica** | Épica 6 — Revocación Completa de Credenciales y Auditoría |
| **Estado** | 🟡 En progreso (base técnica existente, falta auditoría, notificación y pulido) |
| **Prioridad** | Alta |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-06`, `HU-08` |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** revocar una credencial específica indicando un motivo claro (ej. emisión por error, incumplimiento de criterios) y decidir si notificar al destinatario,
> **para** invalidar credenciales incorrectas manteniendo la integridad y confianza de mi organización.

---

## Contexto

El repositorio ya cuenta con el endpoint `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/{assertionUuid}/revoke`, `RevokeAssertion`, `BuildRevocationList` (`/api/v2/issuers/{issuerUuid}/revocations`) y `RevokeAssertionDialog.vue`. Falta completar el flujo para producción: auditoría (`AuditLog`), regeneración de vistas HTML/JSON-LD, ocultamiento automático en perfil público y notificación opcional por correo.

---

## Criterios de Aceptación

- [x] Existe endpoint de revocación individual protegido por `@OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })`.
- [ ] El motivo de revocación es obligatorio (mínimo 5 caracteres, máximo 255) y se expone en `/api/v2/issuers/{issuerUuid}/revocations`.
- [ ] Al revocar, se registra un evento en `AuditLog` indicando actor (`account_id`), `assertion_id`, motivo y timestamp.
- [ ] La vista pública `GET /api/v2/assertions/{uuid}` (HTML y `application/ld+json`) refleja explícitamente el estado **Revocada** (`revoked: true`, `revocationReason`) y enlaza a la lista de revocación del emisor.
- [ ] Si la credencial era pública (`isPublic = true`), deja de aparecer en el perfil público `/u/{accountUuid}`.
- [ ] En la billetera del destinatario (`/badges`), la insignia aparece con un distintivo claro de **Revocada** y el motivo indicado.
- [ ] El diálogo de revocación incluye una opción (checkbox) *"Notificar por correo al destinatario"* cuando el correo esté disponible (cuenta reclamada o `EmailDelivery` vigente).

---

## Diagrama de Estados de la Acreditación

```mermaid
stateDiagram-v2
    [*] --> EmitidaNoReclamada : CreateAssertion (account = null)
    EmitidaNoReclamada --> ReclamadaPrivada : ClaimAssertions (login o linkedEmail)
    EmitidaNoReclamada --> Revocada : RevokeAssertion
    ReclamadaPrivada --> ReclamadaPublica : Toggle visibilidad (isPublic = true)
    ReclamadaPublica --> ReclamadaPrivada : Toggle visibilidad (isPublic = false)
    ReclamadaPrivada --> Revocada : RevokeAssertion
    ReclamadaPublica --> Revocada : RevokeAssertion (oculta del perfil público)
    Revocada --> ReclamadaPrivada : UnrevokeAssertion (si tenía account)
    Revocada --> EmitidaNoReclamada : UnrevokeAssertion (si no tenía account)
```

---

## Alcance Técnico Sugerido

- **Backend:**
  - Extender `RevokeAssertionRequest` con flag opcional `boolean notifyRecipient`.
  - Crear migración Flyway `V1.1.0__Audit_Log.sql` para la tabla `AuditLog` y caso de uso `RecordAuditEvent`.
  - Actualizar `RevokeAssertion.run()` para regenerar `jsonPayload` / `htmlPayload`, registrar auditoría y (opcionalmente) invocar plantilla Qute de correo de revocación.
  - Verificar en `AssertionResource` que las credenciales revocadas devuelvan la respuesta Open Badges 2.0 adecuada (o `410 Gone` / JSON-LD con `revoked: true` según estándar).
- **Frontend:**
  - Actualizar `RevokeAssertionDialog.vue` con validación de motivo y checkbox de notificación.
  - Actualizar `pages/badges/index.vue` y `pages/badges/[badgeId].vue` para mostrar el banner de estado revocado.

---

[← Anterior: HU-08](HU-08-imagen-horneada-y-verificacion-ob2.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-10 →](HU-10-revocacion-masiva-y-rehabilitacion.md)
