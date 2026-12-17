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
- El `code` lo genera el servidor desde el nombre (mayúsculas, sin acentos,
  símbolos y espacios a `_`, máx. 32), porque el formulario de Stitch no lo
  pide; `sortOrder` = máximo del tipo + 1. Sin sufijos de desambiguación:
  cualquier colisión del código generado es `409`, igual que la del nombre.
- `400 VALIDATION_ERROR` (nombre 1–60, color `^#[0-9A-F]{6}$`, tipo válido).
- `409 CATEGORY_ALREADY_EXISTS` si choca el único `(type, name)` o el código
  generado ya existe para ese tipo.

### 3. `PATCH /api/v1/categories/{type}/{code}` — modificar

```json
{ "name": "Alimentación y hogar", "color": "#C85A42" }
```

- Solo nombre y color. `code` y `type` son la PK y la FK de las
  transacciones: cambiar el tipo (el prototipo de Stitch lo permite) dejaría
  las transacciones apuntando a una categoría de otro tipo. Recomendación:
  tipo inmutable; si se quiere mover, crear la nueva y borrar la antigua
  (con la reasignación del punto 4).
- `200` con la categoría actualizada; `409 CATEGORY_ALREADY_EXISTS` si el
  nuevo nombre ya existe en ese tipo.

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
- **Dominio**: invariantes de nombre (1–60, sin blancos extremos) y generación
  de `CategoryCode` desde el nombre; excepción de duplicado y de categoría
  protegida.
- **Aplicación**: casos de uso crear/modificar/eliminar y ampliación del
  listado con uso; puerto de salida con `save`, `update`, `delete` y
  reasignación de transacciones.
- **Persistencia**: migración V4 (semilla «Sin categoría»), consultas de uso
  por periodo con `LEFT JOIN` para incluir ceros, y borrado transaccional con
  reasignación previa.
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
4. ¿El `code` lo genera siempre el servidor o se acepta opcional en el POST?
