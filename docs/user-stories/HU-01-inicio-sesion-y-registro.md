# HU-01: Inicio de sesión con Google y registro de cuenta

| Campo | Valor |
| --- | --- |
| **ID** | `HU-01` |
| **Épica** | Épica 1 — Autenticación, Registro y Cuentas |
| **Estado** | ✅ Implementado |
| **Actor** | Usuario / Destinatario |
| **Dependencias** | Google OIDC (`quarkus-oidc`) |

---

## Historia de Usuario

> **Como** usuario nuevo o recurrente,
> **quiero** iniciar sesión con mi cuenta de Google y completar mi registro aceptando los términos,
> **para** acceder a la plataforma y reclamar automáticamente las insignias enviadas a mi correo.

---

## Contexto

La autenticación se delega a Google OIDC mediante Quarkus. `AccountAugmentor` enriquece la identidad en cada sesión: auto-crea cuentas de `SuperAdmin` si el correo está configurado en propiedades y dispara `ClaimAssertions` para vincular credenciales emitidas previamente.

---

## Criterios de Aceptación

- [x] El usuario puede iniciar sesión con su cuenta de Google desde `/login` (`/api/auth/login`).
- [x] Si el usuario autenticado aún no tiene un registro `Account`, el middleware `auth.global.ts` lo redirige a `/register`.
- [x] El registro (`POST /api/auth/register`) exige nombre completo y aceptación explícita de términos y condiciones (`acceptedLegal = true`).
- [x] Si el correo pertenece a la lista de `super-admins`, `AccountAugmentor` crea automáticamente el `Account` con `isSuperAdmin = true`.
- [x] Al iniciar sesión o registrarse, `ClaimAssertions` vincula automáticamente todas las `Assertion` huérfanas cuyo `recipientEmail` coincida con el hash SHA-256 del correo principal del usuario.
- [x] El usuario puede cerrar sesión (`/api/auth/logout`) limpiando la sesión OIDC.

---

## Flujo

```mermaid
sequenceDiagram
    actor User as Usuario
    participant SPA as Nuxt 4 SPA
    participant OIDC as Google OIDC
    participant Aug as AccountAugmentor
    participant API as AuthenticationResource

    User->>SPA: Clic en "Iniciar sesión con Google"
    SPA->>OIDC: GET /api/auth/login
    OIDC-->>Aug: SecurityIdentity + UserInfo (email, name)
    Aug->>Aug: Busca Account (o auto-crea SuperAdmin)
    opt Account existe
        Aug->>Aug: ClaimAssertions.run(account)
        Aug-->>SPA: Redirige a /profile
    end
    opt Account no existe
        SPA-->>User: Redirige a /register
        User->>API: POST /api/auth/register (name, acceptedLegal)
        API-->>User: Account creado + insignias reclamadas
    end
```

---

## Referencia Técnica Actual

- **Backend:**
  - `authentication/AuthenticationResource.java` (`GET /api/auth/me`, `POST /api/auth/register`, `GET /api/auth/login`, `GET /api/auth/logout`)
  - `security/AccountAugmentor.java`
  - `account/application/RegisterAccount.java`
  - `assertion/application/ClaimAssertions.java`
- **Frontend:**
  - `app/middleware/auth.global.ts`
  - `app/composables/useAuth.ts`
  - `app/pages/login.vue`, `app/pages/register.vue`, `app/pages/logout.vue`

---

[← Volver al índice](../USER_STORIES.md) | [Siguiente: HU-02 →](HU-02-vinculacion-correos-secundarios.md)
