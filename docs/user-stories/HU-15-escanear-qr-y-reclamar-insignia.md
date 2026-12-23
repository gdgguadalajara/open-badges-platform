# HU-15: Escanear Código QR y reclamar insignia en 1 clic

| Campo | Valor |
| --- | --- |
| **ID** | `HU-15` |
| **Épica** | Épica 8 — Reclamo de Insignias con Código QR (Eventos Masivos) |
| **Estado** | ⬜ Por hacer |
| **Prioridad** | Alta |
| **Actor** | Destinatario / Asistente de Evento |
| **Dependencias** | `HU-01`, `HU-13` |

---

## Historia de Usuario

> **Como** asistente de un evento,
> **quiero** escanear el código QR con mi teléfono, iniciar sesión con Google (si aún no lo hago) y recibir mi insignia inmediatamente en mi cuenta,
> **para** obtener mi reconocimiento al instante sin esperar un correo manual.

---

## Contexto

La ruta `/claim/{code}` debe ser pública en el middleware del frontend para mostrar la insignia al instante al escanear el QR, y guiar suavemente al asistente por Google OIDC (y `/register` si es usuario nuevo) preservando la URL de retorno para completar el canje en un solo clic.

---

## Criterios de Aceptación

- [ ] Al abrir `/claim/{code}` (o `/claim/{code}?t={rotatingToken}`), se consulta `GET /api/v2/claims/{code}` sin requerir login y se muestra: imagen de la insignia, nombre, organización, criterios y estado de la campaña.
- [ ] Si la campaña está pausada, aún no inicia, expiró o alcanzó `maxClaims`, se muestra un estado informativo claro en español y se deshabilita el botón de reclamo.
- [ ] Si el usuario **no tiene sesión**, el botón **"Iniciar sesión con Google y reclamar"** guarda el destino actual (`/claim/{code}?t=...`) y, tras completar login (y `/register` si es la primera vez), redirige automáticamente de vuelta a `/claim/{code}`.
- [ ] Al ejecutar el canje (`POST /api/me/claims/{code}/redeem`), el backend valida en una transacción atómica (controlando concurrencia de cupo):
  1. Campaña activa y dentro de `startsAt` – `expiresAt`.
  2. Token rotativo válido (si `rotatingTokenEnabled = true`, aceptando ventana actual y anterior).
  3. Cupo disponible (`maxClaims == null || currentClaims < maxClaims`).
  4. Idempotencia: si el usuario ya posee una `Assertion` para esa `BadgeClass`, no crea duplicados y devuelve respuesta amigable *"Ya tienes esta insignia"* con enlace a verla.
- [ ] Si es válido, crea la `Assertion` vinculada al `Account` (con `jsonPayload` y `htmlPayload` generados), registra `ClaimRedemption` e incrementa `currentClaims`.
- [ ] Muestra pantalla de éxito con accesos directos a **Ver mi insignia**, **Hacer pública en mi perfil** y **Descargar imagen horneada**.

---

## Flujo

```mermaid
sequenceDiagram
    actor Att as Asistente (Teléfono)
    participant UI as Nuxt 4 SPA (/claim/:code)
    participant OIDC as Google OIDC
    participant API as Backend Quarkus
    participant DB as PostgreSQL

    Att->>UI: Escanea QR y abre /claim/{code}[?t=token]
    UI->>API: GET /api/v2/claims/{code} (público)
    API-->>UI: Vista previa de BadgeClass + estado de campaña

    alt Usuario no autenticado
        Att->>OIDC: Clic en "Iniciar sesión con Google y reclamar"
        OIDC-->>UI: Sesión activa -> regresa a /claim/{code}[?t=token]
        opt Primera vez sin Account
            Att->>API: Completa /register -> regresa a /claim/{code}[?t=token]
        end
    end

    Att->>API: POST /api/me/claims/{code}/redeem
    API->>DB: Transacción atómica (vigencia, cupo, token, deduplicación)
    alt Canje exitoso
        API->>DB: Crea Assertion + ClaimRedemption + currentClaims++
        API-->>UI: 201 Created (Assertion)
        UI-->>Att: "¡Insignia reclamada!" (Ver / Hacer pública / Descargar)
    else Expirado / Agotado / Token inválido / Ya la posee
        API-->>UI: 400 / 409 DomainException con mensaje claro en español
    end
```

---

## Alcance Técnico Sugerido

- **Backend (módulo `claim`):**
  - `PublicClaimResource.java` (`GET /api/v2/claims/{code}`)
  - `MyClaimResource.java` (`POST /api/me/claims/{code}/redeem`, `@Authenticated`)
  - Caso de uso `RedeemClaimCampaign` usando bloqueo optimista/pesimista o `UPDATE ClaimCampaign SET currentClaims = currentClaims + 1 WHERE id = ? AND (maxClaims IS NULL OR currentClaims < maxClaims)` para evitar condiciones de carrera en eventos masivos.
- **Frontend:**
  - Agregar `'claim-code'` a `publicRouteNames` en `app/middleware/auth.global.ts`.
  - Crear página `app/pages/claim/[code].vue` y soporte de `returnUrl` (en `sessionStorage` o query param) en el flujo de login/register.

---

[← Anterior: HU-14](HU-14-modo-evento-proyeccion-qr.md) | [Volver al índice](../USER_STORIES.md) | [Siguiente: HU-16 →](HU-16-actualizar-organizacion.md)
