# Topología de la Aplicación — Open Badges Platform

Este documento describe la arquitectura completa de **Open Badges Platform** (GDG Guadalajara): su contexto de sistema, contenedores, módulos internos, modelo de datos, seguridad, cumplimiento Open Badges 2.0 y frontend. Todos los diagramas están construidos en **Mermaid**.

---

## 1. Contexto del Sistema

Muestra los actores que interactúan con la plataforma y los sistemas externos de los que depende.

```mermaid
flowchart TB
    subgraph Actores
        SA["SuperAdmin\n(Admin de Plataforma)"]
        OA["Org Owner / Admin\n(Líder de Organización)"]
        REC["Destinatario / Usuario\n(Poseedor de Insignias)"]
        VER["Verificador Externo\n(Reclutador / Validador OB 2.0)"]
    end

    OBP["Open Badges Platform\n(Quarkus + Nuxt 4 SPA)"]

    subgraph Externos["Servicios Externos"]
        GOOGLE["Google OIDC\n(Autenticación OAuth2)"]
        RESEND["Resend API\n(Envío de Correos)"]
        DB[("PostgreSQL\n(Datos + Imágenes + Flyway)")]
    end

    SA -->|"Alta de emisores y\nasignación inicial"| OBP
    OA -->|"Gestión de miembros, badges,\nemisión y revocación"| OBP
    REC -->|"Reclamo, perfil público,\nvisibilidad y descarga PNG/SVG"| OBP
    VER -->|"Verificación HTML / JSON-LD\ny lista de revocación"| OBP

    OBP <-->|"Flujo OIDC / UserInfo"| GOOGLE
    OBP -->|"REST Client + Qute HTML"| RESEND
    RESEND -.->|"Notificaciones y\ncódigos de verificación"| REC
    OBP <-->|"Hibernate ORM Panache\n+ Flyway"| DB
```

---

## 2. Topología de Contenedores y Runtime

La plataforma corre como un **monolito modular autocontenido** en JVM (Java 21 + Quarkus). **Quarkus Quinoa** compila y sirve los activos estáticos de Nuxt 4 desde el mismo servidor HTTP, evitando problemas de CORS y simplificando el despliegue.

```mermaid
flowchart LR
    CLIENT["Navegador / Cliente HTTP"]

    subgraph QUARKUS["Quarkus Runtime (Java 21 — Puerto 8080)"]
        direction TB
        HTTP["Vert.x HTTP Server\n+ Proxy Forwarding"]

        subgraph SPA["Frontend Embeed (Quarkus Quinoa)"]
            NUXT["Nuxt 4 SPA (ssr: false)\nVue 3 + Tailwind CSS v4"]
        end

        subgraph API["REST API (/api/*)"]
            FILTERS["Filtros de Seguridad\nOIDC + AccountAugmentor +\nSuperAdmin / OrgRole / SecuredAction"]
            RESOURCES["JAX-RS Resources\n(Thin Controllers)"]
            USECASES["Application Layer\n(Use Cases .run())"]
        end

        subgraph ENGINE["Servicios Internos"]
            QUTE["Qute Templates\n(HTML Assertion + Emails)"]
            BAKE["BakeImage\n(PNG tEXt / SVG XML)"]
            SCHED["Quarkus Scheduler\n(EmailCleanup cada 1h)"]
            OPENAPI["SmallRye OpenAPI\n(/q/swagger-ui + openapi.yaml)"]
        end

        ORM["Hibernate ORM + Panache\n+ Flyway Migrations"]
    end

    GOOGLE["Google OIDC"]
    RESEND["Resend API"]
    PG[("PostgreSQL")]

    CLIENT --> HTTP
    HTTP -->|"Rutas SPA\n(/* excepto /api, /q)"| NUXT
    HTTP -->|"/api/*"| FILTERS
    NUXT -->|"Fetch (Orval Client)"| FILTERS
    FILTERS --> RESOURCES --> USECASES
    USECASES --> QUTE
    USECASES --> BAKE
    USECASES --> ORM
    USECASES -->|"ResendClient"| RESEND
    FILTERS <-->|"Validación OIDC"| GOOGLE
    SCHED --> ORM
    ORM <--> PG
```

---

## 3. Arquitectura Modular del Backend

El código fuente en `src/main/java/com/gdgguadalajara/` sigue una división por dominio de negocio. Cada módulo encapsula su capa REST (`*Resource`), casos de uso (`application/`) y entidades/DTOs (`model/`).

```mermaid
flowchart TD
    subgraph Core["Módulos Transversales"]
        COMMON["common\nDomainException, PageBuilder,\nPanacheCriteria, TokenUtils"]
        SECURITY["security\nAccountAugmentor, @SuperAdmin,\n@OrgRole, @SecuredAction,\nDomainExceptionMapper"]
    end

    subgraph Identity["Identidad y Acceso"]
        AUTH["authentication\nAuthenticationResource\nGetCurrentSession"]
        ACCOUNT["account\nAccount, LinkedEmail,\nRegister/Update/LinkEmail,\nEmailCleanup"]
    end

    subgraph Orgs["Organizaciones y Roles"]
        ISSUER["issuer\nIssuer, IssuerResource,\nBuildRevocationList,\nBuildBadgeIssuanceSummary"]
        MEMBERSHIP["membership\nIssuerMember (OWNER/ADMIN),\nMembershipResource"]
    end

    subgraph Credentials["Credenciales Open Badges 2.0"]
        BADGE["badgeclass\nBadgeClass, BadgeClassResource,\nCreate/RemoveBadgeClass"]
        ASSERTION["assertion\nAssertion, Create/Claim/Revoke/\nUnrevoke/Visibility/Public"]
        STORAGE["storage\nImage, ImageResource,\nImageValidator, BakeImage"]
        ADMIN["admin\nAdminResource\n(consultas + bakedimage)"]
    end

    subgraph Comms["Comunicaciones"]
        MAIL["mail\nResendClient,\nSendBadgeMailNotification,\nSendLinkEmailMailNotification"]
    end

    SECURITY --> ACCOUNT
    SECURITY --> MEMBERSHIP
    SECURITY --> ASSERTION

    AUTH --> ACCOUNT
    AUTH --> MEMBERSHIP

    ACCOUNT --> MAIL
    ACCOUNT --> ASSERTION

    ISSUER --> BADGE
    ISSUER --> ASSERTION
    ISSUER --> MEMBERSHIP

    MEMBERSHIP --> ISSUER
    MEMBERSHIP --> ACCOUNT

    BADGE --> ISSUER
    BADGE --> STORAGE

    ASSERTION --> BADGE
    ASSERTION --> ACCOUNT
    ASSERTION --> MAIL

    ADMIN --> ISSUER
    ADMIN --> BADGE
    ADMIN --> ASSERTION
    ADMIN --> STORAGE

    AUTH -.-> COMMON
    ACCOUNT -.-> COMMON
    ISSUER -.-> COMMON
    MEMBERSHIP -.-> COMMON
    BADGE -.-> COMMON
    ASSERTION -.-> COMMON
```

> **Nota arquitectónica actual:** Actualmente coexisten dos anotaciones de autorización por organización: `@OrgRole` (en `IssuerBadgeClassResource` e `IssuerAssertionResource`, sin bypass para SuperAdmin) y `@SecuredAction` (en `MembershipResource` y `IssuerResource#getMembers`, con bypass para SuperAdmin). Conviene documentar y eventualmente unificar ambas políticas.

---

## 4. Modelo Entidad-Relación (Estado Actual)

Refleja el esquema real en `snake_case` con claves primarias **UUIDv7** definido en `src/main/resources/db/migration/V1.0.0__Initial_Schema.sql`.

```mermaid
erDiagram
    accounts {
        uuid id PK "UUIDv7"
        varchar email UK "Correo principal OIDC"
        varchar full_name
        boolean is_super_admin
        timestamptz created_at
    }

    linked_emails {
        uuid id PK "UUIDv7"
        uuid account_id FK
        varchar email
        boolean verified
        varchar verification_code
        timestamptz expires_at
    }

    issuers {
        uuid id PK "UUIDv7"
        varchar name
        text description
        varchar url
        varchar email
        varchar logo_url
        text json_payload "Open Badges 2.0 Profile"
        timestamptz created_at
    }

    issuer_members {
        uuid id PK "UUIDv7"
        uuid issuer_id FK "UK con account_id"
        uuid account_id FK "UK con issuer_id"
        varchar role "OWNER | ADMIN"
        timestamptz created_at
    }

    images {
        uuid id PK "UUIDv7"
        varchar content_type "image/png | image/svg+xml"
        bytea data
        timestamptz created_at
    }

    badge_classes {
        uuid id PK "UUIDv7"
        uuid issuer_id FK
        uuid image_id FK
        varchar name
        text description
        text criteria_md
        text json_payload "Open Badges 2.0 BadgeClass"
        timestamptz created_at
    }

    assertions {
        uuid id PK "UUIDv7"
        uuid badge_class_id FK "UK con recipient_email"
        uuid account_id FK "Nullable hasta ser reclamada"
        varchar recipient_email "SHA-256 hex del correo"
        text json_payload "Open Badges 2.0 Assertion"
        text html_payload "Vista HTML pre-renderizada"
        boolean is_public
        boolean is_revoked
        varchar revocation_reason
        varchar evidence
        timestamptz issued_on
    }

    accounts ||--o{ linked_emails : "vincula correos secundarios"
    accounts ||--o{ issuer_members : "pertenece a"
    issuers ||--o{ issuer_members : "tiene miembros"
    issuers ||--o{ badge_classes : "define"
    images ||--o{ badge_classes : "ilustra"
    badge_classes ||--o{ assertions : "se emite como"
    accounts |o--o{ assertions : "reclama y posee"
```

### 4.1 Extensión de Modelo Propuesta (Próximas Funcionalidades)

Entidades adicionales recomendadas para soportar seguimiento/reenvío de correos, reclamo por código QR y auditoría (detalladas en [USER_STORIES.md](USER_STORIES.md)):

```mermaid
erDiagram
    Assertion ||--o{ EmailDelivery : "registra envíos"
    BadgeClass ||--o{ ClaimCampaign : "habilita reclamo QR"
    ClaimCampaign ||--o{ ClaimRedemption : "registra canjes"
    Account ||--o{ ClaimRedemption : "canjea"
    Account ||--o{ AuditLog : "ejecuta acciones"

    EmailDelivery {
        uuid id PK
        uuid assertion_id FK
        varchar providerMessageId "ID devuelto por Resend"
        varchar recipientEmailHash "SHA-256"
        varchar recipientHint "ej. u***@gmail.com"
        varchar status "QUEUED | SENT | DELIVERED | BOUNCED | FAILED"
        text lastError
        int attemptCount
        timestamptz lastAttemptAt
        timestamptz createdAt
    }

    ClaimCampaign {
        uuid id PK
        uuid badge_class_id FK
        varchar code UK "Token o slug corto para QR"
        varchar title "ej. DevFest GDL 2026"
        boolean isActive
        int maxClaims "Nullable = ilimitado"
        int currentClaims
        timestamptz startsAt
        timestamptz expiresAt
        boolean rotatingTokenEnabled "Anti-abuso en pantalla"
        timestamptz createdAt
    }

    ClaimRedemption {
        uuid id PK
        uuid campaign_id FK
        uuid account_id FK
        uuid assertion_id FK
        timestamptz claimedAt
    }

    AuditLog {
        uuid id PK
        uuid actor_account_id FK
        uuid issuer_id FK
        varchar action "REVOKE | UNREVOKE | UPDATE_ISSUER | RESEND_EMAIL"
        varchar targetType
        uuid targetId
        text metadataJson
        timestamptz createdAt
    }
```

---

## 5. Topología de Seguridad, Autenticación y Autorización

```mermaid
sequenceDiagram
    actor User as Usuario
    participant SPA as Nuxt 4 SPA
    participant OIDC as Quarkus OIDC + Google
    participant Aug as AccountAugmentor
    participant Claim as ClaimAssertions
    participant Filter as Filtros JAX-RS<br/>(SuperAdmin / OrgRole / SecuredAction)
    participant Res as Resource / UseCase

    User->>SPA: Navega a ruta protegida
    SPA->>OIDC: GET /api/auth/me (middleware auth.global.ts)
    alt Sin sesión OIDC
        OIDC-->>SPA: 302 Redirect a Google Login
        SPA-->>User: Redirige a /login -> /api/auth/login
        User->>OIDC: Autentica con Google
        OIDC-->>Aug: SecurityIdentity + UserInfo (email, name)
        Aug->>Aug: Busca Account por email<br/>(si es super-admin configurado, auto-crea Account)
        opt Account existe
            Aug->>Claim: Reclama Assertions huérfanas<br/>por SHA-256 de email principal + linkedEmails
        end
    end

    alt Usuario autenticado sin Account (primer ingreso)
        SPA-->>User: Redirige a /register (aceptar términos y nombre)
        User->>Res: POST /api/auth/register
        Res->>Claim: Reclama Assertions pendientes
    end

    User->>Filter: Petición a endpoint protegido
    Filter->>Filter: Valida @Authenticated +<br/>@SuperAdmin / @OrgRole / @SecuredAction
    alt Sin permisos
        Filter-->>User: 403 Forbidden (JSON error)
    else Autorizado
        Filter->>Res: Ejecuta caso de uso .run()
        Res-->>User: 200 OK / DomainException mapeada
    end
```

---

## 6. Topología Open Badges 2.0 (Verificación y Badge Baking)

La plataforma implementa verificación alojada (**Hosted Verification**) conforme a Open Badges 2.0 (1EdTech):

```mermaid
flowchart LR
    subgraph Emision["1. Emisión"]
        E1["CreateAssertion"] --> E2["SHA-256(email)"]
        E2 --> E3["Genera AssertionJsonLd\n(verify: hosted)"]
        E3 --> E4["Renderiza htmlPayload\n(Qute)"]
    end

    subgraph Endpoints["2. Endpoints Públicos Open Badges 2.0"]
        A["GET /api/v2/assertions/{id}\nAccept: application/ld+json -> JSON-LD\nAccept: text/html -> HTML"]
        B["GET /api/v2/badges/{id}\nBadgeClass JSON-LD"]
        I["GET /api/v2/issuers/{id}\nIssuer Profile JSON-LD"]
        R["GET /api/v2/issuers/{id}/revocations\nRevocationList JSON-LD"]
        IMG["GET /api/storage/images/{id}\nPNG / SVG original"]
    end

    subgraph Baking["3. Badge Baking"]
        BK["GET /api/admin/assertions/{id}/bakedimage"]
        PNG["PNG: Chunk tEXt 'openbadges'\ncon Assertion JSON-LD"]
        SVG["SVG: Elemento <openbadges:assertion>\ncon verify URL y CDATA JSON-LD"]
    end

    E3 --> A
    E4 --> A
    A -->|"badge URL"| B
    B -->|"issuer URL"| I
    B -->|"image URL"| IMG
    I -->|"revocationList URL"| R
    BK --> PNG
    BK --> SVG
```

---

## 7. Topología del Frontend (Nuxt 4 + Orval)

El frontend vive en `src/main/webui/` y se compila de forma estática (`nuxt generate`) para ser servido por Quinoa.

```mermaid
flowchart TB
    subgraph Codegen["Pipeline de Tipos y Servicios"]
        OAS["SmallRye OpenAPI\n(openapi.yaml)"] --> ORVAL["Orval 8\n(orval.config.js)"]
        ORVAL --> MODELS["app/models/*.ts\n(DTOs tipados)"]
        ORVAL --> SERVICES["app/services/*/*.ts\n(Fetch Clients por Resource)"]
    end

    subgraph App["Nuxt 4 SPA (src/main/webui/app)"]
        MW["middleware/auth.global.ts\n(Rutas públicas vs privadas)"]
        COMP["composables/\nuseAuth, useTheme, useParams"]
        GUARDS["Componentes de Guard\nOnlySuperUsers, OnlyMembers,\nOnlySuperUsersOrMembers"]

        subgraph PublicPages["Páginas Públicas"]
            P1["/ (Landing)"]
            P2["/login, /register, /logout"]
            P3["/badges/:badgeId"]
            P4["/organizations/:id"]
            P5["/u/:accountUuid (Perfil Público)"]
            P6["/terms, /privacy"]
        end

        subgraph PrivatePages["Páginas Autenticadas"]
            A1["/profile (Mi cuenta y correos vinculados)"]
            A2["/badges (Mis insignias y visibilidad)"]
            A3["/hubs (Panel de organizaciones del usuario)"]
            A4["/organizations y /organizations/new"]
            A5["/organizations/:id/badges/new"]
            A6["/organizations/:id/badge/:badgeId\n(Emisión, destinatarios y revocación)"]
        end
    end

    SERVICES --> COMP
    SERVICES --> PublicPages
    SERVICES --> PrivatePages
    MW --> COMP
    GUARDS --> PrivatePages
```

---

## 8. Inventario de Endpoints REST Actuales

| Grupo | Método y Ruta | Seguridad | Descripción |
| --- | --- | --- | --- |
| **Auth** | `GET /api/auth/me` | `@Authenticated` | Sesión actual, membresías y correos vinculados |
| **Auth** | `POST /api/auth/register` | `@Authenticated` | Registra nueva cuenta aceptando términos |
| **Auth** | `GET /api/auth/login` / `logout` | `@Authenticated` | Redirección post-login OIDC y cierre de sesión |
| **Account** | `PUT /api/me/account` | `@Authenticated` | Actualiza datos básicos de la cuenta |
| **Account** | `POST /api/me/account/linked-emails` | `@Authenticated` | Solicita vincular un correo secundario |
| **Account** | `GET /api/me/account/confirm-linked-emails/{code}` | `@Authenticated` | Confirma correo secundario y reclama insignias |
| **Account** | `GET /api/v2/accounts/{accountUuid}` | Pública | Perfil público de un usuario |
| **Account** | `GET /api/v2/accounts/{accountUuid}/assertions` | Pública | Insignias públicas de un usuario |
| **Issuer** | `POST /api/v2/issuers` | `@SuperAdmin` | Crea nueva organización emisora |
| **Issuer** | `GET /api/v2/issuers` | Pública | Lista paginada de organizaciones |
| **Issuer** | `GET /api/v2/issuers/{issuerUuid}` | Pública | JSON-LD Open Badges 2.0 del emisor |
| **Issuer** | `GET /api/v2/issuers/{issuerUuid}/revocations` | Pública | Lista de revocación Open Badges 2.0 |
| **Issuer** | `GET /api/v2/issuers/{issuerUuid}/members` | `@SecuredAction(OWNER)` | Lista miembros de la organización |
| **Membership** | `POST/PUT/DELETE /api/memberships/issuers/{issuerUuid}/accounts[/{accountUuid}]` | `@SecuredAction(OWNER)` | Agrega, actualiza rol o elimina miembros |
| **BadgeClass** | `GET /api/v2/badges/{uuid}` | Pública | JSON-LD Open Badges 2.0 de la insignia |
| **BadgeClass** | `GET /api/v2/issuers/{issuerUuid}/badges` | Pública | Lista paginada de insignias de un emisor |
| **BadgeClass** | `POST/DELETE /api/v2/issuers/{issuerUuid}/badges[/{uuid}]` | `@OrgRole(OWNER, ADMIN)` | Crea o elimina una BadgeClass |
| **BadgeClass** | `GET /api/v2/issuers/{issuerUuid}/badges/analytics` | `@OrgRole(OWNER, ADMIN)` | Resumen de analíticas por insignia |
| **BadgeClass** | `GET /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/analytics` | `@OrgRole(OWNER, ADMIN)` | Analíticas de una insignia específica |
| **BadgeClass** | `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/revoke` | `@OrgRole(OWNER, ADMIN)` | Revocación masiva de acreditaciones de una insignia |
| **Assertion** | `POST /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions` | `@OrgRole(OWNER)` | Emite insignias por lista de correos y envía notificación |
| **Assertion** | `GET /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions` | `@OrgRole(OWNER, ADMIN)` | Lista destinatarios/acreditaciones con filtros |
| **Assertion** | `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/{assertionUuid}/revoke` | `@OrgRole(OWNER, ADMIN)` | Revoca una acreditación individual |
| **Assertion** | `PATCH /api/v2/issuers/{issuerUuid}/badges/{badgeClassUuid}/assertions/{assertionUuid}/unrevoke` | `@OrgRole(OWNER, ADMIN)` | Rehabilita una acreditación revocada |
| **Assertion** | `GET /api/me/assertions` | `@Authenticated` | Lista mis insignias reclamadas |
| **Assertion** | `PUT /api/me/assertions/{uuid}/visibility` | `@Authenticated` | Cambia visibilidad pública/privada |
| **Assertion** | `GET /api/v2/assertions/{uuid}` | Pública | Verificación OB 2.0 (HTML o `application/ld+json`) |
| **Storage/Admin** | `GET /api/storage/images/{uuid}` | Pública | Sirve imagen original PNG/SVG |
| **Storage/Admin** | `GET /api/admin/assertions/{assertionUuid}/bakedimage` | `@Authenticated` | Descarga imagen horneada con JSON-LD |
