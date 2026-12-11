# CoWorkHub

Aplicación web para la gestión de una red de coworking: sedes, salas, equipamiento, planes de membresía, miembros, disponibilidad y reservas con control de horas, costo, cancelación y roles.

**Trabajo:** individual — Lopez Andres
**Estado:** backend completo (módulos 01–08 del curso) y colección Postman verificada. Frontend pendiente — ver [`PENDIENTES.md`](PENDIENTES.md).

## Tecnologías

| Capa | Tecnología |
| :--- | :--- |
| Lenguaje / runtime | Java 21 (Eclipse Temurin) |
| Backend | Spring Boot 4.1.3, Spring MVC, Spring Data JPA (Hibernate), Spring Security, Bean Validation, Actuator |
| Base de datos | MySQL 8 (principal: **Aiven MySQL**; alternativas locales con MySQL instalado o Docker) |
| API docs | Springdoc OpenAPI / Swagger UI (`docs/openapi.json` exportado) |
| Build | Maven (wrapper incluido: no hace falta Maven instalado) |
| Contenedores | Dockerfile multietapa (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`), `docker-compose.yml` local |
| Despliegue previsto | Render (servicio web desde Docker, ver `render.yaml`) |

## Requisitos previos

- **JDK 21** (`JAVA_HOME` configurado).
- Opcional: Git. Maven no es necesario: se usa el wrapper (`mvnw.cmd` en Windows, `./mvnw` en Linux/macOS).
- Para trabajar sin Aiven: MySQL 8 instalado **o** Docker/Compose.

## Configuración por variables de entorno

Ninguna credencial vive en el repo. La conexión se configura solo por entorno (`.env` local gitignoreado o variables del hosting):

| Variable | Descripción | Default en código |
| :--- | :--- | :--- |
| `DB_URL` | JDBC URL de MySQL | `jdbc:mysql://localhost:3306/coworkhub` |
| `DB_USERNAME` | Usuario de BD | `coworkhub` |
| `DB_PASSWORD` | Contraseña de BD | `coworkhub` |
| `DB_DDL_AUTO` | `create` ejecuta `import.sql` (y recrea tablas) en cada arranque | `create` |
| `PORT` | Puerto del servidor (Render lo inyecta) | `8080` |
| `JWT_SECRET` | Secreto HS256, mínimo 32 caracteres (validado al arrancar) | solo desarrollo |
| `JWT_EXPIRATION_MINUTES` | Vida del token | `60` |

Copia `.env.example` a `.env` y completa los valores reales. `.env` está en `.gitignore`: **nunca lo subas a git**.

## Preparar MySQL

### Opción A (principal del proyecto): Aiven MySQL

1. Crea un servicio MySQL en [Aiven](https://aiven.io) y copia el *Service URI*:
   `mysql://USUARIO:PASSWORD@HOST:PUERTO/defaultdb?ssl-mode=REQUIRED`
2. Conviértelo a JDBC (sin usuario ni contraseña en la URL):
   `jdbc:mysql://HOST:PUERTO/defaultdb?sslMode=REQUIRED`
3. En tu `.env` local:

   ```properties
   DB_URL=jdbc:mysql://HOST:PUERTO/defaultdb?sslMode=REQUIRED
   DB_USERNAME=avnadmin
   DB_PASSWORD=<password del servicio>
   DB_DDL_AUTO=create
   ```

> Aiven exige SSL y clave primaria en toda tabla (`sql_require_primary_key`); por eso `room_equipment` es una entidad explícita con PK.
> Con `ddl-auto=create`, cada arranque recrea las tablas y ejecuta `import.sql`: siempre se empieza con los datos seed, sin duplicados.

### Opción B: Docker (local)

```bash
docker run -d --name coworkhub-mysql -e MYSQL_DATABASE=coworkhub -e MYSQL_USER=coworkhub -e MYSQL_PASSWORD=coworkhub -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -v coworkhub-datos:/var/lib/mysql mysql:8.4
```

En Windows (PowerShell/CMD) escríbelo en una sola línea. Espera a que `docker logs coworkhub-mysql` muestre `ready for connections`. Si el 3306 está ocupado, usa `-p 3307:3306` y cambia el puerto en `DB_URL`.

### Opción C: MySQL instalado

Crea la base `coworkhub` y un usuario `coworkhub` con permisos sobre ella.

## Ejecutar el backend

Carga tu `.env` en la sesión (PowerShell) y arranca:

```powershell
Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=]+)=(.*)$') { Set-Item -Path "env:$($Matches[1].Trim())" -Value $Matches[2].Trim() } }
.\mvnw.cmd spring-boot:run
```

Con Java:

```bash
./mvnw spring-boot:run
```

Tests (H2 en memoria, nunca tocan Aiven):

```bash
./mvnw test        # Windows: .\mvnw.cmd test
```

## Docker

Build de la imagen del backend:

```bash
docker build -t coworkhub-api .
docker run --rm -p 8080:8080 -e DB_URL=jdbc:mysql://HOST:PUERTO/defaultdb?sslMode=REQUIRED -e DB_USERNAME=... -e DB_PASSWORD=... -e JWT_SECRET=... coworkhub-api
```

Stack local completo (MySQL 8.4 + backend, ignora Aiven):

```bash
docker compose up --build
docker compose down        # conserva el volumen coworkhub-datos
```

> El `Dockerfile` está preparado y validado estáticamente; el primer `docker build` real se hará al desplegar (esta máquina de desarrollo no tenía Docker instalado).

## Despliegue en Render (backend, posterior)

1. En Render, crea un servicio desde este repo usando el Blueprint `render.yaml` (runtime Docker, health check `/actuator/health`).
2. Completa en el dashboard (nunca en git): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` de Aiven. `JWT_SECRET` lo genera Render.
3. Render inyecta `PORT`; la app ya lo respeta (`server.port=${PORT:8080}`).
4. Verifica `/actuator/health`, `/doc/swagger-ui.html` y el login con los usuarios seed.

## Frontend

**Pendiente** (ver `PENDIENTES.md`): interfaz HTML/CSS/JS que consuma esta API. El backend ya está completo y probado con curl/Swagger/tests.

## Roles

| Rol | Qué puede hacer |
| :--- | :--- |
| `ADMIN` | Todo. Único que crea/modifica/elimina catálogos (sedes, salas, equipamiento, servicios, planes). |
| `RECEPTIONIST` | Gestiona miembros y todas las reservas (crear, confirmar, completar, cancelar). |
| `MEMBER` | Consulta catálogos y disponibilidad; crea/ve/modifica/cancela **solo sus** reservas y ve **solo su** consumo. |

Autenticación: `POST /auth/login` → JWT Bearer de 60 min. Sin token o con token alterado → `401`; sin permiso o datos ajenos → `403` (cuerpo único `{error, codigo, timestamp}`).

## Usuarios de prueba (seed `import.sql`)

| Usuario | Contraseña | Rol |
| :--- | :--- | :--- |
| `admin` | `admin123` | `ADMIN` |
| `recepcion` | `recepcion123` | `RECEPTIONIST` |
| `ana` (+ miembro Ana Gómez) | `member123` | `MEMBER` |
| `luis` (+ miembro Luis Pérez) | `member123` | `MEMBER` |

Datos seed: 2 sedes · 6 salas (1 inactiva, con equipamiento) · 4 equipamientos · 3 servicios · 3 planes · 5 miembros (1 suspendido) · 15 reservas en todos los estados (fechas relativas a `CURDATE()`).

## Swagger UI

- Local: <http://localhost:8080/doc/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs> · exportado en [`docs/openapi.json`](docs/openapi.json)
- Grupos: `auth`, `catalogs`, `members`, `bookings`, `platform`. Botón **Authorize** con el token de `/auth/login`.

## Colección Postman (escenarios de aceptación)

Archivos en [`postman/`](postman/): `coworkhub.postman_collection.json` (v2.1, carpetas `00 Auth` … `04 Reservas y escenarios E01-E14`, 39 requests con assertions de status y `codigo`), `coworkhub-local.postman_environment.json` (`{{baseUrl}}` y tokens `{{tokenAdmin}}`, `{{tokenRecepcion}}`, `{{tokenAna}}`, `{{tokenLuis}}`, que se cargan al correr los logins) y `generate-collection.mjs` (fuente que regenera ambos JSON: `node postman/generate-collection.mjs`).

Antes de correrla: reiniciar la app (con `DB_DDL_AUTO=create` los datos seed quedan relativos a `CURDATE()`) y ejecutar las carpetas en orden; varios escenarios encadenan crear → capturar el id → actuar. Dos salvedades: **E07** (cancelar con <2 h) exige correrla cuando `now+90 min` cae dentro del horario de la sede 1 (07:00–21:00), y **E13** es secuencial por HTTP (`201` + `409`); la concurrencia real con bloqueo pesimista está cubierta por `BookingApiTest`.

GUI: importar colección y entorno en Postman y usar *Run collection*. CLI (Newman, sin instalar globalmente):

```powershell
npx -y newman run postman/coworkhub.postman_collection.json -e postman/coworkhub-local.postman_environment.json --bail
```

Verificada contra la app real en Aiven: 39/39 requests y 78/78 assertions en verde (detalle en [`PRUEBAS.md`](PRUEBAS.md) M8).

## Endpoints (resumen)

| Grupo | Rutas |
| :--- | :--- |
| Auth | `POST /auth/login` (público), `GET /auth/perfil` |
| Plataforma | `GET /actuator/health` (público) |
| Catálogos | CRUD `/api/sedes`, `/api/salas` (`?sedeId=`), `/api/equipamientos`, `/api/servicios-adicionales`, `/api/planes` |
| Miembros | CRUD `/api/miembros` (`?nombre=&estado=`), `PATCH /{id}/suspender`, `PATCH /{id}/activar`, `GET /{id}/consumo?mes=yyyy-MM` |
| Disponibilidad | `GET /api/disponibilidad?sedeId=&fecha=&horaInicio=&horaFin=` (+`capacidadMinima`, `equipamientoIds`) |
| Reservas | `POST /api/reservas`; `GET /api/reservas/{id}`; `GET /api/reservas?miembroId=` / `?salaId=&fecha=` / `?estado=`; `POST /api/reservas/{id}/servicios`; `DELETE /api/reservas/{id}/servicios/{servicioId}`; `POST /{id}/confirmar`, `/{id}/cancelar`, `/{id}/completar` |

Ejemplo rápido (con la app corriendo):

```bash
curl -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
curl http://localhost:8080/api/sedes -H "Authorization: Bearer <token>"
```

## Estructura del proyecto

```
src/main/java/com/coworkhub/
├── presentation/   # controllers, DTOs record, errores, seguridad JWT, Swagger
├── business/       # servicios (interfaz + impl), configuración, excepciones, seguridad
└── persistence/    # entidades JPA y repositorios
src/main/resources/ # application.properties, import.sql (seed obligatorio)
docs/openapi.json
postman/              # colección v2.1 + entorno + generador (node)
Dockerfile · docker-compose.yml · render.yaml
```

## Git

GitFlow en inglés, *conventional commits*, trabajo individual (merge directo a `develop`): `main` estable · `develop` integración · `feature/*`, `release/*`, `hotfix/*`. Ej.: `feat(bookings): add bookings and availability with all business rules`.

## Evidencias de funcionamiento

- `./mvnw test` → **23 tests en verde** (catálogos/miembros, reservas incl. concurrencia, cancelación con reloj fijo, seguridad JWT y Swagger).
- Arranques reales contra **Aiven MySQL** verificados: pool con `sslMode=REQUIRED`, conteos seed exactos (2/6/4/3/3/5/4/15), login admin → `GET /api/sedes`, sin token 401, MEMBER creando sede 403.
- Colección Postman (39 requests, escenarios E01–E14) ejecutada con Newman contra Aiven: **78/78 assertions en verde**.
- Detalle de lo hecho, escenarios de aceptación cubiertos y lo que falta: [`PENDIENTES.md`](PENDIENTES.md).
