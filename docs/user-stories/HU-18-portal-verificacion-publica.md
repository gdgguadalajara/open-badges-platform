# HU-18: Validación oficial externa en 1EdTech (IMS Global)

| Campo | Valor |
| --- | --- |
| **ID** | `HU-18` |
| **Épica** | Épica 4 — Billetera del Destinatario, Badge Baking y Verificación |
| **Estado** | ✅ Implementado |
| **Prioridad** | Media |
| **Actor** | Verificador Externo / Destinatario |
| **Dependencias** | `HU-08`, `HU-09` |

---

## Historia de Usuario

> **Como** verificador externo o destinatario,
> **quiero** poder ir directamente al validador oficial de **1EdTech / IMS Global** (`https://openbadgesvalidator.imsglobal.org/`) desde el certificado público o desde mis credenciales,
> **para** que una entidad independiente y oficial certifique la autenticidad y cumplimiento Open Badges 2.0 de la insignia.

---

## Contexto

Delegar la validación al validador oficial de 1EdTech (`https://openbadgesvalidator.imsglobal.org/`) aporta mayor imparcialidad y confianza que un verificador interno propio, ya que un tercero oficial comprueba el JSON-LD, el emisor, la firma/hosting y la lista de revocación.

---

## Criterios de Aceptación

- [x] El certificado público HTML (`/api/v2/assertions/{uuid}`) incluye un enlace directo **"Validar en 1EdTech"** hacia `https://openbadgesvalidator.imsglobal.org/`.
- [x] El diálogo de compartir de `/badges` incluye un acceso directo a **"Validar en 1EdTech (IMS Global)"** junto con el botón de copiar la URL pública verificable.
- [x] Las insignias descargadas en PNG/SVG horneado pueden subirse directamente al validador oficial para su verificación independiente.

---

[← Anterior: HU-17](HU-17-invitaciones-pendientes-miembros.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-19 →](HU-19-busqueda-destinatarios-y-analiticas.md)
