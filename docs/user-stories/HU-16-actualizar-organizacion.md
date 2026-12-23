# HU-16: Actualizar información y logotipo de la organización

| Campo | Valor |
| --- | --- |
| **ID** | `HU-16` |
| **Épica** | Épica 9 — Autogestión y Actualización de Organizaciones |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Alta |
| **Actor** | Org Owner / SuperAdmin |
| **Dependencias** | `HU-03`, `HU-04` |

---

## Historia de Usuario

> **Como** Org Owner (o SuperAdmin),
> **quiero** editar el nombre, descripción, sitio web, correo de contacto y logotipo de la organización que lidero,
> **para** mantener actualizada la identidad de mi comunidad sin depender de soporte técnico ni modificar la base de datos manualmente.

---

## Contexto

Actualmente `IssuerResource` solo expone `POST /api/v2/issuers` (creación por SuperAdmin) y lectura (`GET`). No existe ningún endpoint ni pantalla para actualizar los datos de un `Issuer`, y el logotipo depende de una URL externa (`logoUrl`) que podría romperse con el tiempo.

---

## Criterios de Aceptación

- [ ] Existe el endpoint `PUT /api/v2/issuers/{issuerUuid}` protegido por `@SecuredAction({ MemberRole.OWNER })` (permite `OWNER` de esa organización y `SuperAdmin`).
- [ ] Permite actualizar: `name`, `description`, `url`, `email` y logotipo.
- [ ] El logotipo puede actualizarse subiendo una imagen (PNG o SVG) que se almacena en la tabla `Image` (usando `CreateImage` / `ImageValidator`) y actualiza `logoUrl` a `/api/storage/images/{imageId}`, o bien manteniendo/ingresando una URL HTTPS válida.
- [ ] Validaciones estrictas con `jakarta.validation.constraints` (`@NotBlank`, `@Email`, URL válida) y mensajes de error en español.
- [ ] Al guardar, se regenera `Issuer.jsonPayload` conservando exactamente el mismo `id` (UUID) y la misma URL de `revocationList` para no romper ninguna insignia emitida previamente.
- [ ] Se registra el evento `UPDATE_ISSUER` en `AuditLog` con el actor y resumen de campos modificados.
- [ ] En `/organizations/{id}`, los usuarios con rol `OWNER` o `SuperAdmin` ven el botón **"Editar organización"** que abre la vista o modal de edición con previsualización en vivo.

---

## Flujo

```mermaid
flowchart LR
    START["Org Owner / SuperAdmin\nabre /organizations/{id}"] --> EDIT["Edita nombre, descripción,\nURL, correo o sube logo"]
    EDIT --> VAL{"¿Validaciones OK?\n(URL válida, email válido,\nimagen PNG/SVG)"}
    VAL -->|No| ERR["Muestra errores de\nvalidación en formulario"]
    VAL -->|Sí| SAVE["PUT /api/v2/issuers/{id}\n(UpdateIssuer.run())"]
    SAVE --> IMG["Opcional: guarda nuevo\nlogo en tabla Image"]
    IMG --> JSON["Regenera IssuerJsonLd\n(mismo UUID y revocationList)"]
    JSON --> AUDIT["Registra evento en AuditLog"]
    AUDIT --> DONE["Actualiza UI y muestra\nconfirmación"]
```

---

## Alcance Técnico Sugerido

- **Backend:**
  - `issuer/model/dto/UpdateIssuerRequest.java` (Java `record` con validaciones).
  - `issuer/application/UpdateIssuer.java` (`@ApplicationScoped`, `@Transactional`, método `run(UUID issuerUuid, UpdateIssuerRequest request)`).
  - Nuevo método `@PUT @Path("/{issuerUuid}")` en `issuer/IssuerResource.java` anotado con `@Authenticated` y `@SecuredAction({ MemberRole.OWNER })`.
- **Frontend:**
  - Regenerar cliente Orval (`npm run build` / `orval`).
  - Nueva página `/organizations/[id]/edit.vue` (o modal en `/organizations/[id]/index.vue`) reutilizando `BadgeImageUploader.vue` para el logo y protegida con `OnlySuperUsersOrMembers`.

---

[← Anterior: HU-15](HU-15-escanear-qr-y-reclamar-insignia.md) | [Volver al índice](../USER_STORIES.md)
