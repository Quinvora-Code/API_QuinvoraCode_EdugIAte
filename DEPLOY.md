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
| `DB_POOL_MAX` | `5` | Neon free limita conexiones; con el pooler 5 es suficiente |
| `DB_POOL_MIN` | `1` | |
| `JWT_SECRET` | 64 caracteres hexadecimales aleatorios | `openssl rand -hex 32`. Si cambia, todas las sesiones activas se invalidan |
| `DEFAULT_PASSWORD` | contrasenia inicial de las cuentas nuevas | La usa el usuario `director` del primer arranque y cada cuenta que cree secretaria |
| `CORS_ORIGINS` | `https://<sitio-del-frontend>.onrender.com` | Sin barra final. Se pueden listar varios separados por coma |
| `STORAGE_ROOT` | `/app/storage` | Ver la seccion de archivos adjuntos |

La cadena que entrega Neon (`postgresql://usuario:clave@host/base?sslmode=require&channel_binding=require`)
no sirve tal cual: hay que separarla en `DB_URL`, `DB_USER` y `DB_PASSWORD` como muestra la tabla.

## 3. Primer inicio de sesion

1. Al terminar el despliegue, Flyway aplica `V1`, `V2` y `V3` sobre la base vacia.
2. Entrar al portal con el usuario `director` y la contrasenia de `DEFAULT_PASSWORD`.
3. El sistema obliga a cambiarla en ese primer ingreso.
4. Desde Direccion > Usuarios y Credenciales se crean o reinician las demas cuentas.

## 4. Cosas que conviene saber

**El plan Free duerme.** Tras 15 minutos sin trafico Render apaga la instancia; la siguiente peticion
tarda entre 30 y 60 segundos en responder mientras el contenedor vuelve a levantar (la aplicacion en si
arranca en ~6 segundos). Para un portal de uso diario conviene el plan Starter.

**Los archivos adjuntos son efimeros.** Con `STORAGE_ROOT=/app/storage` los trabajos, materiales e
imagenes de anuncios viven en el disco del contenedor y se pierden en cada despliegue o reinicio. Los
registros en la base (notas, asistencias, entregas) no se ven afectados. Para conservarlos hay que
agregar un **Disk** de Render (plan de pago), montarlo en `/var/data` y poner `STORAGE_ROOT=/var/data/storage`.

**Neon tambien se suspende.** La primera consulta despues de un rato ociosa tarda unos segundos; el
timeout de conexion del pool es de 20 segundos, suficiente para ese despertar.

**Swagger queda apagado en produccion** (`springdoc.*.enabled=false` en `application-prod.properties`).
Para revisarlo en el servidor, poner esas propiedades en `true` temporalmente.

## 5. Despliegue con blueprint (alternativa)

El archivo `render.yaml` define el mismo servicio. Con **New > Blueprint** apuntando a este repositorio,
Render crea el servicio y pide los valores de las variables marcadas como secretas.
