# HU-17: Invitaciones pendientes a miembros de organización

| Campo | Valor |
| --- | --- |
| **ID** | `HU-17` |
| **Épica** | Épica 2 — Administración de Plataforma y Organizaciones |
| **Estado** | ✅ Implementado |
| **Prioridad** | Media |
| **Actor** | SuperAdmin / Org Owner |
| **Dependencias** | `HU-04`, Resend API |

---

## Historia de Usuario

> **Como** SuperAdmin u Org Owner,
> **quiero** invitar por correo electrónico a un futuro líder o administrador aunque todavía no haya iniciado sesión con Google en la plataforma,
> **para** agilizar el onboarding de nuevas comunidades sin coordinar pasos previos manuales.

---

## Contexto

Actualmente `CreateIssuerMember` exige que exista un `Account` previo para el correo indicado. Si el usuario aún no entra a la plataforma, el `SuperAdmin` o `OWNER` recibe un error `404 Cuenta no encontrada`.

---

## Criterios de Aceptación

- [x] Si al agregar un miembro por correo no existe `Account`, se crea una invitación pendiente (`PendingMembership` con `issuer_id`, `email`, `role`, `expires_at`).
- [x] Se envía un correo de invitación (plantilla Qute "Sello Soberano") indicando la organización, el rol asignado y enlace directo a `/login`.
- [x] Al iniciar sesión o registrarse con Google usando ese correo, `AuthenticationResource.login` / `RegisterAccount` convierte automáticamente la invitación en `IssuerMember`.
- [x] Los `OWNER` pueden ver y cancelar invitaciones pendientes desde la sección de Miembros.

---

[← Anterior: HU-16](HU-16-actualizar-organizacion.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-18 →](HU-18-portal-verificacion-publica.md)
