# HU-13: Crear y configurar una campaña de reclamo por Código QR

| Campo | Valor |
| --- | --- |
| **ID** | `HU-13` |
| **Épica** | Épica 8 — Reclamo de Insignias con Código QR (Eventos Masivos) |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Alta |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-05` |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** crear una campaña de reclamo por QR asociada a una `BadgeClass` definiendo título del evento, ventana de vigencia, cupo máximo opcional y modo de seguridad (estático o rotativo),
> **para** distribuir insignias en eventos presenciales o transmisiones en vivo sin recopilar correos a mano.

---

## Contexto

En conferencias y meetups masivos (como DevFest o Cloud Study Jams), capturar cientos de correos manualmente introduce errores tipográficos y retrasos. Una entidad `ClaimCampaign` permite habilitar un enlace/QR controlado por tiempo, cupo y token rotativo anti-abuso.

---

## Criterios de Aceptación

- [ ] Un `OWNER` o `ADMIN` de la organización puede crear una o más campañas de reclamo para una `BadgeClass` (`POST /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/campaigns`).
- [ ] Campos configurables al crear/editar la campaña:
  - `title` (ej. *"DevFest Guadalajara 2026 — Keynote"*).
  - `startsAt` y `expiresAt` (ventana de vigencia; `expiresAt` debe ser posterior a `startsAt`).
  - `maxClaims` (opcional; `null` = ilimitado).
  - `rotatingTokenEnabled` (booleano; cuando está activo, el QR requiere un token firmado de vida corta que rota cada 30–60s).
- [ ] El sistema genera un código corto único (`code`) para construir la URL pública `/claim/{code}`.
- [ ] El organizador puede listar sus campañas, ver cuántas insignias se han reclamado (`currentClaims / maxClaims`), descargar el QR (SVG/PNG) y **pausar / reactivar / cerrar** la campaña en cualquier momento.

---

## Alcance Técnico Sugerido

- **Base de datos (Flyway):**
  - Nueva migración creando `ClaimCampaign` (`id`, `badge_class_id`, `code` UK, `title`, `isActive`, `maxClaims`, `currentClaims`, `startsAt`, `expiresAt`, `rotatingTokenEnabled`, `rotatingSecret`, `createdAt`) y `ClaimRedemption` (`id`, `campaign_id`, `account_id`, `assertion_id`, `claimedAt`).
- **Backend (nuevo módulo `claim`):**
  - `claim/IssuerClaimCampaignResource.java` (CRUD + pausar/activar + endpoint de token rotativo actual).
  - Casos de uso: `CreateClaimCampaign`, `UpdateClaimCampaignStatus`, `GenerateRotatingClaimToken`.
- **Frontend:**
  - Nueva pestaña o sección **"Campañas QR"** en `/organizations/{id}/badge/{badgeId}` con formulario de creación, tabla de campañas activas y botón de descarga de QR.

---

[← Anterior: HU-12](HU-12-reenvio-correos.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-14 →](HU-14-modo-evento-proyeccion-qr.md)
