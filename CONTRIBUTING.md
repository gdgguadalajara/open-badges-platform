# Guía de Contribución

¡Gracias por tu interés en contribuir a **Open Badges Platform** del **Google Developer Group (GDG) Guadalajara**!

Este proyecto es de código abierto y valoramos enormemente cualquier mejora en código, diseño, pruebas o documentación.

---

## Código de Conducta

Este proyecto y todos sus participantes se rigen por nuestro [Código de Conducta](CODE_OF_CONDUCT.md). Al participar, te comprometes a mantener un entorno respetuoso y colaborativo.

---

## Stack Tecnológico

- **Backend:** Java 21 + Quarkus (Gradle), Hibernate ORM with Panache, Flyway, SmallRye OpenAPI, Qute.
- **Frontend:** Nuxt 4 (Vue 3, SPA `ssr: false`) servido mediante **Quarkus Quinoa** (`src/main/webui`).
- **Estilos:** Tailwind CSS v4 con tokens semánticos propios ("Sello Soberano" en `src/main/webui/app/assets/css/main.css`) e iconos vía `@nuxt/icon` (Material Symbols).
- **Cliente API:** Generado automáticamente desde `openapi.yaml` con **Orval** (`app/services/` y `app/models/`).
- **Base de Datos:** PostgreSQL 16 (extensión `pg_trgm`, claves primarias **UUIDv7**).
- **Autenticación:** Quarkus OIDC con Google.
- **Correo electrónico:** Resend API (producción) o **MailDotNull** (mock local en desarrollo).

Antes de programar, revisa la documentación viva del repositorio:
- [`AGENTS.md`](AGENTS.md) — Arquitectura por módulos, convenciones estrictas por capa y reglas del proyecto.
- [`docs/TOPOLOGY.md`](docs/TOPOLOGY.md) — Topología completa, diagrama ER, seguridad y flujos Open Badges 2.0.
- [`docs/USER_STORIES.md`](docs/USER_STORIES.md) — Historias de usuario y roadmap.
- [`BRANDING.md`](BRANDING.md) — Identidad visual "Sello Soberano".

---

## Prerrequisitos

1. **Java JDK 21** (obligatorio; versiones más recientes como JDK 25 son incompatibles con la versión actual de Lombok). Recomendamos gestionarlo con [SDKMAN!](https://sdkman.io/).
2. **PostgreSQL 16** (local o en contenedor con Docker/Podman) con permisos para habilitar la extensión `pg_trgm`.
3. **Git**.
4. **Node.js 20+** *(opcional: Quinoa gestiona Node/npm automáticamente, pero tenerlo instalado es útil para ejecutar scripts en `src/main/webui`)*.

---

## Configuración del Entorno Local (Quick Start)

### 1. Clonar el repositorio

```bash
git clone https://github.com/gdgguadalajara/open-badges-platform.git
cd open-badges-platform
```

### 2. Levantar PostgreSQL en local

Si usas Docker o Podman:

```bash
docker run -d \
  --name obp-postgres \
  -e POSTGRES_DB=open-badges-platform \
  -e POSTGRES_USER=obp \
  -e POSTGRES_PASSWORD=obp \
  -p 5432:5432 \
  postgres:16-alpine
```

Al arrancar Quarkus, **Flyway** aplicará automáticamente las migraciones en `src/main/resources/db/migration/` (`V1.0.0` en adelante), incluyendo la extensión `pg_trgm`.

### 3. Configurar variables de entorno

> [!CAUTION]
> **Nunca hagas `git add` ni `git commit` de `src/main/resources/application.properties` con credenciales locales.** Usa siempre variables de entorno.

| Variable de Entorno | Propiedad Equivalente | Descripción |
| --- | --- | --- |
| `QUARKUS_DATASOURCE_JDBC_URL` | `quarkus.datasource.jdbc.url` | URL JDBC de PostgreSQL (ej. `jdbc:postgresql://localhost:5432/open-badges-platform`) |
| `QUARKUS_DATASOURCE_USERNAME` | `quarkus.datasource.username` | Usuario de PostgreSQL |
| `QUARKUS_DATASOURCE_PASSWORD` | `quarkus.datasource.password` | Contraseña de PostgreSQL |
| `QUARKUS_OIDC_CLIENT_ID` | `quarkus.oidc.client-id` | Client ID de OAuth 2.0 (Google Cloud Console) |
| `QUARKUS_OIDC_CREDENTIALS_SECRET` | `quarkus.oidc.credentials.secret` | Client Secret de OAuth 2.0 (Google) |
| `COM_GDGGUADALAJARA_OPEN_BADGES_PLATFORM_DOMAIN` | `com.gdgguadalajara.open-badges-platform.domain` | URL pública base (en dev: `http://localhost:8080`) |
| `QUARKUS_REST_CLIENT_RESEND_API_URL` | `quarkus.rest-client.resend-api.url` | URL de Resend (`https://api.resend.com`) o instancia local de MailDotNull |
| `RESEND_API_KEY` | `resend.api.key` | API Key de Resend (en dev con MailDotNull puede ser cualquier cadena) |
| `RESEND_FROM` | `resend.from` | Remitente de correos (ej. `Open Badges <noreply@tudominio.com>`) |

**Tip para correos en local (sin consumir cuota de Resend):**
Puedes levantar [MailDotNull](https://github.com/maildotnull/maildotnull) en contenedor (puerto `8025`) y apuntar `QUARKUS_REST_CLIENT_RESEND_API_URL=http://localhost:8025` para inspeccionar todos los correos enviados (incluyendo lotes `/emails/batch`).

### 4. Ejecutar en modo desarrollo (Live Coding)

```bash
./gradlew quarkusDev -Dvertx.disableURIValidation=true
```

- **¿Por qué `-Dvertx.disableURIValidation=true`?** Evita falsos positivos de validación de URIs en el proxy de desarrollo entre Quarkus y Nuxt.
- **Generación automática de cliente API (Orval):** Al iniciar el servidor de desarrollo, Quinoa ejecuta `orval && nuxt dev`, generando automáticamente `app/services/` y `app/models/` a partir de `src/main/webui/openapi.yaml`. Si modificas endpoints REST durante el desarrollo y necesitas regenerar los clientes manualmente:
  ```bash
  cd src/main/webui && npx orval
  ```
- La aplicación quedará disponible en `http://localhost:8080`.

---

## Convenciones y Flujo de Contribución

1. **Haz un Fork** del repositorio y parte siempre desde la rama **`dev`**.
2. Crea una rama descriptiva (`feat/...`, `fix/...`, `docs/...`, `refactor/...`).
3. Sigue las reglas de arquitectura de [`AGENTS.md`](AGENTS.md):
   - Nombres de clases, variables, métodos, rutas y commits en **inglés**.
   - Textos de interfaz, errores y correos orientados al usuario en **español** claro.
   - Cambios de esquema de BD únicamente mediante nuevas migraciones Flyway (`V{major}.{minor}.{patch}__{Description}.sql`).
4. Usa **Conventional Commits** en inglés:
   - `Feat(Scope): ...`, `Fix(Scope): ...`, `Refactor(Scope): ...`, `Docs(Scope): ...`, `Perf(Scope): ...`, `Chore(Scope): ...`.
5. Verifica que compila antes de abrir tu PR:
   ```bash
   ./gradlew compileJava
   cd src/main/webui && npm run generate
   ```
6. Abre un **Pull Request** hacia la rama **`dev`**.

---

## ¿Necesitas ayuda?

Si tienes dudas sobre cómo configurar tu entorno o quieres proponer una mejora, abre un **Issue** en el repositorio o acércate a la comunidad de **GDG Guadalajara**.
