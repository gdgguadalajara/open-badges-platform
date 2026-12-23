# AGENTS.md

Guía de arquitectura, convenciones y reglas estrictas para agentes y desarrolladores que trabajen en **Open Badges Platform** (GDG Guadalajara).

> [!CAUTION]
> **Seguridad de credenciales:** NUNCA hagas `git add`, `git commit` ni expongas el contenido de `src/main/resources/application.properties`. Ese archivo contiene secretos locales (OIDC, Resend API Key, credenciales de BD). Usa siempre variables de entorno en despliegues y redacta cualquier ejemplo de configuración.

---

## 1. Tech Stack

- **Backend Framework:** Quarkus (Java 21) con Gradle
- **Frontend:** Nuxt 4 (Vue 3, SPA `ssr: false`) servido mediante **Quarkus Quinoa** (`src/main/webui`)
- **Estilos UI:** Tailwind CSS v4 (`@tailwindcss/vite`, `@tailwindcss/typography`) con tokens semánticos propios ("Sello Soberano" en `src/main/webui/app/assets/css/main.css`) e iconos vía `@nuxt/icon` (Material Symbols)
- **Cliente API Frontend:** Generado automáticamente desde OpenAPI (`openapi.yaml`) usando **Orval** (`npm run build` ejecuta `orval && nuxt generate`)
- **Persistencia:** Hibernate ORM with Panache (Active Record pattern) + **Flyway** (`src/main/resources/db/migration/`)
- **Base de Datos:** PostgreSQL (esquema principal en Flyway con tipos `uuid`, `bytea`, `timestamp with time zone`; existe dependencia legacy de SQLite en `build.gradle` para referencia local)
- **Autenticación y Seguridad:** Quarkus OIDC (Google) + `AccountAugmentor` + filtros JAX-RS personalizados (`@SuperAdmin`, `@OrgRole`, `@SecuredAction`)
- **Correo Electrónico:** Resend API vía Quarkus REST Client (`ResendClient`) + plantillas **Qute** (`src/main/resources/templates/`)
- **Estándar:** Open Badges 2.0 (1EdTech) — JSON-LD, Lista de Revocación y Badge Baking (PNG `tEXt` / SVG `<openbadges:assertion>`)
- **Utilidades:** Lombok, Jackson, Hibernate Validator, SmallRye OpenAPI, Quarkus Scheduler, Commons Codec (SHA-256)

---

## 2. Arquitectura Modular del Backend

El proyecto está organizado por **módulo de dominio** bajo `src/main/java/com/gdgguadalajara/`.

### Módulos actuales

| Módulo | Responsabilidad |
| --- | --- |
| `authentication` | Sesión actual (`/api/auth/me`), login/logout OIDC y registro inicial de cuenta |
| `account` | Gestión de cuentas (`Account`), correos secundarios vinculados (`LinkedEmail`), perfil público y limpieza programada (`EmailCleanup`) |
| `issuer` | Organizaciones emisoras (`Issuer`), endpoints Open Badges 2.0 JSON-LD, lista de revocación, analíticas y listado de acreditaciones |
| `membership` | Roles de miembros dentro de una organización (`IssuerMember`: `OWNER`, `ADMIN`) |
| `badgeclass` | Definición de insignias (`BadgeClass`) y su representación JSON-LD Open Badges 2.0 |
| `assertion` | Emisión (`CreateAssertion`), reclamo (`ClaimAssertions`), visibilidad, revocación/rehabilitación y vistas públicas HTML/JSON-LD |
| `storage` | Almacenamiento binario de imágenes PNG/SVG (`Image`), validación y horneado Open Badges (`BakeImage`) |
| `mail` | Integración con Resend (`ResendClient`) y notificaciones por correo con plantillas Qute |
| `admin` | Endpoints de consulta administrativa y descarga de imagen horneada (`bakedimage`) |
| `security` | `AccountAugmentor`, anotaciones (`@SuperAdmin`, `@OrgRole`, `@SecuredAction`), filtros JAX-RS y `DomainExceptionMapper` |
| `common` | `DomainException`, paginación (`PageBuilder`, `PaginatedResponse`, `PaginationRequestParams`), `PanacheCriteria` y `TokenUtils` |

### Estructura estándar para cada módulo

Todo módulo nuevo o existente debe seguir esta estructura:

```text
src/main/java/com/gdgguadalajara/[module_name]/
├── [ModuleName]Resource.java          # Resource Layer (REST endpoints JAX-RS)
├── application/                       # Business Logic Layer (Use Cases)
│   └── [ActionName].java              # Un caso de uso por clase (e.g., CreateIssuer, RevokeAssertion)
└── model/                             # Domain Layer
    ├── [EntityName].java              # Entidad Panache (extends PanacheEntityBase)
    ├── [EnumName].java                # Enums de dominio (si aplica)
    └── dto/                           # Data Transfer Objects
        └── [Action]Request.java       # Java Records para requests/responses
```

---

## 3. Reglas Estrictas por Capa

### A. Capa de Modelo (Domain & DTOs)

- **Entidades:** Deben extender `PanacheEntityBase` y declarar explícitamente `@Table(name = "...")` y `@Column(name = "...")` en `snake_case` (ej. `badge_classes`, `created_at`).
- **Claves Primarias (UUIDv7):** Usar `UUID` con `@Id` y `@UuidGenerator(style = UuidGenerator.Style.VERSION_7)` (RFC 9562, ordenables por tiempo y amigables con índices B-Tree en PostgreSQL).
- **Timestamps:** Usar `@CreationTimestamp` (`updatable = false`) y `@UpdateTimestamp` cuando se requiera auditoría de actualización.
- **DTOs:** Implementar como Java `record`.
- **Validación:** Usar anotaciones de `jakarta.validation.constraints` (`@NotBlank`, `@Email`, `@Valid`, etc.) en los DTOs de entrada.
- **Privacidad Open Badges 2.0:** En `Assertion`, el destinatario se almacena hasheado (`sha256` en minúsculas) en `recipientEmail` para cumplir con privacidad del estándar.

### B. Capa de Aplicación (Business Logic)

- **Responsabilidad única:** Cada clase en `application/` representa un único caso de uso (ej. `CreateBadgeClass`, `RevokeAssertion`, `ClaimAssertions`).
- **Método `run()`:** Toda la lógica del caso de uso se expone a través de un método `run()` (se permite sobrecarga cuando existan distintas firmas o actores).
- **Inyección:** Anotar con `@ApplicationScoped`. Inyectar dependencias como `private final` usando Lombok (`@RequiredArgsConstructor` o `@AllArgsConstructor`).
- **Transacciones:** Usar `@Transactional` únicamente cuando haya mutaciones en base de datos.
- **Errores de dominio:** Nunca devolver `null` ni lanzar excepciones genéricas para reglas de negocio. Lanzar siempre `DomainException` (`DomainException.notFound(...)`, `DomainException.badRequest(...)`, `DomainException.forbidden(...)`).

### C. Capa de Recursos (REST API)

- **Controladores delgados:** Los `*Resource` no deben contener lógica de negocio compleja; delegan mutaciones y consultas compuestas a clases de `application/`.
- **Seguridad declarativa:**
  - `@Authenticated` para endpoints que requieren sesión OIDC.
  - `@SuperAdmin` para acciones exclusivas de administradores de plataforma.
  - `@OrgRole({ MemberRole.OWNER, MemberRole.ADMIN })` para acciones de miembros de una organización (requiere parámetro de ruta `issuerUuid`).
  - `@SecuredAction({ MemberRole.OWNER })` permite además bypass automático para `SuperAdmin` (usado en gestión de membresías).
- **Paginación:** Usar `PaginationRequestParams`, `PageBuilder` o `PanacheCriteria` (nunca construir strings HQL dinámicos manualmente).
- **OpenAPI + Orval:** Al modificar endpoints o DTOs, mantener las anotaciones limpias para que SmallRye OpenAPI genere `src/main/webui/openapi.yaml` y Orval regenere los servicios/modelos de TypeScript en `src/main/webui/app/services/` y `app/models/`.

---

## 4. Documentación del Proyecto

Antes de implementar nuevas funcionalidades, consulta la documentación viva en el repositorio:

- **[README.md](README.md):** Visión general, stack y arranque rápido.
- **[docs/TOPOLOGY.md](docs/TOPOLOGY.md):** Topología completa del sistema, arquitectura modular, diagrama ER, seguridad y flujos Open Badges 2.0 (todos los diagramas en Mermaid).
- **[docs/USER_STORIES.md](docs/USER_STORIES.md):** Historias de usuario de flujos actuales, funcionalidades planificadas (revocación, seguimiento/reenvío de correos, reclamo por QR, edición de organizaciones) y hoja de ruta.
- **[BRANDING.md](BRANDING.md):** Identidad visual "Sello Soberano".

---

## 5. Convenciones de Desarrollo

- **Live Coding:** `./gradlew quarkusDev -Dvertx.disableURIValidation=true`
- **Idioma:** Nombres de clases, variables, métodos y rutas en **inglés**. Mensajes de error, validaciones, correos y textos de UI orientados al usuario en **español**.
- **Inferencia de tipos:** Preferir `var` para variables locales cuando el tipo sea evidente.
- **Migraciones:** Todo cambio de esquema de base de datos debe registrarse como una nueva migración versionada de Flyway en `src/main/resources/db/migration/V{major}.{minor}.{patch}__{Description}.sql`.
