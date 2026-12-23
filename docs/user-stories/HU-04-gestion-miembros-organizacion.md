# HU-04: Asignación y gestión de líderes y administradores de organización

| Campo | Valor |
| --- | --- |
| **ID** | `HU-04` |
| **Épica** | Épica 2 — Administración de Plataforma y Organizaciones |
| **Estado** | ✅ Implementado |
| **Actor** | SuperAdmin / Org Owner |
| **Dependencias** | `HU-01`, `HU-03` |

---

## Historia de Usuario

> **Como** SuperAdmin u Org Owner,
> **quiero** agregar a un usuario ya registrado (por correo electrónico) como `OWNER` o `ADMIN` de una organización, así como cambiar su rol o removerlo,
> **para** delegar la operación de la organización a sus líderes.

---

## Contexto

La pertenencia a una organización se modela en `IssuerMember` con una restricción única `(issuer_id, account_id)` y roles `OWNER` y `ADMIN`. El acceso está protegido por `@SecuredAction({ MemberRole.OWNER })`, lo cual permite operar tanto a los `OWNER` de esa organización como a los `SuperAdmin`.

---

## Criterios de Aceptación

- [x] El `SuperAdmin` o un `OWNER` de la organización puede listar los miembros en `GET /api/v2/issuers/{issuerUuid}/members`.
- [x] Puede agregar un miembro por correo electrónico asignando rol `OWNER` o `ADMIN` (`POST /api/memberships/issuers/{issuerUuid}/accounts`).
- [x] Puede actualizar el rol de un miembro existente (`PUT /api/memberships/issuers/{issuerUuid}/accounts/{accountUuid}`).
- [x] Puede remover un miembro (`DELETE /api/memberships/issuers/{issuerUuid}/accounts/{accountUuid}`).
- [x] Un usuario recién agregado visualiza inmediatamente la organización en `/hubs`.

> **Limitación conocida (oportunidad de mejora):** Actualmente el usuario debe haber iniciado sesión con Google y completado `/register` antes de poder ser agregado por correo. En el roadmap se propone soportar *invitaciones pendientes*.

---

## Flujo

```mermaid
sequenceDiagram
    actor SA as SuperAdmin / Org Owner
    actor Leader as Nuevo Líder
    participant API as Backend Quarkus
    participant DB as PostgreSQL

    Leader->>API: 1. Login con Google + POST /api/auth/register
    API->>DB: Crea Account (email)
    SA->>API: 2. POST /api/memberships/issuers/{id}/accounts (email, OWNER/ADMIN)
    API->>DB: Busca Account por email y crea IssuerMember
    Leader->>API: 3. Accede a /hubs y /organizations/{id}
    API-->>Leader: Panel de organización habilitado
```

---

## Referencia Técnica Actual

- **Backend:**
  - `membership/MembershipResource.java`
  - `membership/application/CreateIssuerMember.java`, `UpdateIssuerMember.java`, `RemoveIssuerMember.java`
  - `membership/model/IssuerMember.java`, `MemberRole.java`
- **Frontend:**
  - `app/components/organizations/Members.vue`
  - `app/pages/hubs/index.vue`

---

[← Anterior: HU-03](HU-03-alta-organizacion-emisora.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-05 →](HU-05-creacion-clases-insignia.md)
