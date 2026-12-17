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
- Eliminar con confirmación: si tiene movimientos, avisa de que pasarán a
  «Sin categoría».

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

- `201` con `Location: /api/v1/categories/EXPENSE/SALUD` y la categoría.
- El `code` es identidad opaca e inmutable generada por el servidor (UUID
  aleatorio sin guiones, 32 hex, cabe justo en el `VARCHAR(32)` actual sin
  check de formato; `UUID.randomUUID()` de la librería estándar, sin
  dependencias nuevas), no se
  deriva del nombre; las semilla conservan sus códigos legibles (`HOUSING`,
  …) y `UNCATEGORIZED` es «Sin categoría». `sortOrder` = máximo del tipo + 1.
  Decisión de Óscar (2026-12-17): identidad opaca y renombrado gratuito,
  frente a slug mutable con cascada a transacciones.
- `400 VALIDATION_ERROR` (nombre 1–60, color `^#[0-9A-F]{6}$`, tipo válido).
- `409 CATEGORY_ALREADY_EXISTS` si ya existe una categoría del mismo tipo
  con el mismo nombre normalizado (minúsculas, sin acentos, espacios
  colapsados). Regla de negocio en Java (dominio/aplicación) respaldada por
  único `(type, normalized_name)` en BBDD como red de seguridad ante
  concurrencia; la comprobación en Java sola tiene condición de carrera.

### 3. `PATCH /api/v1/categories/{type}/{code}` — modificar

```json
{ "name": "Alimentación y hogar", "color": "#C85A42" }
```

- Solo nombre y color. `code` y `type` son inmutables: el `code` es
  identidad opaca, así que renombrar es un `UPDATE` de una fila y no toca
  transacciones (renombrar «Salud» a «Gastos Médicos» libera el nombre y
  crear «Salud» después es válido). Cambiar el tipo (el prototipo de Stitch
  lo permite) dejaría las transacciones apuntando a una categoría de otro
  tipo: tipo inmutable; si se quiere mover, crear la nueva y borrar la
  antigua (con la reasignación del punto 4).
- `200` con la categoría actualizada; `409 CATEGORY_ALREADY_EXISTS` si el
  nuevo nombre normalizado ya pertenece a otra categoría de ese tipo.
  Renombrar a una variante del propio nombre («Salud» → «salud») es válido.

### 4. `DELETE /api/v1/categories/{type}/{code}` — eliminar

- `204` sin contenido.
- Para cumplir el diseño («pasarán a Sin categoría») hace falta una
  migración V4 que siembre `UNCATEGORIZED` («Sin categoría») para INCOME y
  EXPENSE, y que el borrado reasigne las transacciones a esa categoría en la
  misma transacción antes de borrar.
- Borrar la propia «Sin categoría»: `422 CATEGORY_PROTECTED`.
- Alternativa si no se quiere «Sin categoría»: rechazar con
  `409 CATEGORY_IN_USE` cuando tenga transacciones. Es más simple, pero
  contradice el texto de confirmación del diseño.

No hace falta `GET /categories/{type}/{code}` individual: la pantalla trabaja
siempre con la lista completa.

## Cambios por módulo (sin tocar el contrato de transacciones)

- **Contrato OpenAPI**: operaciones `createCategory`, `updateCategory`,
  `deleteCategory`; esquemas `CreateCategoryRequest`,
  `UpdateCategoryRequest`; campos `transactionCount`, `total`, `currency` en
  `Category`; códigos de error nuevos `CATEGORY_ALREADY_EXISTS` y
  `CATEGORY_PROTECTED` en `Problem`.
- **Dominio**: invariantes de nombre (1–60, sin blancos extremos),
  normalización de nombre como regla de negocio de unicidad por tipo y
  `CategoryCode` como identificador opaco (semilla legible o generado);
  excepción de duplicado y de categoría protegida.
- **Aplicación**: casos de uso crear/modificar/eliminar y ampliación del
  listado con uso; puerto de salida con `save`, `update`, `delete` y
  reasignación de transacciones.
- **Persistencia**: migración V4 (columna `normalized_name` rellena para
  semilla y «Sin categoría», único `(type, normalized_name)` sustituyendo al
  `(type, name)`, semilla «Sin categoría»), consultas de uso por periodo con
  `LEFT JOIN` para incluir ceros, y borrado transaccional con reasignación
  previa. Sin tocar PK ni FK compuesta.
- **REST**: `CategoryController` implementa las operaciones generadas desde
  el OpenAPI, como ya hace con `listCategories`.

## Decisiones abiertas

1. ¿Tipo inmutable al modificar (recomendado) o se permite cambiarlo
   reasignando transacciones?
2. ¿Borrado con reasignación a «Sin categoría» (diseño actual, migración V4)
   o rechazo `409 CATEGORY_IN_USE`?
3. Para categoría inexistente en PATCH/DELETE: hoy `NOT_FOUND` mapea a 422
   porque el MVP no tenía recursos direccionables; con `{type}/{code}` en la
   ruta, lo idiomático sería `404 CATEGORY_NOT_FOUND`. Hay que decidir si se
   cambia el mapeo solo para estas operaciones.
4. ~~¿El `code` lo genera siempre el servidor o se acepta opcional en el
   POST?~~ Resuelta el 2026-12-17: identidad opaca generada por el servidor,
   nunca derivada del nombre ni aceptada del cliente; unicidad por nombre
   normalizado + tipo como regla de negocio, con único en BBDD de respaldo.
