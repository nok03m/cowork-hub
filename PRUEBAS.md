# CoWorkHub — Documentación de pruebas

Trazabilidad de las pruebas realizadas, las recomendadas y las que aún no se han hecho, contra la especificación inicial (`proyecto_final_spring_boot_r2_coworkhub.md`).

**Resumen:** 23 pruebas automatizadas en verde + verificaciones manuales contra Aiven MySQL. Los 14 escenarios de aceptación del MD §7 están cubiertos por los tests automáticos y por la colección Postman ejecutada con Newman (M8). Pendientes principales: bordes sin test (§5, prioridad media/baja), frontend, build Docker y smoke test en Render.

## 1. Cómo ejecutar las pruebas automatizadas

```powershell
# Windows (PowerShell)
.\mvnw.cmd test

# Linux / macOS
./mvnw test
```

- **Perfil `test`** (por defecto en `src/test/resources/application.properties`): H2 en memoria (`ddl-auto=update`, para que Hibernate no ejecute el `import.sql` con sintaxis MySQL) y cadena de seguridad permisiva de tests (`TestSecurityConfig`). Nunca tocan Aiven.
- **`SecurityApiTest`** fuerza otro perfil (`spring.profiles.active=securitytest`) para probar la cadena JWT real.
- No hay tests deshabilitados (`@Disabled`): el resultado esperado es `BUILD SUCCESS` con 23 tests.

## 2. Inventario de pruebas automatizadas (23)

| Clase | Tests | Tipo | Qué prueba |
| :--- | ---: | :--- | :--- |
| `CoworkhubApplicationTests` | 1 | Contexto Spring | El contexto carga (beans, JPA, seguridad, Swagger) |
| `CatalogMembersApiTest` | 5 | HTTP MockMvc (perfil test) | Catálogos y miembros |
| `BookingApiTest` | 7 | HTTP MockMvc + concurrencia a nivel servicio | Reservas, disponibilidad |
| `BookingCancelTest` | 5 | Servicio con `Clock` fijo `2030-06-03T08:00` | Cancelación y transiciones |
| `SecurityApiTest` | 5 | HTTP MockMvc con JWT real | Login, roles, dueño, Swagger |

### Detalle por método

**`CatalogMembersApiTest`**
- `createLocationReturns201AndBlankNameReturns400` — `201` al crear sede; sin nombre → `400 VALIDATION_ERROR` (escenario 12).
- `duplicateEquipmentNameReturns409Rn11` — nombre repetido (sin importar mayúsculas) → `409 RN-11`.
- `deleteLocationWithRoomsReturns409Rn12` — borrar sede con salas → `409 RN-12`.
- `createMemberAlsoCreatesBcryptedUserAccount` — al registrar un miembro se crea su `UserAccount` (`MEMBER`, contraseña BCrypt ≠ texto plano, vinculado 1-1).
- `suspendedFilterAndMonthlyConsumption` — `PATCH /suspender`, `GET ?estado=SUSPENDED` devuelve solo suspendidos (escenario 14), consumo: 10 h incluidas − 2 h usadas = 8 h restantes, 0 excedentes (RF-02/RF-10).

**`BookingApiTest`**
- `createBookingCalculatesCostWithIncludedHoursAndDiscount` — plan 2 h incluidas, descuento 50 %: reserva de 3 h → sala $10 (1 h excedente) + servicios $10 = $20, `PENDING` (escenario 1, RF-04/RN-07).
- `overlapReturns409Rn01ButTouchingBookingsAreAllowed` — cruce → `409 RN-01`; reserva pegada (12:00 cuando otra termina 12:00) → `201` (escenarios 2 y 3).
- `invalidDurationAndOutsideOpeningHoursReturn409` — 45 min → `409 RN-02`; 06:00–07:00 con apertura 07:00 → `409 RN-03` (escenario 4).
- `suspendedMemberAndPlanLimitReturn409` — supera `maxActiveBookings` (1) → `409 RN-06`; miembro suspendido → `409 RN-05`.
- `itemsCanOnlyChangeWhilePending` — agregar servicio recalcula (`servicesCost`), confirmar, y agregar ya `CONFIRMED` → `409 RN-10`.
- `availabilityExcludesBookedRooms` — `/api/disponibilidad` excluye la sala ocupada y devuelve la libre (RF-03).
- `concurrentRequestsForSameScheduleProduceOneSuccessAndOneConflict` — dos hilos crean la misma reserva a la vez (bloqueo pesimista de la sala): exactamente una `201` y una `409 RN-01` (escenario 13).

**`BookingCancelTest`** (servicio real con reloj fijo)
- `cancelWithMoreThan24HoursNoticeIsFree` — a 26 h → `CANCELLED`, cargo `0.00` (escenario 5; el MD pide 30 h, se prueba el mismo tramo ≥24 h).
- `cancelBetween2And24HoursChargesHalfRoomCost` — a 5 h → cargo 50 % del costo de sala (escenario 6).
- `cancelWithLessThan2HoursNoticeReturns409` — a 1 h → `409 RN-08` (escenario 7).
- `cancelAfterStartReturns409` — reserva ya iniciada → `409 RN-08` (RN-08).
- `invalidTransitionsReturn409Rn09` — confirmar/completar una cancelada → `409 RN-09` (escenario 8).

**`SecurityApiTest`** (cadena real)
- `loginReturnsJwtAndPerfilShowsUserData` — login `ana` → token Bearer; `/auth/perfil` devuelve usuario, rol `MEMBER` y su `memberId` (RF-11/RF-14).
- `invalidCredentialsAndMissingOrTamperedTokenReturn401` — contraseña mala, sin token y token alterado → `401 UNAUTHORIZED` (escenario 10).
- `onlyAdminCanManageCatalogs` — MEMBER creando sede → `403 FORBIDDEN`; ADMIN → `201` (RN-13/RF-12).
- `memberCanOnlyAccessOwnData` — MEMBER ve su miembro (`200`), pide el de otro → `403`; reserva a nombre de otro → `403` (escenario 9).
- `swaggerDocsArePublicAndGrouped` — `/v3/api-docs` público con título, grupo `bookings` con paths, UI `/doc/swagger-ui.html` responde (RF-13).

## 3. Matriz de trazabilidad (especificación → prueba)

| Spec | Prueba automatizada | Estado |
| :--- | :--- | :--- |
| RN-01 solape y concurrencia | `overlapReturns409…`, `concurrentRequests…` | ✅ |
| RN-02 duración | `invalidDuration…` (45 min) | ✅ (bordes exactos: ver §5) |
| RN-03 horario/anticipación | `invalidDuration…` (06:00) | ✅ |
| RN-04 sala activa / capacidad | — | ⚠️ implementado, sin test directo |
| RN-05 miembro ACTIVE | `suspendedMember…` | ✅ |
| RN-06 máx. reservas activas | `suspendedMember…` | ✅ |
| RN-07 costo / horas incluidas | `createBookingCalculatesCost…`, consumo en `CatalogMembersApiTest` | ✅ |
| RN-08 cancelación | `BookingCancelTest` (4 casos) | ✅ |
| RN-09 estados | `invalidTransitions…`, confirmar en `itemsCanOnlyChange…` | ✅ (completar feliz: ver §5) |
| RN-10 ítems solo PENDING | `itemsCanOnlyChange…` | ✅ (quitar ítem feliz: ver §5) |
| RN-11 unicidades | `duplicateEquipment…` (equipamiento) | ✅ parcial (ver §5) |
| RN-12 no borrar en uso | `deleteLocationWithRooms…` | ✅ parcial (ver §5) |
| RN-13 roles / dueño | `SecurityApiTest` (4 casos) | ✅ |
| RF-01 catálogos | `CatalogMembersApiTest` + `BookingApiTest` (fixtures vía API) | ✅ |
| RF-02 miembros | `createMember…`, `suspendedFilter…` | ✅ |
| RF-03 disponibilidad | `availabilityExcludesBookedRooms` | ✅ (filtros: ver §5) |
| RF-04/05/06 reservas e ítems | `BookingApiTest` | ✅ |
| RF-07/08/09 confirmar/cancelar/completar | `BookingApiTest` + `BookingCancelTest` | ✅ confirmar/cancelar; completar feliz ⚠️ |
| RF-10 consumo | `suspendedFilterAndMonthlyConsumption` | ✅ (excedente: ver §5) |
| RF-11/12/14 auth JWT | `SecurityApiTest` | ✅ |
| RF-13 Swagger | `swaggerDocsArePublicAndGrouped` + export real | ✅ |
| RF-15 health | Verificación manual en Aiven (§4) | ✅ manual |

## 4. Pruebas manuales realizadas (fuera de la suite)

| # | Prueba | Resultado |
| :--- | :--- | :--- |
| M1 | Conexión a **Aiven MySQL** desde la app (`sslMode=REQUIRED`): pool Hikari, `Started`, `/actuator/health` 200 | ✅ Tras resolver DNS inicial (lag de propagación del servicio) |
| M2 | Conteo de datos seed en `defaultdb` vía JDBC tras ejecutar `import.sql` | ✅ 2 sedes, 6 salas (1 inactiva), 9 vínculos, 4 equipos, 3 servicios, 3 planes, 5 miembros, 4 usuarios, 15 reservas (5/4/3/3), 7 ítems; 0 errores de INSERT |
| M3 | Login E2E contra Aiven: `admin/admin123` → token (3600 s) → `GET /api/sedes` = 2 | ✅ |
| M4 | Sin token → `401`; `ana` (MEMBER) crea sede → `403`; Swagger UI `/doc/swagger-ui.html` → 302 | ✅ |
| M5 | Export de `docs/openapi.json` desde la app corriendo (33 KB) | ✅ |
| M6 | Validación sintáctica YAML de `docker-compose.yml` y `render.yaml` (SnakeYAML) | ✅ (sin Docker en la máquina) |
| M7 | Escaneo de secretos en archivos versionados (patrones de credenciales Aiven) | ✅ 0 coincidencias |
| M8 | Colección Postman (`postman/coworkhub.postman_collection.json`, 39 requests: Auth, catálogos, miembros, disponibilidad y escenarios E01–E14) ejecutada con **Newman** (`npx -y newman run … --bail`) contra la app real en **Aiven MySQL** recién sembrada | ✅ **78/78 assertions en verde**, 0 fallos (35 s). Cierra lo parcial: E01 con 2 ítems distintos (`servicesCost=13.00`), E05 con inicio ≥30 h y cargo 0, E06 con cargo 25.00 sobre `roomCost` 50.00 (plan de setup con 0 h incluidas, creado por la propia colección), E07 a +90 min → `409 RN-08`, E11 exacto de sala. Salvedades: E07 exige `now+90 min` dentro del horario de la sede (se corrió ~18:45); E13 prueba el efecto HTTP secuencial (`201`+`409`), no simultaneidad — esa cobertura sigue en `BookingApiTest` |

## 5. Pruebas recomendadas y NO realizadas todavía

### Prioridad alta (entregable / aceptación)

1. ~~**Colección Postman/Insomnia con los 14 escenarios**~~ ✅ **Realizada** (M8): E01 con 2 servicios distintos, E05 con ≥30 h, E11 exacto de sala y E13 a nivel HTTP contra MySQL/Aiven (secuencial; la simultaneidad real sigue cubierta en `BookingApiTest`).
2. **Build Docker real** (`docker build`, `docker compose up`) y *smoke test* del contenedor — en esta máquina no hay Docker; el `Dockerfile` solo está validado estáticamente.
3. **Despliegue en Render** + smoke test público (health, Swagger, login) — `render.yaml` está listo, falta ejecutarlo.
4. **Frontend**: pruebas de humo/E2E de las pantallas y del flujo login → reservar (cuando exista UI).

### Prioridad media (bordes y casos negativos sin test hoy)

- RN-02 exactos: 30 min y 8 h válidos; 8 h 30 min y cambio de día → `409`; fin exactamente al cierre.
- RN-03: reserva a menos de 1 h → `409`; inicio antes de `openingTime` ya probado, fin después de `closingTime` no.
- RN-04: sala **inactiva** → `409`; asistentes > capacidad → `409`.
- RN-08 exactos: a 24 h exactas (gratis), a 2 h exactas (50 %), a 1 h 59 min (`409`).
- RN-09: `completar` feliz (`CONFIRMED → COMPLETED` → `200`) y quitar un ítem feliz en `PENDING` (`DELETE …/servicios/{id}` recalcula).
- RN-11 resto de unicidades: sala repetida en la misma sede, documento/email/usuario de miembro duplicados, actualizar un catálogo a un nombre ocupado (y permitirse el mismo nombre al propio registro).
- RN-12 resto: borrar sala/plan/miembro/servicio/equipamiento en uso (hoy solo sede con salas probado).
- RF-03 filtros: `capacidadMinima` y `equipamientoIds` (hoy solo exclusión por ocupación).
- RF-05 filtros de listado: por `miembroId`, por `salaId+fecha`, por `estado` (la lógica existe, falta el test).
- RF-10 con excedente: consumidas > incluidas (hoy solo restantes ≥ 0).
- Token JWT **expirado** (generar uno vencido y esperar `401`) y token con firma válida pero rol alterado.

### Prioridad baja (robustez)

- Tests unitarios de `JwtService` (expiración, firma, payload) y de repositorios (consultas derivadas) aislados.
- Concurrencia repetida (N iteraciones) para detectar flakiness del escenario 13 en H2 y en MySQL.
- Verificación *N+1* con `show-sql` en listados (RF/diseño: listados sin N+1).
- Zona horaria del `Clock` de producción y del servidor de Render (`TZ`).

## 6. Resultado actual

- `./mvnw test` → **23/23 en verde** (`BUILD SUCCESS`).
- Los 14 escenarios de aceptación tienen cobertura automática y de colección Postman (Newman contra Aiven: 39 requests, 78/78 assertions).
- Lo manual pendiente no bloquea el backend, pero sí el entregable completo: frontend, build Docker y despliegue (además de los bordes de §5).
