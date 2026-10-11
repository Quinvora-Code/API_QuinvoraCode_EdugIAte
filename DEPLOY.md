# Despliegue del API en Render

El servicio se construye con el `Dockerfile` de este repositorio (Java 21 + Maven en la etapa de build,
JRE 21 en la etapa final). La base de datos es PostgreSQL en Neon; Flyway crea el esquema en el primer
arranque y `DirectorBootstrapRunner` crea el usuario inicial `director` si todavia no existe ningun
usuario con ese rol.

## 1. Crear el Web Service

En el panel de Render: **New > Web Service > Build and deploy from a Git repository**.

| Campo | Valor |
|---|---|
| Repository | `Benites-Corp/API_QuinvoraCode_I.E.CarlosManuelCoxRosse` |
| Branch | `main` |
| Language / Runtime | `Docker` |
| Dockerfile Path | `./Dockerfile` |
| Instance Type | `Free` (o superior) |
| Health Check Path | `/api/actuator/health` |

El puerto lo entrega Render en la variable `PORT` y la aplicacion ya la respeta.

## 2. Variables de entorno

| Variable | Valor | Notas |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | Ya viene en el Dockerfile; dejarla explicita no molesta |
| `DB_URL` | `jdbc:postgresql://<host-neon>/<base>?sslmode=require` | Formato JDBC, **sin** usuario ni contrasenia y **sin** `channel_binding` (el driver JDBC no lo entiende) |
| `DB_USER` | usuario de Neon | |
| `DB_PASSWORD` | contrasenia de Neon | Marcar como secreta |
| `DB_POOL_MAX` | `5` | Neon free limita conexiones; con el pooler 5 es suficiente (ver "Concurrencia") |
| `DB_POOL_MIN` | `1` | |
| `JWT_SECRET` | 64 caracteres hexadecimales aleatorios | `openssl rand -hex 32`. Si cambia, todas las sesiones activas se invalidan |
| `DEFAULT_PASSWORD` | contrasenia inicial de las cuentas nuevas | La usa el usuario `director` del primer arranque y cada cuenta que cree secretaria |
| `CORS_ORIGINS` | `https://<sitio-del-frontend>.onrender.com` | Sin barra final. Se pueden listar varios separados por coma |
| `STORAGE_PROVIDER` | `r2` | Guarda los adjuntos en Cloudflare R2. Ver la seccion de archivos adjuntos |
| `R2_ACCOUNT_ID` | Account ID de Cloudflare | Aparece en R2 > Account details |
| `R2_ACCESS_KEY_ID` | Access Key ID del token de R2 | Marcar como secreta |
| `R2_SECRET_ACCESS_KEY` | Secret Access Key del token de R2 | Marcar como secreta |
| `R2_BUCKET` | `iecmcr-archivos` | Bucket privado, sin acceso publico |
| `STORAGE_ROOT` | `/app/storage` | Solo se usa con `STORAGE_PROVIDER=local` |

La cadena que entrega Neon (`postgresql://usuario:clave@host/base?sslmode=require&channel_binding=require`)
no sirve tal cual: hay que separarla en `DB_URL`, `DB_USER` y `DB_PASSWORD` como muestra la tabla.

## 3. Primer inicio de sesion

1. Al terminar el despliegue, Flyway aplica las migraciones pendientes (`V1` a `V5`). `V5` solo agrega
   indices; en una base existente tarda unos segundos.
2. Entrar al portal con el usuario `director` y la contrasenia de `DEFAULT_PASSWORD`.
3. El sistema obliga a cambiarla en ese primer ingreso.
4. Desde Direccion > Usuarios y Credenciales se crean o reinician las demas cuentas.

## 4. Cosas que conviene saber

**El plan Free duerme.** Tras 15 minutos sin trafico Render apaga la instancia; la siguiente peticion
tarda entre 30 y 60 segundos en responder mientras el contenedor vuelve a levantar (la aplicacion en si
arranca en ~6 segundos). Para un portal de uso diario conviene el plan Starter.

**Los archivos adjuntos van a Cloudflare R2.** El disco del contenedor de Render se borra en cada
despliegue o reinicio, por eso en produccion se usa `STORAGE_PROVIDER=r2`. El bucket es privado: los
archivos siempre pasan por `/api/files/{id}/download`, que valida la sesion y que el usuario pueda ver el
trabajo o la entrega a la que pertenece el archivo. El plan gratuito de R2 incluye 10 GB y no cobra por
descargas. Si faltan variables `R2_*` con `STORAGE_PROVIDER=r2`, la aplicacion no arranca y lo indica en el log.

**Neon tambien se suspende.** La primera consulta despues de un rato ociosa tarda unos segundos; el
timeout de conexion del pool es de 20 segundos, suficiente para ese despertar.

**Swagger queda apagado en produccion** (`springdoc.*.enabled=false` en `application-prod.properties`).
Para revisarlo en el servidor, poner esas propiedades en `true` temporalmente.

**Concurrencia.** Las transacciones son cortas y nada retiene una conexion mientras espera algo lento:
BCrypt del login, la subida de archivos a R2 y la llamada al modelo de IA corren fuera de la transaccion, y la
bitacora se escribe en lotes desde una cola en memoria. En una prueba local con `DB_POOL_MAX=5`, 150 sesiones
simultaneas (login + dashboard + trabajos + anuncios + horario, 3 300 peticiones) se atendieron sin errores.
Si se usa el endpoint `-pooler` de Neon y un plan con mas recursos, se puede subir a `10`.

Variables opcionales de ajuste (todas tienen un valor por defecto razonable):

| Variable | Default | Uso |
|---|---|---|
| `BCRYPT_STRENGTH` | `10` | Costo de BCrypt. Los hashes con otro costo se regeneran solos en el siguiente login |
| `AI_MAX_CONCURRENT` | `20` | Conversaciones simultaneas con el modelo; las demas reciben "intenta en unos segundos" |
| `AI_MAX_PER_MINUTE` | `8` | Mensajes por minuto que puede enviar cada usuario al asistente |

**Caches en memoria.** Permisos por rol, salones/cursos de cada usuario para anuncios, horario y
rendimiento de cada salon se guardan unos segundos o minutos en memoria (ver `CacheConfig`). Funcionan con
una sola instancia del API; si algun dia se levantan varias, los datos cacheados pueden tardar hasta esos
tiempos en verse iguales en todas.

## 5. Despliegue con blueprint (alternativa)

El archivo `render.yaml` define el mismo servicio. Con **New > Blueprint** apuntando a este repositorio,
Render crea el servicio y pide los valores de las variables marcadas como secretas.
