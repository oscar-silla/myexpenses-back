# API First con OpenAPI

- El contrato OpenAPI (`openapi.yaml`) se escribe ANTES que el código. Toda operación de la API debe estar reflejada en él; no se crean endpoints a mano fuera del contrato.
- Los interfaces y DTOs se generan con **openapi-generator-maven-plugin** (spring, `interfaceOnly=true`) en `adapter-in-rest`; los controllers implementan las interfaces generadas.
- El código generado va a `target/generated-sources` y no se versiona ni se edita.
- Un cambio de API empieza modificando el YAML. Los DTOs generados se mapean a modelos de dominio/comandos en el adaptador; nunca se filtran a `application` ni a `domain`.
- Ubicación del contrato: `infrastructure/adapter-in-rest/src/main/resources/openapi/`.
