# Historias de Usuario y Roadmap — Open Badges Platform

Índice maestro de las historias de usuario de **Open Badges Platform**. Cada historia vive en su propio archivo bajo [`docs/user-stories/`](user-stories/) para poder priorizarlas, discutirlas e implementarlas una por una de manera ordenada.

---

## Actores del Sistema

| Actor | Rol en el sistema | Descripción |
| --- | --- | --- |
| **SuperAdmin** | `Account.isSuperAdmin = true` | Administrador de la plataforma. Da de alta organizaciones y supervisa el ecosistema. |
| **Org Owner** | `IssuerMember.role = OWNER` | Dueño/líder principal de una organización emisora. Gestiona miembros, insignias, emisiones y configuración de su organización. |
| **Org Admin** | `IssuerMember.role = ADMIN` | Colaborador autorizado de una organización. Crea insignias, consulta analíticas y revoca acreditaciones. |
| **Destinatario** | `Account` (usuario autenticado) | Persona que recibe, reclama, gestiona visibilidad, descarga y comparte sus insignias. |
| **Verificador** | Visitante anónimo / sistema externo | Reclutador, plataforma o validador Open Badges 2.0 que comprueba la autenticidad de una insignia. |

---

## Parte I — Flujos Actuales (Implementados)

| ID | Historia de Usuario | Épica | Actor | Estado |
| --- | --- | --- | --- | --- |
| `HU-01` | [Inicio de sesión con Google y registro de cuenta](user-stories/HU-01-inicio-sesion-y-registro.md) | 1. Autenticación y Cuentas | Usuario / Destinatario | ✅ Implementado |
| `HU-02` | [Vinculación de correos electrónicos secundarios](user-stories/HU-02-vinculacion-correos-secundarios.md) | 1. Autenticación y Cuentas | Destinatario | ✅ Implementado |
| `HU-03` | [Alta de organización emisora](user-stories/HU-03-alta-organizacion-emisora.md) | 2. Plataforma y Organizaciones | SuperAdmin | ✅ Implementado |
| `HU-04` | [Asignación y gestión de líderes y administradores](user-stories/HU-04-gestion-miembros-organizacion.md) | 2. Plataforma y Organizaciones | SuperAdmin / Org Owner | ✅ Implementado |
| `HU-05` | [Creación de clases de insignia (`BadgeClass`)](user-stories/HU-05-creacion-clases-insignia.md) | 3. Creación y Emisión | Org Owner / Org Admin | ✅ Implementado |
| `HU-06` | [Emisión de insignias por correo electrónico y CSV](user-stories/HU-06-emision-insignias-correo.md) | 3. Creación y Emisión | Org Owner / Org Admin | ✅ Implementado |
| `HU-07` | [Gestión de mis insignias y perfil público](user-stories/HU-07-gestion-insignias-y-perfil-publico.md) | 4. Billetera y Verificación | Destinatario / Verificador | ✅ Implementado |
| `HU-08` | [Descarga de imagen horneada y verificación Open Badges 2.0](user-stories/HU-08-imagen-horneada-y-verificacion-ob2.md) | 4. Billetera y Verificación | Destinatario / Verificador | ✅ Implementado |

---

## Parte II — Flujos Solicitados (Próximas Épicas)

| ID | Historia de Usuario | Épica | Prioridad | Estado |
| --- | --- | --- | --- | --- |
| `HU-09` | [Revocar una credencial individual con motivo y trazabilidad](user-stories/HU-09-revocar-credencial-individual.md) | 6. Revocación y Auditoría | Alta | ✅ Implementado (rama `modernization`) |
| `HU-10` | [Revocación masiva y rehabilitación controlada (`Unrevoke`)](user-stories/HU-10-revocacion-masiva-y-rehabilitacion.md) | 6. Revocación y Auditoría | Media | ✅ Implementado (rama `modernization`) |
| `HU-11` | [Registro y seguimiento del estado de envío de correos](user-stories/HU-11-seguimiento-estado-correos.md) | 7. Estado y Reenvío de Correos | Alta | ✅ Implementado (rama `modernization`) |
| `HU-12` | [Reenvío individual y masivo de correos](user-stories/HU-12-reenvio-correos.md) | 7. Estado y Reenvío de Correos | Alta | ✅ Implementado (rama `modernization`) |
| `HU-13` | [Crear y configurar una campaña de reclamo por Código QR](user-stories/HU-13-crear-campana-qr.md) | 8. Reclamo QR (Eventos Masivos) | Alta | ✅ Implementado (rama `modernization`) |
| `HU-14` | [Modo proyección en pantalla completa ("Modo Evento")](user-stories/HU-14-modo-evento-proyeccion-qr.md) | 8. Reclamo QR (Eventos Masivos) | Media | ✅ Implementado (rama `modernization`) |
| `HU-15` | [Escanear Código QR y reclamar insignia en 1 clic](user-stories/HU-15-escanear-qr-y-reclamar-insignia.md) | 8. Reclamo QR (Eventos Masivos) | Alta | ✅ Implementado (rama `modernization`) |
| `HU-16` | [Actualizar información y logotipo de la organización](user-stories/HU-16-actualizar-organizacion.md) | 9. Autogestión de Organizaciones | Alta | ✅ Implementado (rama `modernization`) |
| `HU-17` | [Invitaciones pendientes a miembros de organización](user-stories/HU-17-invitaciones-pendientes-miembros.md) | 2. Plataforma y Organizaciones | Media | ✅ Implementado (rama `modernization`) |
| `HU-18` | [Validación oficial externa en 1EdTech (IMS Global)](user-stories/HU-18-portal-verificacion-publica.md) | 4. Billetera y Verificación | Media | ✅ Implementado (rama `modernization`) |
| `HU-19` | [Búsqueda real de destinatarios y optimización con `pg_trgm`](user-stories/HU-19-busqueda-destinatarios-y-analiticas.md) | 3. Creación y Emisión | Alta | ✅ Implementado (rama `modernization`) |

---

## Parte III — Propuestas de Valor e Ideas para el Roadmap

Ideas adicionales detectadas a partir de la arquitectura actual para convertir en futuras historias (`HU-17+`):

### Quick Wins (Bajo esfuerzo, alto impacto)
1. **Políticas de autorización unificadas (`@OrgRole`):** *(Completado)* Todas las rutas de organización usan `@OrgRole` (con bypass automático para `SuperAdmin`), permitiendo a `ADMIN` crear/emitir insignias y campañas QR mientras `OWNER` gestiona miembros y configuración de la organización.
2. **Invitaciones pendientes para miembros de organización:** Permitir invitar a un futuro líder por correo antes de que haya iniciado sesión con Google; al autenticarse por primera vez, `AccountAugmentor` convierte la invitación en `IssuerMember`.
3. **Importación masiva por CSV / pegado desde hojas de cálculo:** Subir `.csv` (`email, evidence_url`) con previsualización de válidos, duplicados e inválidos antes de emitir.

### Mediano Plazo
4. **Ciclo de vida de `BadgeClass` (`DRAFT` → `PUBLISHED` → `ARCHIVED`):** Editar borradores libremente y proteger insignias ya emitidas contra cambios destructivos.
5. **Fecha de expiración de credenciales (`expires`):** Soporte nativo del campo `expires` de Open Badges 2.0 para membresías o certificaciones temporales.
6. **Botón "Agregar a LinkedIn" y Open Graph dinámico:** Compartir insignias con previsualización rica en redes sociales y exportación directa a *Licencias y certificaciones* de LinkedIn.
7. **Portal público de verificación (`/verify` Drag & Drop):** Subir un PNG/SVG horneado o pegar una URL para comprobar autenticidad y estado en la lista de revocación.

### Visión a Futuro
8. **Soporte para Open Badges 3.0 (W3C Verifiable Credentials / Ed25519)** manteniendo retrocompatibilidad con 2.0.
9. **API Keys / Webhooks para organizaciones** (integración directa con Bevy, Eventbrite, Luma o plataformas LMS).

---

## Roadmap Sugerido por Fases

```mermaid
flowchart LR
    subgraph F1["Fase 1: Operación y Confianza"]
        F1A["HU-16: Editar Organización"]
        F1B["HU-09 / HU-10: Revocación + AuditLog"]
        F1C["Unificar permisos OWNER/ADMIN"]
    end

    subgraph F2["Fase 2: Confiabilidad de Correos"]
        F2A["HU-11: EmailDelivery + Webhooks Resend"]
        F2B["HU-12: Reenvío individual y masivo"]
        F2C["CSV + Invitaciones pendientes"]
    end

    subgraph F3["Fase 3: Eventos Masivos"]
        F3A["HU-13: Campañas QR"]
        F3B["HU-14: Modo Evento + QR Rotativo"]
        F3C["HU-15: Reclamo 1-clic post-login"]
    end

    subgraph F4["Fase 4: Ecosistema y Estándar"]
        F4A["Portal /verify (Drag & Drop)"]
        F4B["Export a LinkedIn + Open Graph"]
        F4C["Expiración + Open Badges 3.0"]
    end

    F1 --> F2 --> F3 --> F4
```
