# HU-19: Búsqueda real de destinatarios y optimización con `pg_trgm`

| Campo | Valor |
| --- | --- |
| **ID** | `HU-19` |
| **Épica** | Épica 3 — Creación y Emisión de Insignias |
| **Estado** | ✅ Implementado |
| **Prioridad** | Alta |
| **Actor** | Org Owner / Org Admin |
| **Dependencias** | `HU-06`, Migración `V1.0.1` (`pg_trgm`) |

---

## Historia de Usuario

> **Como** Org Owner o Org Admin,
> **quiero** buscar destinatarios de una insignia escribiendo parte de su nombre o correo electrónico en la tabla de emisiones,
> **para** localizar rápidamente a un participante y consultar su estado, reenviar su correo o revocar su credencial.

---

## Contexto

Anteriormente `ListBadgeAssertions` aplicaba `LIKE` sobre `Assertion.recipientEmail`, que almacena el hash SHA-256, por lo que buscar por nombre o correo nunca encontraba resultados. Con la migración `V1.0.1` (`pg_trgm` sobre `accounts.full_name` y `accounts.email`), podemos buscar eficientemente sobre cuentas reclamadas y además por coincidencia exacta de SHA-256 cuando se ingresa un correo completo para acreditaciones pendientes.

---

## Criterios de Aceptación

- [x] Al escribir texto en el buscador de destinatarios, encuentra acreditaciones reclamadas cuyo `account.fullName` o `account.email` contenga el texto (case-insensitive).
- [x] Si el término de búsqueda es un correo electrónico válido completo, también encuentra acreditaciones pendientes (`account IS NULL`) comparando su hash SHA-256 contra `recipientEmail`.
- [x] Combinado con los filtros de estado (`CLAIMED`, `PENDING`, `REVOKED`) y fechas (`from`, `to`), mantiene paginación exacta.

---

[← Anterior: HU-18](HU-18-portal-verificacion-publica.md) | [Volver al índice](../USER_STORIES.md)
