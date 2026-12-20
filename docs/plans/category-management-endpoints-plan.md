# Plan: endpoints de gestión de categorías

Fecha: 2026-12-18. Origen: `docs/proposals/category-management-endpoints.md`
(decisiones ya cerradas; este plan no las reabre). Sin migraciones Flyway:
V1–V3, la PK `(code, type)` y la FK compuesta quedan intactas.

## Objetivo

Dar a la pantalla 3 de Stitch lo que necesita:

- `GET /api/v1/categories` con periodo y uso por categoría (`CategoryQuery`).
- `POST /api/v1/categories` — crear.
- `PATCH /api/v1/categories/{type}/{code}` — modificar nombre y/o color.
- `DELETE /api/v1/categories/{type}/{code}?deleteTransactions=` — eliminar.

## Hallazgos del código que el plan cubre

1. **`@Transactional` bloqueado hoy en `application`** por tres lados: enforcer
   de `application/pom.xml` (prohíbe `org.springframework*`, sin `spring-tx`),
   `ArchitectureRulesTest` (regla 3) y `UseCaseStructureTest`
   (`noClassIsFinalNorTransactional`). `DeleteCategoryUseCase` es el primero que
   lo usa. CLAUDE.md ya lo permite.
2. **404 en todos los casos.** `ErrorStatusResolver` mapea `NOT_FOUND → 422` y
   `CategoryNotFoundException` siempre es `NOT_FOUND`. Decisión (2026-12-20,
   revisada): `NOT_FOUND` pasa a 404 y `CategoryCatalog.getRequired` es el único
   método (sin `requireExisting` ni `asResource`). Una categoría inexistente es
   404 `CATEGORY_NOT_FOUND` en todas las operaciones, incluido `createTransaction`
   (cambia su contrato: antes 422).
3. **CORS** solo permite `GET, POST, OPTIONS`: hay que añadir `PATCH` y `DELETE`.
4. **Choque de nombres**: los DTOs generados `CreateCategoryCommand` y
   `UpdateCategoryCommand` coinciden con los records de `application.in.model`;
   en los mappers uno va con nombre totalmente cualificado.
5. **Tests existentes afectados**: `OpenApiContractTest`, `DomainExceptionsTest`,
   `ErrorStatusResolverTest`, `CategoryControllerTest`, `CategoryRestMapperTest`,
   `ListCategoriesUseCaseTest`, `DashboardApiE2ETest`, `BootstrapWiringTest`,
   `CorsSmokeTest`, `HttpErrorHandlingTest`.
6. **Unicidad sin consulta nueva**: la tabla es mínima; la regla se resuelve en
   dominio sobre `CategoryCatalog` (ya cargado vía `CategoryCatalogService`),
   que también da el 404 y el `sortOrder` (máximo + 1).
7. **`Category.name` sigue como `String`**; el VO `CategoryName` valida y
   normaliza en la entrada (comando, factory, `rename`).
8. **`maxLength: 60` en el contrato** rechaza un nombre con blancos extremos
   que, recortado, cabría. Se acepta como caso marginal (documentación); si se
   quiere ser estricto con «recortar y luego validar», quitar `maxLength` del YAML.

## Decisiones técnicas

- **Código**: interfaz `CategoryCodeGenerator` (Strategy) +
  `RandomUuidCategoryCodeGenerator` (`UUID.randomUUID().toString().replace("-", "")`,
  32 hex) en `domain.category`; bean en `DomainBeansConfig`; tests con generador fijo.
- **`CategoryFactory`** instanciable con un `CategoryCodeGenerator`:
  `create(type, CategoryName, HexColor, sortOrder)`; `restore(...)` sigue estático.
- **Normalización** (`CategoryName.normalized()`): trim, minúsculas con
  `Locale.ROOT`, blancos colapsados; la `ñ` se conserva y el resto de marcas
  diacríticas se eliminan (NFD + `\p{M}`).
- **Listado**: puerto de lectura nuevo `CategoryQueryPersistencePort`
  (`findWithActivity(DateRange, Optional<TransactionType>)` → `CategoryActivity`).
  Una sola consulta con `LEFT JOIN` (filtro de fecha en el `ON` para conservar los
  ceros), `count` y `coalesce(sum)`. Orden (INCOME primero, luego `sortOrder`) en Java.
- **Errores**: `ErrorKind.CONFLICT` → 409 (mapa por Strategy);
  `CategoryAlreadyExistsException` y `CategoryInUseException` (`CONFLICT`);
  `InvalidCategoryNameException` (`VALIDATION`, `VALIDATION_ERROR`).
- **PATCH vacío**: `minProperties: 1` solo documental; lo garantiza el mapper REST
  (sin `name` ni `color` → 400 `VALIDATION_ERROR`).
- **Transacciones**: `@Transactional` en `DeleteCategoryUseCase` (encadena
  `deleteByCategory` + `delete`; clase no `final`). Crear y modificar: una sola
  escritura, `@Transactional` en el adaptador.

## Tareas

### T1 — Contrato OpenAPI · simple
`infrastructure/adapter-in-rest/src/main/resources/openapi/openapi.yaml`:
- `listCategories` + parámetros de periodo (`YearMonth`, `From`, `To`);
  `items` → `CategoryQuery` (`code`, `name`, `type`, `color`, `transactionCount`,
  `total`, `currency`, todos obligatorios).
- `POST /api/v1/categories` (`createCategory`, body `CreateCategoryCommand`:
  `name` 1–60, `type`, `color`): 201 + `Location` + `Category`; 400, 409, 500.
- `/api/v1/categories/{type}/{code}`: `patch` (`updateCategory`,
  `UpdateCategoryCommand` con `name`/`color` opcionales, `minProperties: 1`):
  200 `Category`, 400, 404, 409, 500. `delete` (`deleteCategory`, query
  `deleteTransactions` boolean `default: false`): 204, 400, 404, 409, 500.
- Respuestas `NotFound` (`CATEGORY_NOT_FOUND`) y `Conflict`
  (`CATEGORY_ALREADY_EXISTS`, `CATEGORY_IN_USE`); `Problem.code` actualizado.

Dependencias: ninguna. Aceptación: el generador produce los métodos y DTOs
indicados; contrato de transacciones intacto.
Tester: actualizar `OpenApiContractTest` (operaciones, paths, códigos de error,
campos obligatorios de `CategoryQuery`, `default false`, `minProperties`).

### T2 — Dominio · compleja
`domain/.../category`: `CategoryName` (VO, 1–60, `normalized()`, `sameNameAs`),
`CategoryCodeGenerator` + `RandomUuidCategoryCodeGenerator`, `CategoryFactory`,
`Category.rename/recolor`, `CategoryCatalog` (`getRequired`,
`ensureNameAvailable`, `nextSortOrder`), `CategoryActivity`; `ErrorKind.CONFLICT`;
`CategoryNotFoundException` con kind `NOT_FOUND` único; excepciones nuevas.

Dependencias: ninguna (paralelo a T1 y T3).
Aceptación: `domain` sin Spring ni logging; `"  Alimentación   y Hogar "` →
`"alimentacion y hogar"`; `"Año"` → `"año"`; «Año» ≠ «Ano»; «Salud» = «SALUD» =
«Salúd»; renombrar «Salud» → «salud» excluyendo la propia clave es válido;
`./mvnw -pl domain verify`.
Tester: `CategoryNameTest` (límites 0/1/60/61), `RandomUuidCategoryCodeGeneratorTest`,
`CategoryFactoryTest`, `CategoryCatalogTest`; actualizar `DomainExceptionsTest`.

### T3 — `spring-tx` en `application` · simple
Developer: `application/pom.xml` (dependencia `spring-tx` y enforcer ajustado).
Tester: `ArchitectureRulesTest` regla 3 (permitir solo
`org.springframework.transaction.annotation..`), regla nueva (`@Transactional`
solo en `@UseCase`), `UseCaseStructureTest` (permitir en `DeleteCategoryUseCase`;
mantener «no final»).

Aceptación: `./mvnw -pl application verify`; ArchUnit sigue fallando ante
cualquier otro uso de Spring en `application`.

### T4 — Aplicación · compleja
Puertos: `CategoryPersistencePort` (+`save`, `update`, `delete`),
`TransactionPersistencePort` (+`existsByCategory`, `deleteByCategory`),
`CategoryQueryPersistencePort`. Modelos en `in.model`:
`CreateCategoryCommand`, `UpdateCategoryCommand`, `DeleteCategoryCommand`,
`ListCategoriesQuery`. Puertos de entrada y casos de uso
(`@UseCase`, `@Slf4j`, constructor): `CreateCategoryUseCase`,
`UpdateCategoryUseCase`, `DeleteCategoryUseCase` (`@Transactional`:
`getRequired` → si hay transacciones sin flag `CategoryInUseException` → con
flag `deleteByCategory` → `delete`), `ListCategoriesUseCase` reescrito.

Dependencias: T2, T3. Aceptación: sin UseCase→UseCase ni Service→Service;
`./mvnw -pl application verify`.
Tester: tests unitarios Mockito de los cuatro casos de uso (camino feliz, 404,
409, orden de borrado, `verify never`), `UseCaseStructureTest`, fixtures.

### T5 — Persistencia · compleja
`JpaCategoryPersistenceAdapter` (`save`, `update`, `delete`),
`JpaTransactionPersistenceAdapter` (`existsByCategory`, `deleteByCategory` con
`@Modifying @Query`, apoyado en `idx_transactions_category`),
`JpaCategoryQueryPersistenceAdapter` (`@Profile("!nodb")`, consulta agregada
única), `CategoryEntityMapper.toEntity`.

Dependencias: T2, T4. Aceptación: sin migraciones nuevas; una sola sentencia
para el listado (sin N+1); ceros incluidos; transacciones fuera del periodo no
cuentan.
Tester (Testcontainers `postgres:18.7`, clases `*Test`): ampliar los tests de
adaptadores de categorías y transacciones; nuevo test del adaptador de consulta.

### T6 — REST · compleja
`CategoryController` (`createCategory` 201 + `Location`, `updateCategory` 200,
`deleteCategory` 204, `listCategories` con periodo), `CategoryRestMapper`
(comandos, body vacío del PATCH → 400, `CategoryQuery`),
`ErrorStatusResolver` (`NOT_FOUND → 404`, `CONFLICT → 409`).

Dependencias: T1, T4. Aceptación: `createTransaction` con categoría inexistente
pasa a 404 `CATEGORY_NOT_FOUND`; PATCH/DELETE inexistente 404; PATCH `{}` 400; `DELETE` sin
parámetro = `false`; `type` inválido 400.
Tester: `CategoryControllerTest`, `CategoryRestMapperTest`,
`ErrorStatusResolverTest`, `TransactionControllerTest`, `HttpErrorHandlingTest`.

### T7 — Bootstrap · simple
`DomainBeansConfig` (generador y factory), `NoDatabaseConfig` (stubs y
`CategoryQueryPersistencePort`), `CorsConfig` (`GET, POST, PATCH, DELETE,
OPTIONS`).

Dependencias: T2, T4 (paralelo a T5 y T6). Aceptación: `./mvnw install
-DskipTests`; con `nodb` arranca y `/api/v1/ping` responde (comprobar que no hace
falta `PlatformTransactionManager`).
Tester: `BootstrapWiringTest`, `CorsSmokeTest`.

### T8 — E2E y verificación global · compleja (tester)
`CategoryManagementE2ETest` (perfil `demo`, limpieza `@AfterEach`): crear
«Salud» (code de 32 hex) → «salud» 409 → renombrar a «Gastos Médicos» y crear
«Salud» → listado con `transactionCount 0` → transacción en ella → `DELETE` 409
`CATEGORY_IN_USE` → `DELETE ?deleteTransactions=true` 204 y la transacción
desaparece → 404 en inexistente → `createTransaction` con categoría inexistente da 404.
Actualizar `DashboardApiE2ETest` (campos de uso, p. ej. total de `HOUSING`
850.00 con `yearMonth=2026-12`), revisar `FixedClockE2ETest` y ejecutar
`./mvnw clean verify`.

Dependencias: T1–T7.

### T9 — Documentación · simple (documenter)
Registrar el hito en Confluence (espacio `MyExpenses`) tras T8 en verde.

## Orden de ejecución

1. Ola 1 (paralelo): T1, T2, T3.
2. Ola 2: T4.
3. Ola 3 (paralelo, con `-pl` y sin `clean`): T5, T6, T7.
4. Ola 4: T8.
5. Ola 5: T9.

Modelo del developer: `simple` → sonnet (T1, T3, T7); `compleja` → sonnet con
más contexto u opus (T2, T4, T5, T6).

## Riesgos

- **Build roto entre T4 y T5–T7**: los puertos crecen antes que sus
  implementaciones. Encadenar las olas 2 y 3 y no ejecutar `verify` global hasta T8.
- **Primer `@Transactional` en `application`**: coordinar pom, ArchUnit y
  `UseCaseStructureTest`; confirmar que `nodb` sigue arrancando.
- **`NOT_FOUND` pasa de 422 a 404 también en `createTransaction`**: cambio de
  contrato asumido (decisión del usuario); actualizar `OpenApiContractTest`,
  `TransactionControllerTest` y los E2E que esperaban 422.
- **JPQL con `LEFT JOIN` entre entidades sin asociación**: soportado en
  Hibernate 6+; si no, consulta nativa. El filtro de fecha va en el `ON`.
- **`HexColor` lanza `IllegalArgumentException`** (500 si se salta la validación
  del contrato): lo protege el patrón de Bean Validation; cubrirlo en tests.
- **Borrado conjunto O(n)**: aceptado de forma consciente en la propuesta (acción
  rara, explícita y de un solo `DELETE`); el revisor de rendimiento lo marcará y
  se ignora con ese motivo.
- **Sin migración**: `uq_categories_type_name` se mantiene como red de seguridad
  de nombre exacto.

## Fuera de alcance

- Migrar o transferir transacciones entre categorías («Sin categoría»).
- Autenticación y categorías por usuario.
