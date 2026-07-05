# Plan de Implementación: Reserva de Cita en Línea 24/7

**Rama**: `001-reserva-cita-online` | **Fecha**: 2026-06-29 | **Spec**: [spec.md](spec.md)

**Entrada**: Especificación de funcionalidad en `specs/001-reserva-cita-online/spec.md`

## Resumen

Implementar el caso de uso de reserva de cita médica en línea disponible 24/7 sobre la
arquitectura citasalud-service. El paciente selecciona médico, fecha y franja horaria
disponible; el sistema registra la cita con exclusión mutua y envía confirmación por
WhatsApp. Se implementa siguiendo Clean Architecture (Robert Martin), con contrato
OpenAPI como fuente de verdad, pruebas BDD (Cucumber + JUnit 5) y cobertura JaCoCo ≥ 80%.

## Contexto Técnico

**Lenguaje/Versión**: Java 21 (LTS)

**Dependencias primarias**:
- Spring Boot 3.3.x (web, data-jpa, validation)
- openapi-generator-maven-plugin 7.x (generación de interfaces REST)
- Cucumber 7.x + JUnit 5 (pruebas BDD — unitarias, integración, funcionales)
- Mockito 5.x (dobles de prueba en pruebas unitarias)
- TestContainers 1.19.x (base de datos real en integración)
- JaCoCo Maven Plugin 0.8.x (cobertura de código)
- Spring Boot Starter Test (soporte de pruebas)

**Almacenamiento**: PostgreSQL 15 (base de datos relacional para citas, médicos, pacientes, franjas)

**Pruebas**: JUnit 5 + Cucumber (BDD) + Mockito + TestContainers

**Plataforma objetivo**: Servidor Linux (microservicio REST desplegable en contenedor Docker)

**Tipo de proyecto**: web-service (API REST)

**Metas de rendimiento**:
- El paciente completa la reserva en menos de 5 minutos (flujo de usuario)
- Tiempo de respuesta del endpoint de reserva < 500ms p95 bajo carga normal

**Restricciones**:
- Disponibilidad 24/7 — el servicio no tiene ventanas de mantenimiento programadas
- Cobertura de código por clase > 80% y cobertura global ≥ 80% (validada por JaCoCo)
- El código generado por openapi-generator NO se commitea; se regenera en cada build

**Escala/Alcance**: Servicio single-tenant inicial; soporta múltiples pacientes concurrentes
con control de concurrencia optimista sobre las franjas horarias.

## Verificación de Constitución

*COMPUERTA: Debe pasar antes de la Fase 0. Reverificación tras el diseño de Fase 1.*

| # | Principio | Estado | Evidencia |
|---|-----------|--------|-----------|
| I | Arquitectura Limpia | ✅ CUMPLE | Capas domain / application / infrastructure / interfaces. Dominio sin dependencias de Spring/JPA |
| II | Pruebas BDD | ✅ CUMPLE | Cucumber + JUnit 5; escenarios Dado/Cuando/Entonces en `features/reserva-cita.feature` |
| III | SOLID + YAGNI + DRY | ✅ CUMPLE | Un caso de uso por clase; interfaces de repositorio en domain.port; sin abstracciones especulativas |
| IV | API First + OpenAPI | ✅ CUMPLE | Contrato en `src/main/resources/openapi/citas-api.yml`; interfaces generadas por openapi-generator |
| V | Métricas JaCoCo | ✅ CUMPLE | Plugin JaCoCo configurado; build falla si cobertura < 80% global o < 80% por clase |

**Compuerta: APROBADA** — sin violaciones. No se requiere seguimiento de complejidad.

## Estructura del Proyecto

### Documentación (esta funcionalidad)

```text
specs/001-reserva-cita-online/
├── plan.md              # Este archivo
├── research.md          # Decisiones tecnológicas (Fase 0)
├── data-model.md        # Modelo de datos (Fase 1)
├── quickstart.md        # Guía de validación (Fase 1)
├── contracts/
│   └── citas-api.yml    # Contrato OpenAPI 3.0 (Fase 1)
├── checklists/
│   └── requirements.md  # Checklist de calidad de especificación
└── tasks.md             # Tareas (generado por /speckit-tasks — NO por /speckit-plan)
```

### Código Fuente (raíz del repositorio)

```text
src/
├── main/
│   ├── java/com/intelligentidea/citasalud/
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   ├── Cita.java
│   │   │   │   ├── EstadoCita.java
│   │   │   │   ├── FranjaHoraria.java
│   │   │   │   ├── Medico.java
│   │   │   │   └── Paciente.java
│   │   │   └── port/
│   │   │       ├── CitaRepositorio.java
│   │   │       ├── FranjaHorariaRepositorio.java
│   │   │       ├── MedicoRepositorio.java
│   │   │       ├── NotificacionServicio.java
│   │   │       └── PacienteRepositorio.java
│   │   ├── application/
│   │   │   └── usecase/
│   │   │       ├── ConsultarCitaUseCase.java
│   │   │       ├── ConsultarDisponibilidadUseCase.java
│   │   │       ├── ListarMedicosUseCase.java
│   │   │       └── ReservarCitaUseCase.java
│   │   ├── infrastructure/
│   │   │   ├── client/
│   │   │   │   ├── ProgramadorReintentoNotificacion.java
│   │   │   │   └── WhatsAppNotificacionCliente.java
│   │   │   ├── config/
│   │   │   │   └── ApplicationConfig.java
│   │   │   └── persistence/
│   │   │       ├── CitaRepositorioJpa.java
│   │   │       ├── FranjaHorariaRepositorioJpa.java
│   │   │       ├── MedicoRepositorioJpa.java
│   │   │       ├── PacienteRepositorioJpa.java
│   │   │       └── entity/
│   │   │           ├── CitaEntidad.java
│   │   │           ├── FranjaHorariaEntidad.java
│   │   │           ├── MedicoEntidad.java
│   │   │           └── PacienteEntidad.java
│   │   └── interfaces/
│   │       └── rest/
│   │           └── (generado por openapi-generator — NO editar manualmente)
│   └── resources/
│       ├── application.yml
│       ├── db/
│       │   ├── migration/                        # Migraciones Flyway (esquemas DDL versionados)
│       │   │   └── V1__crear_esquema_inicial.sql # Crea tablas: medicos, franjas_horarias, pacientes, citas
│       │   └── data/                             # Datos pre-cargados (seed data — carga inicial)
│       │       └── R__datos_iniciales.sql        # Migración repetible Flyway: médicos y franjas base
│       └── openapi/
│           └── citas-api.yml                     # Fuente de verdad OpenAPI
└── test/
    ├── java/com/intelligentidea/citasalud/
    │   ├── unit/
    │   │   ├── domain/            # Pruebas unitarias BDD de entidades y lógica de dominio
    │   │   └── usecase/           # Pruebas unitarias BDD de casos de uso (con mocks)
    │   ├── integration/
    │   │   ├── persistence/       # Pruebas de integración BDD con TestContainers
    │   │   └── client/            # Pruebas de integración BDD del cliente WhatsApp (WireMock)
    │   └── functional/
    │       └── steps/             # Step definitions de Cucumber para pruebas funcionales E2E
    └── resources/
        ├── application-test.yml              # Configuración específica para pruebas (WireMock URL, TestContainers)
        ├── db/
        │   └── R__datos_prueba.sql           # Datos de prueba para integración y funcionales (prefijo R__ requerido por Flyway)
        └── features/
            └── reserva-cita.feature          # Escenarios Gherkin BDD (US1 + US2)
```

**Decisión de estructura**: Proyecto único (servicio Spring Boot) con arquitectura de paquetes
que refleja las capas de Clean Architecture: `domain`, `application`, `infrastructure`, `interfaces`.

## Seguimiento de Complejidad

> No aplica — la verificación de constitución no encontró violaciones.
