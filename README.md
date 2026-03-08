# AppConstruct Backend Java (Spring Boot)

Backend equivalente al `backend` actual, portado a Java con API en `/api`.

## Requisitos

- Java 17+
- Maven 3.9+

## Ejecutar

```bash
mvn spring-boot:run
```

Servidor por defecto: `http://localhost:5011/api`

## Build

```bash
mvn -DskipTests package
```

## Bootstrap De Usuarios

Desde [`appConstruct`](/Users/rabenavidess/solotodo/appConstruct) puedes generar los usuarios base para Firebase y el backend local con:

```bash
npm run backend:java:seed-users
```

El script crea o reutiliza estas cuentas:

- `admin`: `rubenandres462@gmail.com`
- `maestro`: `usuario@gmail.com`
- `ferreteria`: `ferreterua@gmail.com`

Ademas genera [`data/bootstrap-users.json`](/Users/rabenavidess/solotodo/backend-java/data/bootstrap-users.json), que el backend carga automaticamente al iniciar para conservar esos roles.

## Variables De Entorno (`.env`)

El proyecto carga variables desde `.env` (via `spring-dotenv`):

```env
APP_PORT=5011
APP_SERVICE_NAME=appconstruct-backend
APP_DATA_MODE=postgres
APP_CORS_ALLOWED_ORIGINS=http://localhost:5010,http://127.0.0.1:5010
FIREBASE_WEB_API_KEY=tu_web_api_key
FIREBASE_DEFAULT_ROLE=maestro
DATABASE_URL=postgresql://postgres:password@host:5432/database?schema=public
```

Con `DATABASE_URL` definida, el backend conecta a PostgreSQL al iniciar y crea/verifica automaticamente las tablas para todas las entidades `CP_*`.

Con `FIREBASE_WEB_API_KEY` definida, `/api/auth/login` y `/api/auth/register` delegan la autenticacion base a Firebase Auth usando email/password. Luego el backend crea su propia sesion interna para el resto de la API.

Si un usuario existe en Firebase pero aun no existe localmente, el backend lo aprovisiona automaticamente con el rol definido en `FIREBASE_DEFAULT_ROLE` (por defecto `maestro`).

## Importar Taxonomia

Hay scripts SQL para cargar categorias, subcategorias y familias directamente en PostgreSQL.

Ejemplos desde `backend-java/`:

```bash
psql "$DATABASE_URL" -f scripts/upsert-cp-categorias.sql
psql "$DATABASE_URL" -f scripts/upsert-cp-subcategorias.sql
psql "$DATABASE_URL" -f scripts/upsert-cp-familias.sql
psql "$DATABASE_URL" -f scripts/upsert-cp-productos-maestro.sql
```

Cada script es idempotente:

- `upsert-cp-categorias.sql`: inserta categorias por `nombre`.
- `upsert-cp-subcategorias.sql`: inserta subcategorias por `categoria + nombre`.
- `upsert-cp-familias.sql`: inserta familias por `categoria + subcategoria + nombre`.
- `upsert-cp-productos-maestro.sql`: inserta productos genericos del catalogo maestro por `familia + nombre + marca`.

Los ids se generan en formato UUID-texto de manera deterministica para mantener consistencia entre ejecuciones.

Edita el bloque `VALUES (...)` dentro de cada archivo para cargar tus propios datos.

## Importar Ubicaciones

El formulario de registro consume catalogos de:

- `cp_region`
- `cp_ciudad`
- `cp_comuna`

Carga los datos en este orden:

```bash
psql "$DATABASE_URL" -f scripts/upsert-cp-regiones.sql
psql "$DATABASE_URL" -f scripts/upsert-cp-ciudades.sql
psql "$DATABASE_URL" -f scripts/upsert-cp-comunas.sql
```

Notas:

- El nivel `ciudad` usado por la app se carga con el nivel intermedio del catalogo chileno (`provincia`), para permitir el flujo `region -> ciudad -> comuna`.
- Tambien se genera [`data/chile-locations.json`](/Users/rabenavidess/solotodo/backend-java/data/chile-locations.json), que el backend usa como fallback de lectura si PostgreSQL aun no tiene esos catalogos cargados.

## Usuarios De Prueba

Puedes cargar dos usuarios de prueba directamente en PostgreSQL con:

```bash
psql "$DATABASE_URL" -f scripts/upsert-test-cp-usuarios.sql
```

El script deja estos usuarios:

- `test@gmail.com` con rol `maestro`
- `test1@gmail.com` con rol `ferreteria`

Password local para ambos:

```text
Test123!
```

El mismo script tambien crea o actualiza la fila asociada en `cp_ferreteria` para `test1@gmail.com`.

## Notas

- Mantiene los mismos endpoints del backend TypeScript.
- Arquitectura segmentada por responsabilidad:
  - `controller/`: controladores por dominio (`AuthController`, `CatalogoFerreteriaController`, etc.).
  - `service/`: servicios por dominio y una fachada interna de casos de uso.
  - `repository/`: `InMemoryRepository` para acceso a datos en memoria.
  - `entity/`: entidades separadas, todas con prefijo `CP_`.
  - `dto/request` y `dto/response`: contratos tipados de entrada/salida.
- Persistencia actual: en memoria (seed inicial igual al backend actual).
