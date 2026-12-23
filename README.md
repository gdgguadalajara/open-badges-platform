![Open Badges platform](src/main/webui/public/brand/logo.svg)

---

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-blue.svg)](LICENSE)

**Sovereign, Immutable, and Standard-Compliant Recognition.**

Plataforma Open Source para emitir, administrar, reclamar y verificar insignias digitales bajo el estándar **Open Badges 2.0 (1EdTech)** de forma soberana, desarrollada por la comunidad **GDG Guadalajara**.

---

## ✨ Capacidades Principales

- **Autenticación soberana con Google OIDC:** Inicio de sesión, registro de cuenta y vinculación de múltiples correos electrónicos verificados para reclamar credenciales emitidas previamente.
- **Gestión multi-organización:** Administradores de plataforma dan de alta organizaciones emisoras (`Issuer`) y asignan líderes (`OWNER` / `ADMIN`).
- **Emisión Open Badges 2.0:** Creación de clases de insignia (`BadgeClass`), emisión masiva por correo electrónico, generación de JSON-LD conforme al estándar y notificaciones vía Resend.
- **Badge Baking (PNG y SVG):** Descarga de imágenes con la acreditación JSON-LD incrustada directamente en los metadatos del archivo.
- **Verificación pública y Revocación:** Perfiles públicos de usuario (`/u/{accountUuid}`), páginas verificables de acreditación (`/api/v2/assertions/{uuid}` con negociación de contenido HTML / `application/ld+json`) y lista oficial de revocación por emisor (`/api/v2/issuers/{issuerUuid}/revocations`).
- **Analíticas por organización:** Seguimiento de insignias emitidas, reclamadas y revocadas.

---

## 📚 Documentación del Proyecto

| Documento | Contenido |
| --- | --- |
| **[docs/TOPOLOGY.md](docs/TOPOLOGY.md)** | Topología completa de la aplicación, arquitectura de contenedores y módulos, modelo entidad-relación (ER), flujos de seguridad y ciclo Open Badges 2.0 (diagramas Mermaid). |
| **[docs/USER_STORIES.md](docs/USER_STORIES.md)** | Historias de usuario actuales, flujos planificados (revocación avanzada, estado y reenvío de correos, reclamo por código QR en eventos masivos, edición de organizaciones) e ideas de roadmap. |
| **[BRANDING.md](BRANDING.md)** | Guía de identidad visual **"Sello Soberano"** (paleta navy/teal/dorado, tipografía y logos). |
| **[AGENTS.md](AGENTS.md)** | Arquitectura por capas, convenciones de código y reglas para desarrollo asistido por IA. |
| **[CONTRIBUTING.md](CONTRIBUTING.md)** | Guía de contribución y flujo de Pull Requests. |

---

## 🚀 Stack Tecnológico

Monolito modular moderno optimizado para despliegue ligero y alto rendimiento:

- **Backend:** Java 21 + Quarkus (Hibernate ORM with Panache, Flyway, Qute, Scheduler, OIDC, SmallRye OpenAPI).
- **Frontend:** Nuxt 4 (Vue 3 SPA) servido por **Quarkus Quinoa** (`src/main/webui`), con cliente API autogenerado mediante **Orval**.
- **Estilos:** Tailwind CSS v4 con tokens semánticos propios (modo claro y oscuro) + `@nuxt/icon`.
- **Base de Datos:** PostgreSQL + migraciones versionadas con Flyway.
- **Correo Transaccional:** Resend API + plantillas HTML con Qute.

---

## 🛠️ Inicio Rápido (Desarrollo Local)

### Pre-requisitos

- **Java JDK 21**
- **PostgreSQL** (o base de datos configurada en propiedades locales)
- Credenciales OIDC de **Google** y API Key de **Resend**

### Configuración

Configura las propiedades locales en `src/main/resources/application.properties` o mediante variables de entorno (por ejemplo `QUARKUS_OIDC_CLIENT_ID`, `QUARKUS_OIDC_CREDENTIALS_SECRET`, `RESEND_API_KEY`, `QUARKUS_DATASOURCE_JDBC_URL`).

> **Importante:** Nunca subas credenciales ni secretos reales al repositorio Git.

### Ejecutar en modo desarrollo

```bash
./gradlew quarkusDev -Dvertx.disableURIValidation=true
```

Una vez iniciado:
- **Aplicación web:** `http://localhost:8080`
- **Swagger / OpenAPI UI:** `http://localhost:8080/q/swagger-ui` (en modo `dev`)

---

## 🤝 Cómo Contribuir

¡Las contribuciones son bienvenidas!

1. Lee nuestro **[Código de Conducta](CODE_OF_CONDUCT.md)**.
2. Revisa la **[Guía de Contribución](CONTRIBUTING.md)** y la arquitectura en **[AGENTS.md](AGENTS.md)**.
3. Consulta las historias de usuario y el roadmap en **[docs/USER_STORIES.md](docs/USER_STORIES.md)**.

---

## 📜 Licencia

Este proyecto es **Software Libre** bajo la licencia **GNU Affero General Public License v3.0 (AGPL-3.0)**.

> Tienes la libertad de usar, estudiar, compartir y modificar el software. Si modificas este software y lo ofreces como un servicio a través de una red (SaaS), **estás obligado a compartir el código fuente completo** de tu versión modificada bajo la misma licencia.

Consulta el archivo [LICENSE](LICENSE) para más detalles.

---

Hecho con ❤️ por el **GDG Guadalajara**.
