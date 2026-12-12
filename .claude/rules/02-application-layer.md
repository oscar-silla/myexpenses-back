# Capa application: in / out, casos de uso y servicios

- `application/in`: puertos de entrada, **casos de uso** y **servicios**.
- `application/out`: puertos de salida (interfaces).

## Caso de uso
Representa una acción de negocio en un escenario concreto.
- NO puede usar otro caso de uso.
- Solo puede usar **servicios** y **puertos de salida** (p. ej. `ExpenseRepositoryPort`).

## Servicio
Lógica que no es una acción de negocio concreta, o lógica centralizada reutilizable por varios casos de uso (p. ej. `calculateIVA(postalCode)`, o `getExpenses(RetryPolicy retryPolicy)` con lógica de reintentos, donde cada caso de uso decide su política).
- Un servicio NO puede llamar a otro servicio ni a un caso de uso. **Totalmente prohibido.**
- Solo puede usar puertos de salida.

## Comunicaciones permitidas
- In → UseCase → Service → Out
- In → UseCase → Out
- In → Service → Out

Cualquier otra combinación (UseCase→UseCase, Service→Service, Service→UseCase) es una violación y debe corregirse en el diseño, no esquivarse.

## Naming de puertos
El nombre de un puerto NUNCA hace referencia a la tecnología.
- KO: `MongoUserRepositoryPort`
- OK: `UserRepositoryPort`

La clase que lo implementa (en infraestructura) lleva la tecnología: `MongoUserRepositoryAdapter implements UserRepositoryPort`. Así cambiar Mongo por SQL no afecta al puerto ni a `application`.
