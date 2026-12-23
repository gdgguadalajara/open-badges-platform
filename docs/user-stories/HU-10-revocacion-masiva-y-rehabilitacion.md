# HU-10: Revocación masiva y rehabilitación controlada (`Unrevoke`)

| Campo | Valor |
| --- | --- |
| **ID** | `HU-10` |
| **Épica** | Épica 6 — Revocación Completa de Credenciales y Auditoría |
| **Estado** | 🟡 En progreso (base técnica existente, falta confirmación segura y auditoría) |
| **Prioridad** | Media |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-09` |

---

## Historia de Usuario

> **Como** Org Owner,
> **quiero** poder revocar todas las acreditaciones de una insignia en caso de error masivo, y también rehabilitar una acreditación individual si fue revocada por equivocación,
> **para** corregir incidentes operativos sin perder trazabilidad.

---

## Contexto

Ya existen los endpoints base `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/revoke` (`RevokeBadgeAssertions`) y `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/{assertionUuid}/unrevoke` (`UnrevokeAssertion`). Esta historia endurece la UX de confirmación para acciones destructivas y añade auditoría completa.

---

## Criterios de Aceptación

- [x] Existe endpoint de revocación masiva por `BadgeClass` y endpoint de rehabilitación individual (`unrevoke`).
- [ ] En la UI, la revocación masiva exige doble confirmación (mostrar cantidad exacta de acreditaciones activas que serán revocadas y pedir confirmar el nombre de la insignia).
- [ ] La revocación masiva solo afecta acreditaciones que aún no estaban revocadas y devuelve el conteo exacto de registros actualizados.
- [ ] Al rehabilitar (`unrevoke`), `isRevoked` vuelve a `false`, `revocationReason` se limpia, la acreditación desaparece de `/api/v2/issuers/{issuerUuid}/revocations` y se regeneran `jsonPayload` y `htmlPayload`.
- [ ] Tanto la revocación masiva como la rehabilitación quedan registradas en `AuditLog` con actor, motivo y cantidad/ID afectado.
- [ ] Si una acreditación se rehabilita, regresa con `isPublic = false` para que el destinatario decida si volverla a hacer pública.

---

## Alcance Técnico Sugerido

- **Backend:**
  - Actualizar `RevokeBadgeAssertions.run()` y `UnrevokeAssertion.run()` para registrar eventos en `AuditLog` y regenerar `jsonPayload`/`htmlPayload`.
  - Evaluar si la revocación masiva debe restringirse exclusivamente a `OWNER` (acción de alto impacto).
- **Frontend:**
  - Endurecer `app/components/badges/RevokeBadge.vue` con modal de confirmación explícita y contador de afectados.
  - Agregar botón y confirmación de **Rehabilitar** en `app/components/organizations/IssuanceRecipients.vue` para filas en estado revocado.

---

[← Anterior: HU-09](HU-09-revocar-credencial-individual.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-11 →](HU-11-seguimiento-estado-correos.md)
