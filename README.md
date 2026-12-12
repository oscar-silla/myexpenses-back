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

Si solo quieres probar la API sin PostgreSQL, usa el perfil `nodb` (excluye datasource, JPA y Flyway):

```bash
java -jar bootstrap/target/bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=nodb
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
