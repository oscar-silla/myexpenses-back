# Persistencia (JPA)

## Contexto de partida
- `spring.jpa.open-in-view=false`: el contexto de persistencia dura lo que dura la transacción, no la petición.
- Sin `@Transactional` en el caso de uso, cada método del adaptador empieza con un contexto vacío y lo cierra al terminar (ver «Transacciones» en `02-application-layer.md`).

## `@Modifying`
- Por defecto, `@Modifying` **sin atributos**.
- `clearAutomatically = true` solo si, **dentro de la misma transacción**, una entidad afectada se ha cargado antes de la query masiva y se vuelve a leer después.
- `flushAutomatically = true` solo si hay cambios pendientes en esa transacción que deban escribirse antes y que Hibernate no vaya a volcar por sí mismo (su auto-flush ya cubre las tablas que toca la query).
- Quien añada cualquiera de los dos debe nombrar en un comentario el flujo de producción que lo necesita y cubrirlo con un test. Sin ese flujo, no se añade «por si acaso».

## Antes de razonar sobre el contexto de persistencia
Comprobar quién abre la transacción (caso de uso o adaptador) y qué se ha cargado dentro de ella. Una entidad recién creada por un mapper es *transient*: no está en el contexto y `clear`/`flush` no actúan sobre ella.

## Tests
- `@DataJpaTest` envuelve cada test en una transacción que en producción puede no existir. Un test no debe justificar código de producción con un escenario que solo se da por esa transacción de test.
- Si el comportamiento depende de los límites transaccionales, reproducirlos con `@Transactional(propagation = Propagation.NOT_SUPPORTED)`.
