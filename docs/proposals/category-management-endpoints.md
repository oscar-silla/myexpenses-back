# Propuesta de endpoints backend — Gestión de categorías

Fecha: 2026-12-16. Fuentes revisadas: contrato OpenAPI de
`myexpenses-back` (`infrastructure/adapter-in-rest/src/main/resources/openapi/openapi.yaml`,
no hay contrato Avro en el repo), migraciones Flyway V1–V3 y módulo de
persistencia, y pantalla 3 «Gestión de Categorías» de Stitch (revisada hoy;
la pantalla ha crecido respecto a la revisión del 13 de diciembre).

## Lo que pide la pantalla (Stitch, pantalla 3)

- Pestañas Gastos (n) / Ingresos (n) con tarjetas por categoría: color,
  nombre, «N movimiento(s) · total del periodo» y acciones Modificar/Eliminar.
- Añadir categoría: nombre, tipo (Gasto/Ingreso) y color en gráficos.
- Modificar categoría: nombre, tipo y color.
- Eliminar con confirmación: si tiene movimientos, el front pregunta si se
  quiere eliminar la categoría junto con sus movimientos o migrarlos a «Sin
  categoría». Alcance actual: solo la eliminación conjunta; la migración
  queda fuera (ver punto 4).

## Lo que ya existe

- `GET /api/v1/categories?type=` — catálogo ordenado por tipo y `sortOrder`,
  con `code`, `name`, `type`, `color`. No expone uso ni total por periodo.
- `GET /api/v1/transactions/by-category` — totales y porcentaje por categoría
  del periodo, pero solo de categorías con movimientos (sin conteo y sin las
  categorías a cero), así que no cubre las tarjetas por sí solo.
- BBDD (V1–V3): `categories` con PK compuesta `(code, type)`, único
  `(type, name)`, `color` con check `^#[0-9A-F]{6}$`, `sort_order`; 8
  categorías semilla. `transactions` referencia `(category_code, type)` por FK
  compuesta, sin `ON DELETE`, así que hoy no se puede borrar una categoría
  con transacciones ni existe «Sin categoría».
- Dominio/aplicación: `Category`, `CategoryKey`, `HexColor` y puerto de
  salida `CategoryPersistencePort` solo con `findAll()`.

## Endpoints a definir

### 1. Ampliar `GET /api/v1/categories` con uso del periodo

Añadir los parámetros de periodo ya existentes (`yearMonth` o `from`+`to`,
por defecto mes actual Europe/Madrid) y dos campos por categoría:

```json
{
  "code": "GROCERIES", "name": "Alimentación", "type": "EXPENSE",
  "color": "#C85A42", "transactionCount": 2, "total": 355.80, "currency": "EUR"
}
```

Incluye categorías sin movimientos (`transactionCount: 0, total: 0`), que es
lo que la pantalla necesita y `by-category` no da. Las pestañas salen de
contar la lista por tipo; no hace falta endpoint de conteos. Alternativa
descartada: un `GET /categories/usage` separado obligaría al front a cruzar
dos respuestas para pintar una tarjeta.

### 2. `POST /api/v1/categories` — crear

```json
{ "name": "Salud", "type": "EXPENSE", "color": "#4E8264" }
```

- `201` con `Location: /api/v1/categories/EXPENSE/{code}` (code opaco generado) y la categoría.
- El `code` es identidad opaca e inmutable generada por el servidor (UUID
  aleatorio sin guiones, 32 hex, cabe justo en el `VARCHAR(32)` actual sin
  check de formato; `UUID.randomUUID()` de la librería estándar, sin
  dependencias nuevas), no se
  deriva del nombre; las semilla conservan sus códigos legibles (`HOUSING`,
  …). `sortOrder` = máximo del tipo + 1.
  Decisión de Óscar (2026-12-17): identidad opaca y renombrado gratuito,
  frente a slug mutable con cascada a transacciones.
- `400 VALIDATION_ERROR` (nombre 1–60, color `^#[0-9A-F]{6}$`, tipo válido).
- `409 CATEGORY_ALREADY_EXISTS` si ya existe una categoría del mismo tipo
  con el mismo nombre normalizado (minúsculas, sin acentos, espacios
  colapsados; la `ñ` se conserva, no se convierte en `n`: los nombres se guardan
  en UTF-8). **Regla de negocio en Java** (dominio/aplicación), no una
  restricción de BBDD: el servicio carga las categorías del tipo (tabla
  minúscula) y compara nombres normalizados, sin columna `normalized_name`.
  Decisión de Óscar (2026-12-17). No hay carrera: un solo usuario a la vez y el front bloquea la UI mientras
  una operación está en curso. A futuro cada usuario gestionará solo sus
  categorías y transacciones (alcance por usuario, fuera de esta propuesta). El
  único `(type, name)` de V1 se conserva tal cual como red de seguridad de
  nombre exacto.

### 3. `PATCH /api/v1/categories/{type}/{code}` — modificar

```json
{ "name": "Alimentación y hogar", "color": "#C85A42" }
```

- Solo nombre y color. `code` y `type` son inmutables: el `code` es
  identidad opaca, así que renombrar es un `UPDATE` de una fila y no toca
  transacciones (renombrar «Salud» a «Gastos Médicos» libera el nombre y
  crear «Salud» después es válido). Cambiar el tipo (el prototipo de Stitch
  lo permite) dejaría las transacciones apuntando a una categoría de otro
  tipo: tipo inmutable; mover transacciones entre categorías queda fuera de
  alcance (ver punto 4).
- `200` con la categoría actualizada; `409 CATEGORY_ALREADY_EXISTS` si el
  nuevo nombre normalizado ya pertenece a otra categoría de ese tipo.
  Renombrar a una variante del propio nombre («Salud» → «salud») es válido.

### 4. `DELETE /api/v1/categories/{type}/{code}` — eliminar

Decisión de Óscar (2026-12-17): alcance mínimo para alimentar la pantalla
de Stitch. No se define «Sin categoría» ni ninguna reasignación de
transacciones; eso queda para una funcionalidad futura (migrar/transferir
transacciones entre categorías).

- Parámetro de consulta `deleteTransactions` (boolean, por defecto `false`).
- Sin transacciones asociadas: se borra la fila; `204`.
- Con transacciones y `deleteTransactions=false`:
  `409 CATEGORY_IN_USE`. Es la señal para que el front pregunte al usuario.
- Con transacciones y `deleteTransactions=true`: se borran las transacciones
  de la categoría y después la categoría, en una sola transacción de BBDD
  (la FK no tiene `ON DELETE`); `204`. Es una acción destructiva y deliberada,
  de ahí el parámetro explícito: nunca se borran movimientos sin él.
- Coste: el borrado conjunto es O(n) sobre el histórico de la categoría
  (un único `DELETE ... WHERE category_code = ? AND type = ?`, apoyado en
  `idx_transactions_category`). Se acepta de forma consciente por ser una
  operación rara y explícita del usuario; el revisor de rendimiento lo
  señalará y se decide ignorarlo con este motivo. Sin carrera con
  inserciones: un usuario a la vez y UI bloqueada durante la operación.
- Futuro (fuera de alcance): migrar las transacciones a «Sin categoría» o a
  otra categoría (reasignación O(n), con su propia pantalla/funcionalidad).

No hace falta `GET /categories/{type}/{code}` individual: la pantalla trabaja
siempre con la lista completa.

## Cambios por módulo (sin tocar el contrato de transacciones)

- **Contrato OpenAPI**: operaciones `createCategory`, `updateCategory`,
  `deleteCategory`; esquemas `CreateCategoryCommand`,
  `UpdateCategoryCommand` y `CategoryQuery` (con `transactionCount`, `total`,
  `currency`; `Category` queda sin uso); códigos de error nuevos `CATEGORY_ALREADY_EXISTS` y
  `CATEGORY_IN_USE` en `Problem`; parámetro `deleteTransactions` en `deleteCategory`.
- **Dominio**: invariantes de nombre (1–60, recortado), normalización de
  nombre como regla de negocio de unicidad por tipo, `CategoryCode` como
  identificador opaco (semilla legible o generado, vía
  `CategoryCodeGenerator`) y excepción de duplicado.
- **Aplicación**: casos de uso crear/modificar/eliminar y ampliación del
  listado con uso. Puerto de categorías: `save`, `update`, `delete`, consulta
  de nombres por tipo. Puerto de transacciones: existencia y borrado por
  categoría. `DeleteCategoryUseCase` con `@Transactional` (encadena dos
  escrituras).
- **Persistencia**: sin migración de esquema; consultas de uso por periodo
  en una única consulta agregada con `LEFT JOIN` para incluir ceros. Sin
  tocar PK ni FK compuesta.
- **REST**: `CategoryController` implementa las operaciones generadas desde
  el OpenAPI, como ya hace con `listCategories`.

## Decisiones

Resueltas (2026-12-17, Óscar):

1. Tipo **inmutable** al modificar.
2. Borrado sin reasignación: `409 CATEGORY_IN_USE` salvo
   `deleteTransactions=true` (punto 4).
3. Categoría inexistente: `404 CATEGORY_NOT_FOUND` en todas las operaciones
   (PATCH, DELETE y también `createTransaction`, que cambia de 422 a 404).
   Un único `CategoryCatalog.getRequired` (2026-12-20).
4. `code` generado siempre por el servidor, opaco, nunca derivado del nombre
   ni aceptado del cliente; unicidad por nombre normalizado + tipo como
   regla de negocio en Java, sin restricción nueva en BBDD.
5. **PATCH parcial**: campo ausente o `null` = sin cambio; body vacío =
   `400`.
6. La `ñ` **no** se normaliza a `n` (UTF-8); sí se ignoran mayúsculas,
   acentos y espacios repetidos.
7. Nombre con blancos extremos: recortar en dominio y validar después.

8. Esquemas con nomenclatura CQRS: lado escritura `CreateCategoryCommand` y
   `UpdateCategoryCommand` (cuerpos de POST/PATCH) y `Category` (respuesta de
   POST/PATCH, sin uso); lado lectura `CategoryQuery` (elemento del listado,
   con `transactionCount`, `total` y `currency` obligatorios; el periodo solo
   existe ahí).

Deuda fuera de alcance: la API no tiene autenticación; a futuro habrá
usuarios y cada uno gestionará solo sus categorías y transacciones.
