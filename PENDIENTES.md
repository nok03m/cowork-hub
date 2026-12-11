# CoWorkHub — Estado del proyecto: hecho y pendiente

Documento de seguimiento. El manual de uso/instalación está en [`README.md`](README.md).

## Hecho ✅

### Backend completo (módulos 01–08)

| Módulo | Estado |
| :--- | :--- |
| 01 Spring Boot | Proyecto Initializr, starters, DTO `record`, `Optional`/streams, inyección por constructor, Actuator (`/actuator/health`) |
| 02 Dependencias y beans | Servicios interfaz + implementación · `@Configuration` con `@Bean` (`Clock` `@Primary`, `PasswordEncoder` BCrypt) · `@Value` · `@PostConstruct` que valida el secreto JWT |
| 03 JPA | 9 entidades + enums, repositorios con consultas derivadas (incl. solape RN-01 y conteo RN-06) |
| 04 BD y relaciones | MySQL 8; `import.sql` seed (2 sedes, 6 salas/1 inactiva, 4 equipos, 3 servicios, 3 planes, 5 miembros/1 suspendido, 4 usuarios BCrypt, 15 reservas); `LAZY` en colecciones; `cascade`+`orphanRemoval` en `Booking→BookingItem`; `room_equipment` como entidad explícita con PK (Aiven exige PK) |
| 05 API REST | Capas `presentation`/`business`/`persistence`; DTOs de entrada con `@Valid`, DTOs de salida (nunca entidades); `@Transactional` en escrituras |
| 06 Swagger | Grupos por módulo, esquema Bearer/Authorize, respuestas de error globales 400/401/403/404/409, ejemplos en login, UI en `/doc/swagger-ui.html`, `docs/openapi.json` exportado |
| 07 Excepciones | Excepciones propias de negocio, `@RestControllerAdvice` con cuerpo único `{error, codigo, timestamp}`, ninguna regla responde 500 |
| 08 Seguridad | JWT stateless HS256 de 60 min, BCrypt, `@PreAuthorize` por rol + dueño del recurso, 401/403 con el cuerpo único |

### Reglas de negocio (RN-01 → RN-13)

- **RN-01** solape (incl. concurrencia con bloqueo pesimista de la sala) · **RN-02** duración 30 min–8 h múltiplos de 30, mismo día · **RN-03** horario de sede, futura, ≥1 h · **RN-04** sala activa/capacidad · **RN-05** miembro `ACTIVE` · **RN-06** máximo de reservas activas del plan · **RN-07** costo con horas incluidas y descuento de excedente, `appliedUnitPrice` snapshot · **RN-08** cancelación 24 h gratis / 50 % / <2 h no cancelable · **RN-09** transiciones de estado · **RN-10** ítems solo en `PENDING` · **RN-11** unicidades · **RN-12** no borrar lo que está en uso · **RN-13** permisos por rol y dueño.

### Requisitos funcionales (RF-01 → RF-15)

RF-01 catálogos ✅ · RF-02 miembros ✅ · RF-03 disponibilidad ✅ · RF-04/05/06/07/08/09 reservas ✅ · RF-10 consumo ✅ · RF-11 login JWT ✅ · RF-12 JWT y permisos ✅ · RF-13 Swagger ✅ · RF-14 perfil ✅ · RF-15 health ✅

### Entregables del MD (§8)

| Entregable | Estado |
| :--- | :--- |
| Repositorio con commits por fase + `import.sql` | ✅ (GitHub, GitFlow) |
| `docs/openapi.json` | ✅ |
| `README.md` | ✅ (esta fase) |
| Infra Docker (`Dockerfile`, compose local, `render.yaml`) | ✅ preparado (sin desplegar aún) |
| Colección Postman/Insomnia (14 escenarios) | ⏳ pendiente |
| Frontend HTML/JS + evidencias de uso | ⏳ pendiente |

### Verificación acumulada

- `./mvnw test` → **23/23 en verde** (ver tabla de escenarios).
- Arranques reales contra **Aiven MySQL** (`defaultdb`, SSL REQUIRED): conteos seed exactos, login admin, 401 sin token, 403 MEMBER en catálogos, Swagger UI 302→200.

## Escenarios de aceptación (MD §7)

| # | Escenario | Estado |
| :--- | :--- | :--- |
| 1 | Reservar sala libre con 2 servicios → `201` con costo | ✅ automático (`BookingApiTest`, costo e ítems) — la colección lo repetirá con 2 ítems distintos |
| 2 | Horario cruzado → `409 RN-01` | ✅ automático |
| 3 | Pegada 10:00/09:00–10:00 → `201` | ✅ automático |
| 4 | 45 min o fuera de horario → `409` | ✅ automático (RN-02 / RN-03) |
| 5 | Cancelar con 30 h → cargo 0 | ✅ automático con reloj fijo (26 h, `BookingCancelTest`) |
| 6 | Cancelar con 5 h → 50 % | ✅ automático (reloj fijo) |
| 7 | Cancelar con 1 h → `409` | ✅ automático (reloj fijo) |
| 8 | Confirmar una cancelada → `409` | ✅ automático (RN-09) |
| 9 | Miembro consulta reserva ajena → `403` | ✅ automático (`SecurityApiTest`: miembro ajeno y reserva a nombre de otro) |
| 10 | Sin token / token alterado → `401` | ✅ automático |
| 11 | Eliminar sala con reservas → `409` | ✅ implementado (RN-12); automático cubre la sede — falta el caso exacto de sala en la colección |
| 12 | Sede sin nombre → `400` | ✅ automático |
| 13 | Dos solicitudes simultáneas → una `201`, otra `409` | ✅ automático (servicio, bloqueo pesimista) |
| 14 | `?estado=SUSPENDED` solo suspendidos | ✅ automático |

## Pendiente ⏳

### 1. Frontend (HTML/CSS/JavaScript)

- [ ] Pantallas: login, catálogos (solo lectura para MEMBER), miembros, disponibilidad, reservas (crear con servicios, confirmar/cancelar/completar según rol), consumo.
- [ ] Guardar el JWT tras login, enviar `Authorization: Bearer`, manejar 401/403 con el cuerpo de error.
- [ ] Decidir publicación (estáticos junto al backend o servicio separado) y documentar en `README.md` (§Frontend) + evidencias (capturas).

### 2. Colección Postman o Insomnia

- [ ] Carpeta `Auth` (login admin/recepcion/ana, perfil, casos 401) y una por recurso.
- [ ] Los **14 escenarios** de aceptación como requests guardados (incl. escenario 1 con 2 ítems distintos y el 11 exacto de sala).
- [ ] Variables de entorno sin secretos reales (tokens vía automatización `{{token}}`); importar/exportar el archivo al repo.

### 3. Despliegue

- [ ] Probar el primer `docker build -t coworkhub-api .` (en esta máquina aún no hay Docker instalado: el `Dockerfile` multietapa está validado estáticamente y el jar funciona).
- [ ] Crear el servicio en Render desde `render.yaml`, cargar `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` de Aiven **solo en el dashboard**, verificar `/actuator/health`, Swagger y login en la URL pública.
- [ ] Anotar la URL pública en `README.md` y rota si cambia algún secreto.
- [ ] Antes de un uso "productivo": revisar `DB_DDL_AUTO=create` (recrea la BD en cada arranque por diseño del proyecto/entrega) y rotar la contraseña de Aiven si alguna vez se compartió fuera del `.env` local.

### 4. Cierre

- [ ] Regenerar `docs/openapi.json` si cambia la API: `curl http://localhost:8080/v3/api-docs -o docs/openapi.json`.
- [ ] Pasar `./mvnw test` en verde y fusionar la rama a `develop` (y PR a `main` en GitHub según el flujo que se viene usando).
