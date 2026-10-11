# API Portal Academico — I.E. Carlos Manuel Cox Rose

Backend REST del portal academico de secundaria. Expone los servicios que consume el frontend Angular
(`iecmcr_frontend`) para alumnos, docentes, secretaria y direccion.

- Java 21 · Spring Boot 4.1.1 · Spring Security 7 (JWT)
- PostgreSQL 17 · Flyway · Hibernate 7
- OpenAPI / Swagger UI

## Puesta en marcha

### 1. Base de datos

```bash
docker compose up -d
```

Si el puerto 5432 ya esta ocupado por un Postgres local, use otro puerto:

```bash
DB_PORT=5434 docker compose up -d
```

### 2. Variables de entorno

Copie `.env.example` y ajuste los valores. En desarrollo basta con exportar lo que difiera del default:

| Variable           | Default                        | Descripcion                                      |
|--------------------|--------------------------------|--------------------------------------------------|
| `DB_HOST`          | `localhost`                    | Host de PostgreSQL                               |
| `DB_PORT`          | `5432`                         | Puerto de PostgreSQL                             |
| `DB_NAME`          | `iecmcr`                       | Base de datos                                    |
| `DB_USER`          | `iecmcr`                       | Usuario                                          |
| `DB_PASSWORD`      | `iecmcr`                       | Contrasenia                                      |
| `SERVER_PORT`      | `8080`                         | Puerto del API                                   |
| `JWT_SECRET`       | valor de desarrollo            | Clave HMAC, minimo 32 caracteres                 |
| `DEFAULT_PASSWORD` | `Cmcr2026$`                    | Contrasenia inicial de las credenciales generadas |
| `STORAGE_ROOT`     | `./storage`                    | Raiz del almacenamiento de archivos              |
| `CORS_ORIGINS`     | `http://localhost:4200`        | Origenes permitidos para el frontend             |
| `BCRYPT_STRENGTH`  | `10`                           | Costo de BCrypt de las contrasenias              |

> En produccion `JWT_SECRET` y `DEFAULT_PASSWORD` son obligatorios.

### 3. Ejecutar

```bash
./mvnw spring-boot:run
```

El API queda en `http://localhost:8080/api` y la documentacion interactiva en
`http://localhost:8080/api/docs`.

Flyway crea el esquema y carga los datos de referencia (roles, modulos, permisos, grados y catalogo de
cursos). En el primer arranque se crea el usuario `director` con la contrasenia de `DEFAULT_PASSWORD`
y la marca de cambio obligatorio.

### 4. Datos de demostracion

El perfil `dev` activa `app.seed.demo-data`, que genera un anio academico con periodos, 5 salones,
4 docentes, 50 alumnos matriculados, horarios, trabajos y anuncios. Usuarios generados:

| Usuario      | Rol        |
|--------------|------------|
| `director`   | Director   |
| `secretaria` | Secretaria |
| `docente1..4`| Docente    |
| `alumno1..50`| Estudiante |

Todos con la contrasenia de `DEFAULT_PASSWORD`. Para desactivarlo use el perfil `prod`
(`--spring.profiles.active=prod`).

### 5. Pruebas

```bash
./mvnw test
```

Las pruebas incluidas son unitarias y no requieren base de datos.

## Estructura

```
com.quinvoracode.iecmcr
├── config/           Propiedades, CORS, cache, auditoria JPA y OpenAPI
├── shared/           Entidades base, DTOs comunes y manejo global de errores
├── security/         JWT, principal de usuario y evaluador de accesos por modulo
├── auth/             Login, refresh, logout y cambio de contrasenia
├── identity/         Personas, usuarios, roles, modulos y control de accesos
├── academic/         Anios academicos, periodos, grados, cursos, salones y asignaciones
├── student/          Registro y mantenimiento de alumnos
├── teacher/          Registro y mantenimiento de docentes
├── enrollment/       Matriculas y promocion masiva de salones
├── schedule/         Bloques horarios por salon y por docente
├── attendance/       Sesiones, registros y configuracion de asistencias
├── assignment/       Trabajos, adjuntos y cuestionarios
├── submission/       Entregas, calificacion e intentos de cuestionario
├── announcement/     Anuncios con audiencia y destinatarios
├── notification/     Bandeja de notificaciones
├── dashboard/        Indicadores por rol
├── storage/          Almacenamiento y descarga de archivos
├── audit/            Bitacora de acciones
└── bootstrap/        Usuario inicial y datos de demostracion
```

Cada modulo sigue el mismo corte: `entity`, `enums`, `repository`, `dto`, `mapper`, `service` +
`service/impl` y `controller`.

## Reglas de negocio implementadas

### Control de accesos
El director define, por rol, los modulos visibles y las acciones permitidas
(`/access-control/roles/{rol}`). Solo `DOCENTE` y `SECRETARIA` son configurables; los modulos de
direccion estan marcados como no configurables. El director siempre tiene acceso total. Cada login
devuelve el menu con los permisos vigentes, y un cambio de accesos invalida la cache al instante.

### Asistencias
Durante la clase, y hasta `editWindowMinutes` despues de la hora de fin, el docente modifica la
asistencia sin limite. Pasada esa ventana dispone de `postWindowEditLimit` modificaciones (1 por
defecto); un guardado que no cambia nada no consume cupo. Direccion y secretaria ajustan ambos
valores, la tolerancia de tardanza y el registro retroactivo desde `/attendance-settings`. Toda
edicion queda registrada en `attendance_session_edits`.

### Trabajos y entregas
Los trabajos se crean en borrador y al publicarse generan la entrega pendiente de cada alumno
matriculado y su notificacion. Los alumnos adjuntan archivos (pdf, doc, docx, xls, xlsx, ppt, pptx,
zip, rar, 7z, txt, csv, odt, ods; maximo 50 MB) o enlaces. Las entregas fuera de plazo se marcan como
tardias y aplican la penalidad configurada al calificar.

### Cuestionarios
Un trabajo de tipo `QUIZ` admite preguntas de alternativa unica, multiple, verdadero/falso y
respuesta abierta. El alumno nunca recibe las respuestas correctas; las preguntas cerradas se
califican automaticamente, se conserva el mejor intento y se respeta el limite de intentos y el
tiempo maximo. Si hay preguntas abiertas la entrega queda para revision del docente.

### Promocion de salones
`/promotions/preview` lista a los alumnos del salon con su asistencia y promedio. `/promotions`
promueve a todos o solo a los seleccionados, envia a los repitentes al salon del mismo grado del
anio destino y valida capacidad, anio y matriculas duplicadas. Cada ejecucion queda registrada con
su detalle por alumno.

### Anuncios
Secretaria y direccion eligen la audiencia (todos, docentes, alumnos, personal o destinatarios
especificos). Los anuncios de un docente se restringen automaticamente a sus propios salones y
cursos.

## Convenciones del API

- Prefijo `/api`, autenticacion `Authorization: Bearer <accessToken>`.
- Errores con cuerpo uniforme: `timestamp`, `status`, `code`, `message`, `path` y `errors` en las
  validaciones de campo.
- Listados paginados: `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.
  Parametros `page`, `size` y `sort`.
- Fechas en ISO-8601; las horas de horario y asistencia en `HH:mm`.
- Las propiedades nulas se omiten en las respuestas.

## Asistente de IA (Coxi)

Asistente conversacional integrado en el portal. Vive en `com.quinvoracode.iecmcr.assistant` y usa la
API de Google Gemini.

### Configuracion

| Variable         | Default                   | Descripcion                                     |
|------------------|---------------------------|-------------------------------------------------|
| `GEMINI_API_KEY` | vacio                     | Clave de Gemini. Sin ella el asistente se oculta |
| `AI_MAX_CONCURRENT` | `20`                   | Conversaciones simultaneas con el modelo         |
| `AI_MAX_PER_MINUTE` | `8`                    | Mensajes por minuto de cada usuario              |
| `AI_MODEL_FAST`  | `gemini-3.5-flash-lite`   | Modelo del modo rapido                           |
| `AI_MODEL_DEEP`  | `gemini-3.6-flash`        | Modelo del modo detallado                        |
| `AI_ENABLED`     | `true`                    | Interruptor general                              |

La clave puede ir en un archivo `.env` en la raiz del modulo (no se versiona); el `application.properties`
lo importa con `spring.config.import=optional:file:.env[.properties]`.

### Que puede hacer cada rol

Todo sale de los permisos por modulo, asi que direccion lo ajusta desde *Control de Accesos*:

| Modulo          | Permiso      | Significado                                       |
|-----------------|--------------|---------------------------------------------------|
| `AI_ASSISTANT`  | ver          | Puede usar el chat                                |
| `AI_ASSISTANT`  | crear        | Puede pedir borradores y proponer acciones        |
| `AI_ASSISTANT`  | actualizar   | Puede confirmar las acciones propuestas           |
| `AI_DATA_QUERY` | ver          | Puede preguntar por los datos del colegio         |

Por defecto: direccion y secretaria consultan datos (cada una con su alcance), docentes redactan y
proponen, y los alumnos solo conversan (orientacion del portal y apoyo para aprender, nunca la tarea hecha).

### Seguridad de las consultas de datos

`ReadOnlyQueryGuard` revisa el SQL que propone el modelo antes de ejecutarlo: solo `SELECT`, una sola
sentencia, sin palabras peligrosas, solo sobre las tablas del rol (`DataAccessScope`), con limite de filas
y `statement_timeout`. La consulta corre en una transaccion de solo lectura y queda registrada en auditoria
con la accion `AI_DATA_QUERY`. Los usuarios se leen por la vista `vw_assistant_users`, que no expone el hash
de la contrasenia.

### Acciones y publicacion programada

El asistente nunca escribe en la base por su cuenta: guarda una propuesta en `assistant_actions` y la
persona la confirma (`POST /assistant/acciones/{id}/confirmar`), momento en el que se ejecuta con los
servicios normales del portal. Si la propuesta trae fecha de programacion, el anuncio o el trabajo queda en
borrador con `scheduled_at`; `ScheduledPublisher` lo publica a su hora en nombre de quien lo programo.

### Endpoints

- `GET /assistant/estado` — disponibilidad y permisos del usuario.
- `POST /assistant/chat` — conversacion; responde en NDJSON (`texto`, `datos`, `formulario`, `accion`, `fin`, `error`).
- `GET /assistant/acciones` — propuestas pendientes.
- `POST /assistant/acciones/{id}/confirmar` · `POST /assistant/acciones/{id}/descartar`.
