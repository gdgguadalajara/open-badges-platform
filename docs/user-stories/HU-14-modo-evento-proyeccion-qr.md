# HU-14: Modo proyección en pantalla completa ("Modo Evento")

| Campo | Valor |
| --- | --- |
| **ID** | `HU-14` |
| **Épica** | Épica 8 — Reclamo de Insignias con Código QR (Eventos Masivos) |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Media |
| **Actor** | Org Owner / Org Admin (Organizador en escenario) |
| **Dependencias** | `HU-13` |

---

## Historia de Usuario

> **Como** organizador en el escenario de un evento,
> **quiero** abrir una vista limpia en pantalla completa con el código QR grande, el nombre de la insignia, instrucciones simples y un contador en vivo de reclamos,
> **para** proyectarlo al final de la charla y que los asistentes lo escaneen fácilmente desde sus teléfonos.

---

## Contexto

Los proyectores de auditorio y pantallas LED requieren alto contraste, cero distracciones de navegación y renovación automática del QR cuando se utiliza el modo rotativo para prevenir que una foto compartida fuera del recinto permita reclamos no autorizados.

---

## Criterios de Aceptación

- [ ] Desde la gestión de una campaña QR, existe un botón **"Proyectar (Modo Evento)"** que abre una ruta limpia sin navbar ni distracciones (ej. `/organizations/{id}/campaigns/{campaignId}/present`).
- [ ] La vista muestra:
  - Código QR en gran formato y alto contraste (fondo blanco puro detrás del QR independientemente del tema oscuro/claro).
  - Imagen y nombre de la insignia, nombre de la organización y título del evento.
  - URL corta legible como respaldo por si alguien no puede escanear la pantalla.
  - Contador en vivo de insignias reclamadas (y restantes si `maxClaims` está definido), actualizado periódicamente (polling cada 5s o SSE).
- [ ] Si `rotatingTokenEnabled = true`:
  - El frontend solicita automáticamente un nuevo token rotativo antes de que expire el anterior.
  - Muestra una barra de progreso sutil indicando el tiempo restante para el siguiente código.
  - El backend acepta un margen de gracia (ventana actual y ventana anterior) para evitar fallos justo en el segundo en que un asistente escanea.
- [ ] Incluye botón para entrar/salir de pantalla completa (`Fullscreen API`) y botón para pausar la campaña inmediatamente.

---

## Alcance Técnico Sugerido

- **Backend:**
  - Endpoint `GET /api/v2/issuers/{issuerUuid}/campaigns/{campaignId}/live` (protegido por `@OrgRole({ OWNER, ADMIN })`) que devuelve `currentClaims`, `maxClaims`, `isActive` y el `rotatingToken` vigente (HMAC/TOTP con ventana de 30–60s).
- **Frontend:**
  - Nueva página con layout vacío (`definePageMeta({ layout: false })`) usando una librería ligera de generación de QR en SVG (ej. `qrcode` o `uqr`) para renderizado nítido a cualquier resolución.

---

[← Anterior: HU-13](HU-13-crear-campana-qr.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-15 →](HU-15-escanear-qr-y-reclamar-insignia.md)
