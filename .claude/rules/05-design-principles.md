# Principios de diseño

- Seguir **SOLID** en todo el código.
- **Open/Closed mediante Strategy**: cuando un comportamiento varíe por tipo o regla, definir una interfaz de estrategia con implementaciones intercambiables en lugar de `if/else` o `switch` por tipo. Añadir un caso nuevo = añadir una clase, no modificar las existentes.
- **Factories antes que builders** por caso de uso: crear objetos con una factory con método `create`, p. ej. `ExpenseFactory.create(args...)`. Usar un builder solo si una factory no es viable.
- Preferir inmutabilidad (records / campos finales) en value objects y comandos.
- Inyección por constructor; sin inyección por campo.
- **No usar `Optional` como argumento** (de método, de constructor de record/comando/query ni de puerto). Un parámetro opcional se recibe como valor anulable documentado (Javadoc: «null = sin filtro / sin cambio») y quien lo recibe lo resuelve; si hay un `Optional` intermedio, se resuelve con `orElse(null)` antes de invocar, sin pasarlo a otra capa. `Optional` solo se admite como **tipo de retorno** (p. ej. `CategoryCatalog.find`).
