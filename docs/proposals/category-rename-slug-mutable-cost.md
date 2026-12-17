# Alternativa descartada: slug mutable al renombrar una categoría

Fecha: 2026-12-17. Estado: **descartada** a favor de la identidad opaca
(`code` UUID sin guiones generado en servidor, ver
`category-management-endpoints.md`). Este documento deja constancia del
análisis de coste que motivó el descarte, para que no se reproponga sin
conocerlo.

## La opción

El `code` se deriva del nombre (slug: «Salud» → `SALUD`) y, al renombrar,
se regenera para seguir reflejando el nombre («Gastos Médicos» →
`GASTOS_MEDICOS`). Es la única forma coherente de tener códigos legibles
sin secuestrar nombres: el modelo intermedio —slug derivado pero
inmutable— deja `SALUD` ocupado tras renombrar a «Gastos Médicos» y crear
después «Salud» daría `409` sin que exista esa categoría en pantalla.

## Qué implica un simple renombrado

Como `code` es parte de la PK compuesta `(code, type)` de `categories` y
de la FK compuesta `(category_code, type)` de `transactions` (migraciones
V1–V2, FK sin `ON UPDATE`), renombrar no es un `UPDATE` de una fila. En
una sola transacción de base de datos habría que:

1. **Crear la categoría nueva** con el código regenerado, copiando tipo,
   color y `sort_order` de la antigua.
2. **Actualizar todas las transacciones asociadas**:
   `UPDATE transactions SET category_code = :nuevo WHERE category_code =
   :antiguo AND type = :type`. Con decenas de miles de transacciones en
   la categoría, son decenas de miles de filas reescritas solo para
   cambiar un nombre visible.
3. **Eliminar la categoría antigua**, una vez que ya no tiene
   transacciones asociadas.

La variante con `ON UPDATE CASCADE` en la FK esconde los pasos en la base
de datos, pero el trabajo físico es el mismo: PostgreSQL actualiza cada
fila referenciante igualmente.

## Coste técnico a largo plazo

- **Coste O(n) por renombrado**, donde n es el histórico completo de la
  categoría, no el periodo visible. Una operación que conceptualmente es
  O(1) —cambiar una etiqueta— pasa a escalar con los años de datos
  acumulados. El índice `idx_transactions_category` abarata localizar las
  filas, no reescribirlas.
- **Amplificación de escritura**: cada fila actualizada genera nueva
  versión de tupla (MVCC), entradas en los índices afectados, WAL y
  trabajo posterior de vacuum/autovacuum. Renombrar una categoría grande
  ensucia páginas e índices de toda la tabla de transacciones.
- **Duración y bloqueos**: la transacción mantiene bloqueos sobre todas
  las filas actualizadas hasta el commit. Mientras dura, escrituras
  concurrentes sobre esas transacciones esperan; lecturas con
  `SELECT ... FOR UPDATE` también. Cuanto mayor la categoría, mayor la
  ventana de contención por una operación cosmética.
- **Identidad inestable**: la URL `/categories/{type}/{code}` antigua deja
  de resolver tras cada renombrado; el front debe adoptar el código que
  devuelve el PATCH y cualquier referencia guardada (filtros, enlaces,
  cachés) queda rota o desactualizada.
- **Colisiones y casos borde**: el nuevo slug puede colisionar con otra
  categoría del tipo (`409`), el truncado a 32 caracteres puede hacer
  colisionar nombres distintos, y las semilla en inglés mutan a español
  al primer renombrado (`HOUSING` → `VIVIENDA`).
- **Complejidad operativa**: hay que garantizar atomicidad de los tres
  pasos, decidir el orden ante concurrencia con altas de transacciones
  en la categoría antigua y probar el camino con volúmenes realistas.
  Todo ese código y esos tests existen solo para sostener que el
  identificador se parezca al nombre, algo que el usuario no ve en
  pantalla.

Siendo justos: con el volumen actual de una app personal, renombrar
incluso con decenas de miles de filas probablemente se resolvería en
milisegundos o pocos segundos en PostgreSQL. El problema no es que hoy
sea inviable, es que el coste crece sin techo con el histórico y se paga
en bloqueos, WAL y complejidad por un beneficio puramente cosmético.

## Comparación con la identidad opaca elegida

| Aspecto | Slug mutable | Identidad opaca (elegida) |
|---|---|---|
| Renombrar | Crear categoría + actualizar n transacciones + borrar la antigua | `UPDATE` de 1 fila |
| Coste al crecer el histórico | O(n) por renombrado | O(1) siempre |
| Identidad / URL | Cambia con el nombre | Estable |
| Código legible | Sí | No (UUID sin guiones); semilla legible |
| Unicidad de nombre | Colisión de slug → `409` | Nombre normalizado + tipo → `409` (regla en Java, único en BBDD de respaldo) |
| Crear «Salud» tras renombrar a «Gastos Médicos» | Válido (código liberado) | Válido (nombre liberado) |

## Conclusión

Descartada. El código legible no compensa convertir cada renombrado en
una migración de datos proporcional al histórico. La identidad opaca con
unicidad por nombre normalizado + tipo da el mismo comportamiento visible
con renombrado gratuito y estable a cualquier volumen.
