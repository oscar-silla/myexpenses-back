# MyExpenses – monolito

Spring Boot 4.2 / Java 25 / JPA / Flyway / PostgreSQL / Lombok. Paquete base `com.myexpenses.monolith`.

## Orquestación de desarrollo
La sesión principal orquesta; no implementa directamente. Flujo por cada funcionalidad:

1. **myexpenses-planner** (opus) → plan con tareas T1..Tn marcadas `simple`/`compleja`.
   Para peticiones sencillas, lanzarlo con `model: sonnet`.
   El plan se documenta siempre copiando `.claude/templates/proposal-template.html` a `docs/plans/<slug>-plan.html` y rellenando sus claves y huecos (fragmentos en `.claude/templates/proposal-snippets.html`); nunca se reescribe el HTML desde cero.
2. **myexpenses-developer** (sonnet) → implementa una tarea cada vez.
3. **myexpenses-tester** (sonnet; valorar `model: haiku` en tareas triviales) → tests y ejecución. Si reporta bugs de producción, volver al developer.
4. **myexpenses-documenter** (sonnet, MCP `atlassian-personal`) → registra el hito en el espacio Confluence `MyExpenses`.
5. **myexpenses-reviewer** (sonnet) → **obligatorio antes de todo `git push`**. Coordina a `myexpenses-security-reviewer` (seguridad) y `myexpenses-performance-reviewer` (cargas evitables: coste O(n) por operación, amplificación de escritura, N+1, migraciones bloqueantes).
   Sin hallazgos lo indica (sin vulnerabilidades / sistema optimizado); con hallazgos los lista y la sesión principal pregunta al usuario: abordar elementos concretos (developer/tester y luego revisar el arreglo) o continuar ignorándolos. Tras esa decisión escribe `.claude/.review-passed` (SHA de HEAD) y el hook `.claude/hooks/require-review-before-push.sh` deja pasar el push; cualquier commit posterior exige nueva revisión.

Reglas: el developer no escribe tests ni documenta; el tester solo toca `src/test`; el documenter solo usa `atlassian-personal` y solo escribe en el espacio `MyExpenses`.

## Reglas de arquitectura
Se cargan automáticamente desde `.claude/rules/`:
- `01-architecture-hexagonal.md` – hexagonal modular Maven + DDD
- `02-application-layer.md` – casos de uso, servicios y puertos (in/out)
- `03-api-first-openapi.md` – API First con OpenAPI generator
- `04-logging.md` – trazabilidad con `@Slf4j`
- `05-design-principles.md` – SOLID, Strategy, factories
- `06-persistence.md` – JPA: `@Modifying`, contexto de persistencia y tests transaccionales

El planner debe diseñar cumpliéndolas; el developer las aplica y el tester verifica que no se violan (p. ej. que `application` no dependa de `infrastructure`).

## Estado del esqueleto y comandos
Multi-módulo Maven: `domain`, `application`, `infrastructure/{adapter-in-rest,adapter-out-persistence}`, `bootstrap`.
- Build y tests completos (sin PostgreSQL): `./mvnw clean verify`
- Arranque sin BD: `./mvnw install -DskipTests` y `java -jar bootstrap/target/bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=nodb`; comprobar `GET /api/v1/ping`. Con BD usar `DB_URL`, `DB_USER`, `DB_PASSWORD`.
- No usar `spring-boot:run` desde la raíz con `-am`; usar `-pl bootstrap`.
- Rutas de test por módulo (`<módulo>/src/test/...`). Las reglas de arquitectura se verifican con maven-enforcer (poms de `domain` y `application`) y ArchUnit (`bootstrap/src/test/.../architecture`).
- Con varios agentes en paralelo no usar `clean` y limitar los builds con `-pl`.
- `application` no usa `@Service`: casos de uso y servicios llevan `@UseCase` / `@ApplicationService`.
- Transacciones: `@Transactional` en el `@UseCase` solo si encadena varias escrituras (única dependencia Spring en application: `spring-tx`); updates/deletes aislados, en el adaptador de persistencia. Detalle en `02-application-layer.md`.
- Puertos de persistencia con sufijo `PersistencePort` (no `RepositoryPort`).
- Tests de BD con Testcontainers (`postgres:18.7`, `@Testcontainers(disabledWithoutDocker = true)`: sin Docker se saltan). Nombrar las clases `*Test`: Surefire no recoge `*IT`.
- Perfil `nodb`: los adaptadores JPA llevan `@Profile("!nodb")` y `NoDatabaseConfig` registra puertos stub; solo `/ping` responde. Perfil `demo`: carga `db/demo` (datos de diciembre 2026).
- Los records de entrada/salida de los casos de uso van en `application.in.model` (no en `in.port`, lo prohíbe ArchUnit).
