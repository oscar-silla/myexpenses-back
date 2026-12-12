# MyExpenses – monolito

Spring Boot 4.2 / Java 25 / JPA / Flyway / PostgreSQL / Lombok. Paquete base `com.myexpenses.monolith`.

## Orquestación de desarrollo
La sesión principal orquesta; no implementa directamente. Flujo por cada funcionalidad:

1. **myexpenses-planner** (opus) → plan con tareas T1..Tn marcadas `simple`/`compleja`.
   Para peticiones sencillas, lanzarlo con `model: sonnet`.
2. **myexpenses-developer** (sonnet) → implementa una tarea cada vez.
3. **myexpenses-tester** (sonnet; valorar `model: haiku` en tareas triviales) → tests y ejecución. Si reporta bugs de producción, volver al developer.
4. **myexpenses-documenter** (sonnet, MCP `atlassian-personal`) → registra el hito en el espacio Confluence `MyExpenses`.

Reglas: el developer no escribe tests ni documenta; el tester solo toca `src/test`; el documenter solo usa `atlassian-personal` y solo escribe en el espacio `MyExpenses`.

## Reglas de arquitectura
Se cargan automáticamente desde `.claude/rules/`:
- `01-architecture-hexagonal.md` – hexagonal modular Maven + DDD
- `02-application-layer.md` – casos de uso, servicios y puertos (in/out)
- `03-api-first-openapi.md` – API First con OpenAPI generator
- `04-logging.md` – trazabilidad con `@Slf4j`
- `05-design-principles.md` – SOLID, Strategy, factories

El planner debe diseñar cumpliéndolas; el developer las aplica y el tester verifica que no se violan (p. ej. que `application` no dependa de `infrastructure`).
