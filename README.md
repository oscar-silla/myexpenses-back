# MyExpenses – Backend (monolito)

Backend de MyExpenses con arquitectura hexagonal modular (DDD), Spring Boot 4.2 y API First con OpenAPI.

## Requisitos

| Herramienta | Versión | Notas |
|---|---|---|
| Java (JDK) | **25** | Obligatorio; el build falla con una versión inferior (maven-enforcer). |
| Maven | **3.10.3** vía Maven Wrapper | Usa siempre `./mvnw` (`mvnw.cmd` en Windows): descarga la versión correcta. Si prefieres un Maven propio, mínimo **3.9**. |
| Docker + Docker Compose | Docker 24+ / Compose v2 | Para levantar PostgreSQL en local. |

Comprueba la versión de Java con `java -version` (debe indicar 25.x).

## Estructura

```
monolith/
├── domain/                      modelo de dominio puro
├── application/                 casos de uso, servicios y puertos (in / out)
├── infrastructure/
│   ├── adapter-in-rest/         controllers REST + contrato OpenAPI (API First)
│   └── adapter-out-persistence/ JPA, migraciones Flyway
└── bootstrap/                   arranque de Spring Boot y configuración
```

Las reglas de arquitectura están en `.claude/rules/` y se verifican automáticamente (maven-enforcer + ArchUnit) en cada build.

## Levantar el backend

### 1. Base de datos (PostgreSQL)

Antes de arrancar la aplicación, levanta PostgreSQL con Docker Compose:

```bash
docker compose up -d
docker compose ps        # espera a que el estado sea "healthy"
```

Usa la imagen `postgres:18.7`, el puerto `5432` y la base `myexpenses`. Por defecto el usuario y la contraseña son `myexpenses` / `myexpenses` (solo para desarrollo local). Para cambiarlos, define `DB_USER` y `DB_PASSWORD` en el entorno antes de levantar el compose y al arrancar la app.

Para pararla: `docker compose down` (conserva los datos) o `docker compose down -v` (borra los datos).

### 2. Compilar

```bash
./mvnw clean install -DskipTests
```

### 3. Arrancar la aplicación

```bash
java -jar bootstrap/target/bootstrap-0.0.1-SNAPSHOT.jar
```

o, sin generar el jar:

```bash
./mvnw -pl bootstrap spring-boot:run
```

> No uses `spring-boot:run` desde la raíz con `-am`: intenta ejecutarlo en módulos sin clase main.

La aplicación escucha en `http://localhost:8080`. Comprobación:

```bash
curl http://localhost:8080/api/v1/ping     # {"status":"UP"}
```

### Variables de entorno

| Variable | Por defecto |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/myexpenses` |
| `DB_USER` | `myexpenses` |
| `DB_PASSWORD` | `myexpenses` |

### Arrancar sin base de datos

Si solo quieres probar la API sin PostgreSQL, usa el perfil `nodb` (excluye datasource, JPA y Flyway, y sustituye los puertos de persistencia por stubs que fallan al usarse):

```bash
java -jar bootstrap/target/bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=nodb
```

Con `nodb` solo responde `GET /api/v1/ping`; los endpoints de datos devuelven 500.

### Datos de ejemplo (perfil `demo`)

El perfil `demo` carga, además de las migraciones, datos de ejemplo de diciembre de 2026. Requiere la BD del `docker-compose.yaml` levantada:

```bash
java -jar bootstrap/target/bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

Resultado esperado para `2026-12`: ingresos 3420.00, gastos 1645.80, balance 1774.20.

## API del MVP

Base: `http://localhost:8080/api/v1`. El "hoy" de negocio usa la zona `Europe/Madrid`.

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/categories` | Catálogo de categorías |
| GET | `/transactions` | Transacciones del periodo (paginado, filtro opcional `type`) |
| POST | `/transactions` | Crea una transacción (`date` opcional: por defecto hoy) |
| GET | `/transactions/summary` | Ingresos, gastos y balance del periodo |
| GET | `/transactions/by-category` | Totales y porcentajes por categoría |
| GET | `/transactions/{id}` | Detalle de una transacción |
| PUT | `/transactions/{id}` | Edita una transacción (todos los campos obligatorios) |
| DELETE | `/transactions/{id}` | Elimina una transacción |

El periodo se indica con `yearMonth=YYYY-MM` o con `from` + `to` (excluyentes); si se omite, se usa el mes actual.

```bash
curl http://localhost:8080/api/v1/categories

curl "http://localhost:8080/api/v1/transactions?yearMonth=2026-12&page=0&size=10"

curl -X POST http://localhost:8080/api/v1/transactions \
  -H 'Content-Type: application/json' \
  -d '{"type":"EXPENSE","amount":12.50,"categoryCode":"GROCERIES","description":"Compra"}'

curl "http://localhost:8080/api/v1/transactions/summary?yearMonth=2026-12"

curl "http://localhost:8080/api/v1/transactions/by-category?yearMonth=2026-12"
```

## Tests

```bash
./mvnw clean verify
```

No necesita PostgreSQL: los tests con contexto de Spring usan el perfil `nodb`.

## API First

El contrato está en `infrastructure/adapter-in-rest/src/main/resources/openapi/openapi.yaml`. Toda operación de la API debe figurar ahí: las interfaces y DTOs se generan en `target/generated-sources` durante el build y los controllers las implementan. No se editan ni se versiona el código generado.

## Problemas frecuentes

- **`Connection refused` al puerto 5432 al arrancar:** PostgreSQL no está levantado. Ejecuta `docker compose up -d` o usa el perfil `nodb`.
- **Error de versión de Java / enforcer:** necesitas JDK 25 (`JAVA_HOME` apuntando a él).
- **Puerto 5432 ocupado:** tienes otro PostgreSQL local; páralo o cambia el mapeo de puertos en `docker-compose.yaml` y `DB_URL`.
