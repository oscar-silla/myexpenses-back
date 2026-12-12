# Trazabilidad y logging

- Usar `@Slf4j` de Lombok en cada clase con comportamiento relevante (casos de uso, servicios, adaptadores, controllers). No usar `System.out` ni loggers manuales.
- Loguear con parámetros (`log.info("Creating expense id={}", id)`), nunca concatenando strings.
- Niveles: `INFO` inicio/fin de casos de uso y eventos de negocio; `DEBUG` detalle técnico; `WARN` situaciones recuperables (reintentos); `ERROR` fallos, incluyendo la excepción como último argumento.
- Registrar entrada y resultado de cada caso de uso y las llamadas a puertos de salida relevantes, con identificadores de negocio para poder seguir una petición de extremo a extremo.
- Nunca loguear datos sensibles (credenciales, datos personales completos).
- `domain` no loguea (es puro); el logging va en application e infrastructure.
