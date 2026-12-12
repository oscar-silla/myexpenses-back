# Arquitectura: hexagonal modular + DDD (Maven multi-módulo)

Un módulo Maven por capa. Las dependencias apuntan siempre hacia dentro: `bootstrap → infrastructure → application → domain`. Nunca al revés.

```
monolith/                          (pom padre, packaging pom)
├── domain/                        modelo puro: entidades, value objects, eventos, excepciones de dominio
├── application/                   casos de uso + puertos
│   ├── in/                        puertos de entrada, casos de uso y servicios
│   └── out/                       puertos de salida (repositorios, servicios externos)
├── infrastructure/
│   ├── adapter-in-rest/           controllers REST (implementan la API generada por OpenAPI), mappers DTO
│   └── adapter-out-persistence/   JPA, entidades de BD, mappers, implementaciones de puertos out
└── bootstrap/                     @SpringBootApplication, configuración, wiring
```

## Reglas
- `domain` no depende de Spring, JPA ni de ningún framework (solo Java y, si hace falta, Lombok).
- `application` depende solo de `domain`. No conoce HTTP, JPA ni ninguna tecnología concreta.
- `infrastructure` implementa los puertos de `application`; `bootstrap` es el único que ensambla todo.
- Las entidades JPA viven en `adapter-out-persistence` y se mapean a/desde el modelo de dominio; el dominio nunca lleva anotaciones de persistencia.
- Paquete base: `com.myexpenses.monolith.<módulo>`.
- Las migraciones Flyway viven en el módulo de persistencia o en `bootstrap` (decidir en el plan y mantenerlo).
