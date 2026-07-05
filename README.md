# citasalud-service

Microservicio de reserva de citas médicas en línea 24/7. Construido con Arquitectura Limpia (Robert Martin), API First (OpenAPI 3), BDD (Cucumber 7 + JUnit 5) y Spring Boot 4.1 + Java 26.

## Prerrequisitos

- Java 26 (JDK)
- Gradle 8+ (o usar `./gradlew`)
- Docker (para TestContainers en pruebas de integración)
- PostgreSQL 15 (para ejecución local)

## Estructura de base de datos

| Directorio | Propósito |
|---|---|
| `src/main/resources/db/migration/` | Migraciones versionadas Flyway (`V1__...`) — esquema DDL |
| `src/main/resources/db/data/` | Seed data repetible Flyway (`R__datos_iniciales.sql`) — datos de médicos y franjas |
| `src/test/resources/db/` | Datos de prueba (`R__datos_prueba.sql`) — solo se aplican en contexto de test |

## Configuración local

Crear base de datos PostgreSQL:
```sql
CREATE DATABASE citasalud;
CREATE USER citasalud WITH PASSWORD 'citasalud';
GRANT ALL PRIVILEGES ON DATABASE citasalud TO citasalud;
```

Variables de entorno requeridas:
```
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/citasalud
SPRING_DATASOURCE_USERNAME=citasalud
SPRING_DATASOURCE_PASSWORD=citasalud
WHATSAPP_API_URL=http://localhost:8081/whatsapp
```

## Ejecución

```bash
./gradlew bootRun
```

El servicio inicia en `http://localhost:8080`.

## API

El contrato OpenAPI completo está en `src/main/resources/openapi/citas-api.yml`.

Endpoints principales:
- `GET /api/v1/medicos` — Lista médicos disponibles
- `GET /api/v1/medicos/{id}/disponibilidad` — Consulta franjas horarias libres
- `POST /api/v1/citas` — Reserva una cita
- `GET /api/v1/citas/{id}` — Consulta una cita existente
- `GET /actuator/health` — Estado del servicio

Documentación interactiva (Swagger UI): `http://localhost:8080/swagger-ui.html`

## Pruebas

```bash
# Todas las pruebas + verificación JaCoCo
./gradlew test jacocoTestReport jacocoTestCoverageVerification

# Solo pruebas unitarias
./gradlew test --tests "org.ups.citasalud.unit.*"

# Escenarios BDD US1
./gradlew test --tests "org.ups.citasalud.functional.*" -Dcucumber.filter.tags="@US1"
```

El informe de cobertura JaCoCo se genera en `build/reports/jacoco/test/html/index.html`.

Umbrales configurados: cobertura global ≥ 80%, por clase > 80%.

## Notificaciones WhatsApp — Mecanismo de reintento

Cuando la reserva se confirma exitosamente, el servicio intenta enviar una notificación WhatsApp vía `WhatsAppNotificacionCliente`:

1. Primer intento inmediato post-transacción.
2. Hasta `notificacion.whatsapp.reintentos.max` (default: 3) reintentos con backoff exponencial.
3. Si todos los reintentos fallan, `citaRepositorio.marcarNotificacionFallida()` marca la cita.
4. `ProgramadorReintentoNotificacion` revisa periódicamente (cada `notificacion.reintento.intervalo.ms`, default: 120s) las citas sin notificación y reintenta el envío.

## Prueba de carga

Requiere [k6](https://k6.io/) instalado y el servicio corriendo localmente:

```bash
k6 run load-test/reserva-cita.js
```

Umbrales: p95 < 500ms, tasa de errores < 1% bajo 50 usuarios concurrentes.


## Reflexión

### ¿Qué cambió en tu forma de "dar por terminado" el código cuando el veredicto lo decidió un gate determinista en vez de tu propio criterio?

Cambió principalmente mi definición de “terminado”. Antes podía considerar que el código estaba listo si compilaba, si las pruebas principales pasaban o si funcionalmente parecía resolver el problema. Con el gate determinista eso ya no fue suficiente. El trabajo solo se pudo dar por terminado cuando hubo evidencia verificable en los tres pilares: pruebas, seguridad y criterios del spec.

Esto me obligó a dejar de confiar solo en mi percepción o en la respuesta del modelo. Por ejemplo, el servicio podía parecer funcional, pero el gate no lo aprobó mientras existían criterios como RF-008 en estado desconocido o casos límite sin evidencia. El gate fue útil porque no aceptó explicaciones generales: exigió pruebas pasantes, cobertura sobre el umbral, resultados de seguridad y trazabilidad directa entre cada requisito y su evidencia.

Al final, “terminado” dejó de significar “creo que funciona” y pasó a significar “hay evidencia suficiente para demostrar que cumple la Definition of Done”.

### ¿Qué pilar te costó más dejar en verde —pruebas, seguridad o criterios—, y por qué?

El pilar que más costó dejar en verde fue criterios. Las pruebas también tuvieron trabajo porque inicialmente fallaban escenarios Cucumber, integración con TestContainers, concurrencia y cobertura; sin embargo, esos problemas eran más técnicos y se podían resolver ejecutando la suite, corrigiendo código y agregando pruebas.

Los criterios fueron más difíciles porque exigían interpretar correctamente el spec y no inventar evidencia. El caso más claro fue RF-008, relacionado con disponibilidad 24/7. Una prueba local no puede demostrar un SLA productivo real, entonces no era correcto marcarlo como cumplido solo porque la aplicación levantaba. Tuvimos que encontrar una forma honesta de evidenciarlo como disponibilidad técnica o readiness del servicio, mediante el health check de Actuator contra una base de datos real en TestContainers, y además documentar explícitamente que eso no equivale a demostrar disponibilidad 24/7 en producción.

También costó RF-009, porque no bastaba con decir que existía un índice único en base de datos. El criterio necesitaba una prueba real de concurrencia con dos hilos intentando reservar la misma franja. Ese proceso mostró que los criterios no se cumplen por intención, sino por evidencia trazable.

### ¿Para qué te serviría un gate de Definition of Done y el escaneo automático de seguridad vía MCP en tu equipo real?

Un gate de Definition of Done serviría para proteger la calidad antes de entregar una funcionalidad. En un equipo real, muchas veces se aprueban desarrollos porque “ya funcionan” o porque se resolvió el caso principal, pero quedan pendientes pruebas, casos borde, seguridad, documentación o trazabilidad con el requerimiento original. Un gate evita que eso dependa solo de criterio humano o presión del momento.

En proyectos de SEDEMI, un gate así podría aplicarse a automatizaciones, integraciones, aplicaciones internas, RPAs o sistemas de control documental. Antes de pasar a producción, el sistema debería comprobar automáticamente que las pruebas pasan, que la cobertura mínima se cumple, que los requisitos tienen evidencia, y que no existen secretos o vulnerabilidades críticas. Eso permitiría reducir errores en producción, mejorar la trazabilidad y hacer que la calidad sea parte del flujo, no una revisión manual al final.

El escaneo automático de seguridad vía MCP también sería valioso porque permite incorporar seguridad desde el proceso de desarrollo. Aunque en esta prueba hubo una desviación técnica con el MCP de Semgrep y se usó el CLI como evidencia sustituta, la idea es muy potente: que el agente de calidad pueda revisar el código, detectar secretos, configuraciones inseguras o vulnerabilidades, y bloquear una entrega si el riesgo es alto. En un entorno empresarial, esto ayuda a que la gobernanza no quede solo en políticas escritas, sino que se ejecute automáticamente cada vez que se intenta aprobar una entrega.
