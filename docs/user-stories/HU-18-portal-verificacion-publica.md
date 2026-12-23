# HU-18: Portal público de verificación Drag & Drop (`/verify`)

| Campo | Valor |
| --- | --- |
| **ID** | `HU-18` |
| **Épica** | Épica 4 — Billetera del Destinatario, Badge Baking y Verificación |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Media |
| **Actor** | Verificador Externo / Reclutador |
| **Dependencias** | `HU-08`, `HU-09` |

---

## Historia de Usuario

> **Como** verificador externo o reclutador,
> **quiero** arrastrar una imagen PNG/SVG horneada o pegar la URL/ID de una acreditación en una página pública `/verify`,
> **para** comprobar al instante su autenticidad, quién la emitió y si sigue vigente o fue revocada.

---

## Contexto

Aunque la plataforma expone endpoints Open Badges 2.0 (`/api/v2/assertions/{uuid}` y `/api/v2/issuers/{uuid}/revocations`), un reclutador no técnico necesita una interfaz visual sencilla para validar un archivo descargado.

---

## Criterios de Aceptación

- [ ] Ruta pública `/verify` accesible sin inicio de sesión.
- [ ] Permite arrastrar un archivo PNG/SVG horneado o pegar un UUID / URL de acreditación.
- [ ] Extrae los metadatos Open Badges 2.0 (chunk `tEXt`/`iTXt` en PNG o `<openbadges:assertion>` en SVG) y consulta el estado vigente en el servidor.
- [ ] Muestra claramente: estado (**Válida** o **Revocada** con motivo), emisor, insignia, fecha de emisión, criterios y enlace al JSON-LD.

---

[← Anterior: HU-17](HU-17-invitaciones-pendientes-miembros.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-19 →](HU-19-busqueda-destinatarios-y-analiticas.md)
