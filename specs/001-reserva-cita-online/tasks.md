---
description: "Lista de tareas para la implementación de Reserva de Cita en Línea 24/7"
---

# Tareas: Reserva de Cita en Línea 24/7

**Entrada**: Documentos de diseño en `specs/001-reserva-cita-online/`

**Prerrequisitos**: plan.md ✅ | spec.md ✅ | research.md ✅ | data-model.md ✅ | contracts/ ✅

**Pruebas**: Requeridas por constitución (Principio II — BDD obligatorio en tres niveles).
Las pruebas se escriben ANTES de la implementación (ciclo Red-Green-Refactor).

**Organización**: Tareas agrupadas por historia de usuario para implementación y prueba
independiente. Paquete raíz: `com.intelligentidea.citasalud`.

## Formato: `[ID] [P?] [US?] Descripción`

- **[P]**: Se puede ejecutar en paralelo (archivos distintos, sin dependencias)
- **[US]**: Historia de usuario a la que pertenece (US1, US2)
- Rutas relativas a la raíz del repositorio

---

## Fase 1: Configuración (Infraestructura Compartida)

**Propósito**: Inicializar el proyecto Maven y la estructura de directorios base

- [X] T001 Crear `pom.xml` con dependencias: spring-boot-starter-web, spring-boot-starter-data-jpa, spring-boot-starter-validation, spring-retry, spring-boot-starter-aop (requerido por Spring Retry), postgresql, flyway-core, openapi-generator-maven-plugin 7.x, cucumber-spring, cucumber-java, cucumber-junit-platform-engine, junit-platform-suite, mockito-core, testcontainers, testcontainers-postgresql, wiremock-standalone, spring-boot-starter-test, jacoco-maven-plugin 0.8.x
- [X] T002 Crear estructura de directorios main: `src/main/java/com/intelligentidea/citasalud/{domain/model,domain/port,application/usecase,infrastructure/persistence/entity,infrastructure/client,infrastructure/config,interfaces/rest}` y `src/main/resources/{openapi,db/migration,db/data}`
- [X] T003 [P] Crear estructura de directorios test: `src/test/java/com/intelligentidea/citasalud/{unit/domain,unit/usecase,integration/persistence,integration/client,functional/steps}` y `src/test/resources/{features,db}`
- [X] T004 [P] Configurar plugin `openapi-generator-maven-plugin` en `pom.xml`: generador `spring`, `interfaceOnly=true`, `useSpringBoot3=true`, `apiPackage=com.intelligentidea.citasalud.interfaces.rest.api`, `modelPackage=com.intelligentidea.citasalud.interfaces.rest.dto`, `generateApiTests=false`, `generateModelTests=false`
- [X] T005 [P] Configurar plugin `jacoco-maven-plugin` en `pom.xml` con goal `check` en fase `verify`, umbrales `CLASS/COVEREDRATIO >= 0.80` y `INSTRUCTION/COVEREDRATIO >= 0.80`, y exclusiones: `interfaces/rest/dto/**`, `interfaces/rest/api/**`, `infrastructure/config/**`, `*Application*`, `infrastructure/persistence/entity/**`
- [X] T006 [P] Copiar contrato OpenAPI de `specs/001-reserva-cita-online/contracts/citas-api.yml` a `src/main/resources/openapi/citas-api.yml` (fuente de verdad del API; este archivo es el que consume openapi-generator)
- [X] T007 [P] Crear `src/main/java/com/intelligentidea/citasalud/CitasaludServiceApplication.java` con `@SpringBootApplication`
- [X] T008 Crear `src/main/resources/application.yml` con datasource PostgreSQL, `spring.jpa.hibernate.ddl-auto=validate`, Flyway habilitado con `locations=classpath:db/migration,classpath:db/data`, propiedades `notificacion.whatsapp.url`, `notificacion.whatsapp.reintentos.max=3`, `notificacion.whatsapp.reintento.espera.ms=10000`, y `notificacion.reintento.intervalo.ms=120000`
- [X] T009 Verificar que `mvn generate-sources` genera las interfaces REST desde `src/main/resources/openapi/citas-api.yml` sin errores (las interfaces aparecen en `target/generated-sources/openapi/`)

**Punto de control**: Proyecto compila, `mvn generate-sources` produce interfaces en `target/generated-sources/`

---

## Fase 2: Fundacional (Prerrequisitos Bloqueantes)

**Propósito**: Esquemas DDL, datos pre-cargados, modelos de dominio, puertos e infraestructura de pruebas que DEBEN existir antes de cualquier historia de usuario

**⚠️ CRÍTICO**: Ninguna historia de usuario puede comenzar hasta que esta fase esté completa

- [X] T010 Crear migración DDL `src/main/resources/db/migration/V1__crear_esquema_inicial.sql` con tablas `medicos`, `franjas_horarias`, `pacientes`, `citas`; constraint `ck_duracion_minima CHECK (fecha_hora_fin >= fecha_hora_inicio + INTERVAL '20 minutes')` (operador `>=` para permitir franjas de exactamente 20 minutos); índices `idx_franjas_medico_fecha` e `idx_citas_paciente`; índice único parcial `CREATE UNIQUE INDEX uq_franja_activa ON citas(franja_horaria_id) WHERE estado = 'CONFIRMADA'` (en lugar de UNIQUE plana, para permitir re-reserva tras cancelación); campo `version BIGINT` en cada tabla; consultar esquema completo en `specs/001-reserva-cita-online/data-model.md`
- [X] T011 [P] Crear datos pre-cargados `src/main/resources/db/data/R__datos_iniciales.sql` como migración repetible Flyway (prefijo `R__`) con INSERT de: al menos 3 médicos disponibles en línea con distintas especialidades y sus franjas horarias para los próximos 30 días (franjas de exactamente 20 minutos en horario 08:00–17:00 de lunes a viernes); estos datos están disponibles en todos los ambientes (dev, staging, prod)
- [X] T012 [P] Crear entidad de dominio `src/main/java/com/intelligentidea/citasalud/domain/model/Medico.java` con campos: `UUID id`, `String nombre`, `String especialidad`, `boolean disponibleEnLinea`; sin anotaciones JPA ni Spring
- [X] T013 [P] Crear enumeración `src/main/java/com/intelligentidea/citasalud/domain/model/EstadoFranja.java` (LIBRE, RESERVADA, BLOQUEADA) y entidad `src/main/java/com/intelligentidea/citasalud/domain/model/FranjaHoraria.java` con campos: `UUID id`, `UUID medicoId`, `LocalDateTime fechaHoraInicio`, `LocalDateTime fechaHoraFin`, `EstadoFranja estado`; método de dominio `boolean estaLibre()` y `void reservar()` que lanza `FranjaNoDisponibleException` si el estado no es LIBRE
- [X] T014 [P] Crear entidad de dominio `src/main/java/com/intelligentidea/citasalud/domain/model/Paciente.java` con campos: `UUID id`, `String nombre`, `String numeroWhatsApp` (puede ser null)
- [X] T015 [P] Crear enumeración `src/main/java/com/intelligentidea/citasalud/domain/model/EstadoCita.java` (CONFIRMADA, CANCELADA) y entidad `src/main/java/com/intelligentidea/citasalud/domain/model/Cita.java` con campos: `UUID id`, `UUID pacienteId`, `UUID medicoId`, `UUID franjaHorariaId`, `LocalDateTime fechaHoraInicio`, `LocalDateTime fechaHoraFin`, `EstadoCita estado`, `Instant fechaReserva`, `boolean notificacionWhatsAppEnviada`
- [X] T016 [P] Crear excepciones de dominio en `src/main/java/com/intelligentidea/citasalud/domain/model/`: `FranjaNoDisponibleException.java` (extiende RuntimeException, incluye `UUID franjaId`, `UUID medicoId` y `LocalDateTime fechaHoraFranjaSolicitada` — estos dos últimos campos son necesarios para que `ManejadorExcepcionesGlobal` consulte alternativas sin perder el contexto de la solicitud), `FranjaNoEncontradaException.java` (extiende RuntimeException, incluye `UUID franjaId` — lanzada cuando `buscarPorIdConBloqueo` no encuentra la franja; mapeada a HTTP 404), `MedicoNoEncontradoException.java` (incluye `UUID medicoId`), `CitaNoEncontradaException.java` (incluye `UUID citaId`), `PacienteNoEncontradoException.java` (incluye `UUID pacienteId`)
- [X] T017 [P] Crear puerto `src/main/java/com/intelligentidea/citasalud/domain/port/MedicoRepositorio.java` con métodos: `List<Medico> listarDisponibles(String especialidadFiltro)` y `Optional<Medico> buscarPorId(UUID id)`
- [X] T018 [P] Crear puerto `src/main/java/com/intelligentidea/citasalud/domain/port/FranjaHorariaRepositorio.java` con métodos: `List<FranjaHoraria> listarLibresPorMedicoYFechas(UUID medicoId, LocalDate desde, LocalDate hasta)` y `Optional<FranjaHoraria> buscarPorIdConBloqueo(UUID id)`; el segundo método implica bloqueo pesimista en la implementación
- [X] T019 [P] Crear puerto `src/main/java/com/intelligentidea/citasalud/domain/port/CitaRepositorio.java` con métodos: `Cita guardar(Cita cita)`, `Optional<Cita> buscarPorId(UUID id)`, `void marcarNotificacionFallida(UUID citaId)` (actualiza `notificacion_whatsapp_enviada = false`) y `List<Cita> buscarCitasSinNotificacion(int maxAntiguedadMinutos)` (para el scheduled retry job)
- [X] T020 [P] Crear puerto `src/main/java/com/intelligentidea/citasalud/domain/port/NotificacionServicio.java` con método: `void enviarConfirmacion(Cita cita, Paciente paciente)`; el puerto no debe declarar excepciones verificadas (el fallo de notificación no revierte la transacción)
- [X] T020b [P] Crear puerto `src/main/java/com/intelligentidea/citasalud/domain/port/PacienteRepositorio.java` con método: `Optional<Paciente> buscarPorId(UUID id)`; este puerto es invocado por `ReservarCitaUseCase` para obtener el objeto `Paciente` completo (incluido `numeroWhatsApp`) antes de llamar a `NotificacionServicio.enviarConfirmacion`
- [X] T021 [P] Crear entidades JPA en `src/main/java/com/intelligentidea/citasalud/infrastructure/persistence/entity/`: `MedicoEntidad.java`, `FranjaHorariaEntidad.java`, `PacienteEntidad.java`, `CitaEntidad.java` con anotaciones `@Entity`, `@Table(name="...")`, `@Id`, `@Column`, `@Version`, mapeo exacto a los nombres de columna del esquema en T010
- [X] T022 [P] Crear `src/main/java/com/intelligentidea/citasalud/infrastructure/config/ApplicationConfig.java` con `@Configuration`, `@EnableRetry` (habilita Spring Retry en toda la aplicación) y `@EnableScheduling` (habilita el scheduler de reintento de notificaciones), además de los `@Bean` que conectan implementaciones de infraestructura con sus puertos de dominio
- [X] T023 [P] Crear clase base de TestContainers `src/test/java/com/intelligentidea/citasalud/integration/TestContainersConfig.java` con `@Container` sobre `PostgreSQLContainer("postgres:15-alpine")` y `@DynamicPropertySource` que sobrescribe `spring.datasource.*` para pruebas de integración
- [X] T024 [P] Crear `src/test/resources/application-test.yml` con configuración para pruebas: `notificacion.whatsapp.url=http://localhost:${wiremock.server.port}`, `notificacion.whatsapp.reintentos.max=2` (reducido para pruebas más rápidas), y `spring.flyway.locations=classpath:db/migration,classpath:db/data,classpath:db` (incluye `src/test/resources/db/` para que Flyway aplique `R__datos_prueba.sql` en el contenedor de TestContainers)
- [X] T025 [P] Crear clase runner de Cucumber `src/test/java/com/intelligentidea/citasalud/functional/CucumberRunner.java` con `@Suite`, `@SelectClasspathResource("features")`, y `@ConfigurationParameters` con `cucumber.glue=com.intelligentidea.citasalud.functional.steps`

**Punto de control**: Fundación lista — dominio compila, puertos definidos (incluido PacienteRepositorio), esquema DDL y seed data creados, TestContainers y Cucumber configurados

---

## Fase 3: Historia de Usuario 1 - Reserva exitosa de cita disponible (Prioridad: P1) 🎯 MVP

**Objetivo**: El paciente consulta médicos disponibles, ve franjas libres, confirma reserva y recibe confirmación por WhatsApp (con reintento automático si falla).

**Prueba independiente**: `GET /api/v1/medicos` → `GET /api/v1/medicos/{id}/disponibilidad?fechaDesde=YYYY-MM-DD` → `POST /api/v1/citas` → respuesta HTTP 201 con `estado=CONFIRMADA`. La franja ya no aparece en consultas posteriores. `GET /api/v1/citas/{id}` retorna los detalles de la cita creada.

### ⚠️ Pruebas para US1 — ESCRIBIR PRIMERO, VERIFICAR QUE FALLAN antes de implementar

- [X] T026 [P] [US1] Crear escenarios Gherkin BDD en `src/test/resources/features/reserva-cita.feature` para US1 con etiquetas `@US1` `@P1`: escenario "Reserva exitosa de franja disponible" (AC1), escenario "Solo se muestran franjas LIBRE del médico al consultar disponibilidad" (AC2) y escenario "Franja confirmada ya no aparece disponible para otros pacientes" (AC3)
- [X] T027 [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/domain/FranjaHorariaTest.java`: verificar que `FranjaHoraria.reservar()` cambia estado de LIBRE a RESERVADA; verificar que lanza `FranjaNoDisponibleException` cuando el estado es RESERVADA o BLOQUEADA; usar `@DisplayName` con frases Dado/Cuando/Entonces
- [X] T028 [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/domain/CitaTest.java`: verificar construcción de `Cita` con estado CONFIRMADA y todos los campos obligatorios; verificar que `notificacionWhatsAppEnviada` inicia en `false`
- [X] T029 [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/usecase/ListarMedicosUseCaseTest.java`: mock de `MedicoRepositorio`; verificar que devuelve solo médicos con `disponibleEnLinea=true`; verificar filtro por especialidad cuando se proporciona
- [X] T030 [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/usecase/ConsultarDisponibilidadUseCaseTest.java`: mock de `FranjaHorariaRepositorio` y `MedicoRepositorio`; verificar que retorna franjas LIBRE del médico para el rango de fechas; verificar que lanza `MedicoNoEncontradoException` si el médico no existe
- [X] T031 [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/usecase/ReservarCitaUseCaseTest.java` con dos escenarios:
  - **Flujo exitoso**: mocks de `MedicoRepositorio`, `FranjaHorariaRepositorio`, `CitaRepositorio`, `PacienteRepositorio` y `NotificacionServicio`; verificar que franja pasa a RESERVADA, se crea `Cita` con estado CONFIRMADA, y se invoca `NotificacionServicio.enviarConfirmacion(cita, paciente)` con el `Paciente` recuperado
  - **Paciente no encontrado**: `PacienteRepositorio.buscarPorId` retorna `Optional.empty()` → `PacienteNoEncontradoException` lanzada, `CitaRepositorio.guardar` NO invocado, `NotificacionServicio` NO invocado
- [X] T031b [P] [US1] Crear prueba unitaria BDD `src/test/java/com/intelligentidea/citasalud/unit/usecase/ConsultarCitaUseCaseTest.java`: mock de `CitaRepositorio`; verificar que retorna la `Cita` cuando `buscarPorId` devuelve el objeto; verificar que lanza `CitaNoEncontradaException` cuando `buscarPorId` retorna `Optional.empty()`

### Implementación de Historia de Usuario 1

- [X] T032 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/application/usecase/ListarMedicosUseCase.java`: recibe filtro opcional de especialidad (String, puede ser null), delega en `MedicoRepositorio.listarDisponibles(filtro)`, retorna lista de `Medico`
- [X] T033 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/application/usecase/ConsultarDisponibilidadUseCase.java` con dos métodos públicos:
  - `consultarDisponibilidad(UUID medicoId, LocalDate fechaDesde, LocalDate fechaHasta)`: valida que el médico exista (lanza `MedicoNoEncontradoException` si no), obtiene franjas LIBRE vía `FranjaHorariaRepositorio.listarLibresPorMedicoYFechas`, retorna objeto con médico y lista de franjas — usado por `DisponibilidadController`
  - `buscarAlternativas(UUID medicoId, LocalDateTime fechaHoraSolicitada, int max)`: obtiene franjas LIBRE del médico en un rango de 24 horas centrado en `fechaHoraSolicitada` invocando `FranjaHorariaRepositorio.listarLibresPorMedicoYFechas(medicoId, fechaHoraSolicitada.toLocalDate(), fechaHoraSolicitada.plusDays(1).toLocalDate())`, ordena por proximidad temporal a `fechaHoraSolicitada`, retorna como máximo `max` franjas; si el médico no existe retorna lista vacía (no lanza excepción — es un método auxiliar de error handling)
- [X] T033b [US1] Implementar `src/main/java/com/intelligentidea/citasalud/application/usecase/ConsultarCitaUseCase.java`: recibe `UUID citaId`; delega en `CitaRepositorio.buscarPorId(citaId)`; lanza `CitaNoEncontradaException` si retorna `Optional.empty()`; retorna el objeto `Cita`
- [X] T034 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/application/usecase/ReservarCitaUseCase.java` con el siguiente flujo (`@Transactional` en pasos 1-5; paso 6 fuera de transacción):
  1. Recuperar paciente: `PacienteRepositorio.buscarPorId(pacienteId)` → lanza `PacienteNoEncontradoException` si `Optional.empty()`
  2. Obtener franja con bloqueo pesimista: `FranjaHorariaRepositorio.buscarPorIdConBloqueo(franjaId)` → lanza `FranjaNoEncontradaException(franjaId)` si `Optional.empty()`
  3. Invocar `franja.reservar()` → lanza `FranjaNoDisponibleException(franjaId, franja.getMedicoId(), franja.getFechaHoraInicio())` si el estado no es LIBRE
  4. Crear y persistir `Cita` vía `CitaRepositorio.guardar(cita)`
  5. Confirmar transacción
  6. Invocar `NotificacionServicio.enviarConfirmacion(cita, paciente)` — el fallo no revierte los pasos 1-5
- [X] T035 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/infrastructure/persistence/MedicoRepositorioJpa.java`: interfaz Spring Data JPA con `findByDisponibleEnLineaTrue()` y `findByDisponibleEnLineaTrueAndEspecialidadContainingIgnoreCase(String)`; clase adaptadora que implementa `MedicoRepositorio` con mapper `MedicoEntidad` ↔ `Medico`; añadir `@Bean` en `ApplicationConfig`
- [X] T036 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/infrastructure/persistence/FranjaHorariaRepositorioJpa.java`: interfaz Spring Data JPA con `@Query` para franjas LIBRE por médico y rango de fechas, y `findByIdWithLock` con `@Lock(LockModeType.PESSIMISTIC_WRITE)` y `@QueryHint(name="javax.persistence.lock.timeout", value="5000")`; adaptadora implementando `FranjaHorariaRepositorio` con mapper
- [X] T037 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/infrastructure/persistence/CitaRepositorioJpa.java`: interfaz Spring Data JPA heredando `JpaRepository<CitaEntidad, UUID>`; clase adaptadora implementando `CitaRepositorio` con mapper `CitaEntidad` ↔ `Cita`; incluir los cuatro métodos del puerto: `guardar`, `buscarPorId`, `marcarNotificacionFallida` y `buscarCitasSinNotificacion`; añadir `@Bean` en `ApplicationConfig`
- [X] T037b [US1] Implementar `src/main/java/com/intelligentidea/citasalud/infrastructure/persistence/PacienteRepositorioJpa.java`: interfaz Spring Data JPA heredando `JpaRepository<PacienteEntidad, UUID>`; clase adaptadora implementando `PacienteRepositorio` con mapper `PacienteEntidad` ↔ `Paciente`; añadir `@Bean` en `ApplicationConfig`
- [X] T038 [US1] Implementar `src/main/java/com/intelligentidea/citasalud/infrastructure/client/WhatsAppNotificacionCliente.java` implementando `NotificacionServicio`:
  - Usar `RestClient` para POST a `notificacion.whatsapp.url` con los detalles de la cita
  - Anotar el método con `@Retryable(retryFor = {RestClientException.class}, maxAttemptsExpression = "${notificacion.whatsapp.reintentos.max}", backoff = @Backoff(delayExpression = "${notificacion.whatsapp.reintento.espera.ms}", multiplier = 2.0))` para reintentos automáticos con backoff exponencial
  - Añadir método `@Recover` que recibe `RestClientException` e invoca `CitaRepositorio.marcarNotificacionFallida(cita.getId())` para que el scheduled retry job lo retome después
- [X] T038b [US1] Crear `src/main/java/com/intelligentidea/citasalud/infrastructure/client/ProgramadorReintentoNotificacion.java` con `@Component`; método `@Scheduled(fixedDelayString = "${notificacion.reintento.intervalo.ms:120000}")` que invoca `CitaRepositorio.buscarCitasSinNotificacion(maxAntiguedadMinutos=5)` y reintenta `NotificacionServicio.enviarConfirmacion` para cada cita pendiente; registrar resultado en log
- [X] T039 [US1] Implementar controlador `src/main/java/com/intelligentidea/citasalud/interfaces/rest/MedicosController.java`: implementa la interfaz generada por openapi-generator para `GET /medicos`; delega en `ListarMedicosUseCase`; mapea lista de `Medico` a lista de `MedicoResumenDto` generado
- [X] T040 [US1] Implementar controlador `src/main/java/com/intelligentidea/citasalud/interfaces/rest/DisponibilidadController.java`: implementa la interfaz generada para `GET /medicos/{medicoId}/disponibilidad`; delega en `ConsultarDisponibilidadUseCase`; mapea resultado a `DisponibilidadMedicoDto` generado
- [X] T041 [US1] Implementar controlador `src/main/java/com/intelligentidea/citasalud/interfaces/rest/CitasController.java` implementando las interfaces generadas para ambos endpoints:
  - `POST /citas`: delega en `ReservarCitaUseCase`; mapea `SolicitudReservaCitaDto` → parámetros del caso de uso → respuesta HTTP 201 con `CitaConfirmadaDto`
  - `GET /citas/{citaId}`: delega en `ConsultarCitaUseCase`; mapea `Cita` → `CitaConfirmadaDto`; respuesta HTTP 200
- [X] T042 [US1] Crear `src/main/java/com/intelligentidea/citasalud/interfaces/rest/ManejadorExcepcionesGlobal.java` con `@RestControllerAdvice`: mapear `MedicoNoEncontradoException` → HTTP 404 con `{codigo:"MEDICO_NO_ENCONTRADO"}`, `FranjaNoEncontradaException` → HTTP 404 con `{codigo:"FRANJA_NO_ENCONTRADA"}`, `CitaNoEncontradaException` → HTTP 404 con `{codigo:"CITA_NO_ENCONTRADA"}`, `PacienteNoEncontradoException` → HTTP 404 con `{codigo:"PACIENTE_NO_ENCONTRADO"}`, `FranjaNoDisponibleException` → HTTP 409 con `ErrorFranjaNoDisponibleDto{codigo:"FRANJA_NO_DISPONIBLE", alternativasDisponibles: lista de hasta 3 FranjaHorariaDisponibleDto}` — las alternativas se obtienen invocando `ConsultarDisponibilidadUseCase.buscarAlternativas(ex.getMedicoId(), ex.getFechaHoraFranjaSolicitada(), 3)`; si la consulta falla o retorna vacío el campo es lista vacía (no se propaga error), `MethodArgumentNotValidException` → HTTP 400 con `{codigo:"PARAMETROS_INVALIDOS"}`
- [X] T043 [US1] Crear prueba de integración BDD `src/test/java/com/intelligentidea/citasalud/integration/persistence/MedicoRepositorioJpaTest.java` con TestContainers (extiende `TestContainersConfig`): dado que existen médicos pre-cargados por `R__datos_iniciales.sql`, cuando se invoca `listarDisponibles`, entonces retorna solo médicos con `disponibleEnLinea=true`; verificar filtro por especialidad
- [X] T044 [US1] Crear prueba de integración BDD `src/test/java/com/intelligentidea/citasalud/integration/persistence/FranjaHorariaRepositorioJpaTest.java` con TestContainers: verificar que `listarLibresPorMedicoYFechas` filtra correctamente usando datos de `R__datos_iniciales.sql`; verificar que `buscarPorIdConBloqueo` retorna la franja
- [X] T045 [US1] Crear prueba de integración BDD `src/test/java/com/intelligentidea/citasalud/integration/persistence/CitaRepositorioJpaTest.java` con TestContainers: verificar persistencia de `Cita`; verificar que el índice único parcial `uq_franja_activa` rechaza dos citas `CONFIRMADA` para la misma franja; verificar que `buscarPorId` retorna la cita; verificar que `marcarNotificacionFallida` actualiza el campo; usar datos de `src/test/resources/db/R__datos_prueba.sql`
- [X] T046 [US1] Crear prueba de integración BDD `src/test/java/com/intelligentidea/citasalud/integration/client/WhatsAppNotificacionClienteTest.java` con WireMock:
  - Verificar que el cliente realiza POST con el cuerpo correcto al endpoint configurado
  - Verificar que ante N respuestas HTTP 500 consecutivas se realizan exactamente `maxAttempts` reintentos (WireMock registra el número de invocaciones)
  - Verificar que tras agotar los reintentos se invoca `CitaRepositorio.marcarNotificacionFallida`
  - Verificar que un HTTP 200 en el segundo intento resulta en éxito sin propagar excepción
- [X] T047 [US1] Crear step definitions `src/test/java/com/intelligentidea/citasalud/functional/steps/ReservaCitaExitosaSteps.java` para los escenarios `@US1` de `reserva-cita.feature` usando RestAssured + `@SpringBootTest(webEnvironment=RANDOM_PORT)` + TestContainers
- [X] T048 [US1] Crear `src/test/resources/db/R__datos_prueba.sql` (prefijo `R__` obligatorio para que Flyway lo procese en TestContainers) con INSERT de: paciente con número WhatsApp válido (`+573001234567`), paciente sin número WhatsApp (campo null), una franja pre-reservada (estado `RESERVADA`) para escenarios de conflicto (US2 AC1/AC2), y al menos 2 franjas adicionales en estado `LIBRE` del mismo médico que la franja pre-reservada (necesarias para que el escenario de alternativas US2 AC3 retorne datos no vacíos)

**Punto de control**: `mvn test -Dgroups=US1` debe pasar completamente. US1 es funcional y verificable de forma independiente. `GET /api/v1/citas/{id}` retorna la cita recién creada.

---

## Fase 4: Historia de Usuario 2 - Gestión de franja ocupada (Prioridad: P2)

**Objetivo**: El sistema rechaza con HTTP 409 la reserva de una franja ya ocupada; bajo concurrencia simultánea solo un paciente logra reservar la franja.

**Prueba independiente**: Segundo `POST /api/v1/citas` con la misma `franjaHorariaId` ya reservada retorna HTTP 409 con `codigo=FRANJA_NO_DISPONIBLE`. Dos threads concurrentes sobre la misma franja resultan en exactamente un 201 y un 409.

### ⚠️ Pruebas para US2 — ESCRIBIR PRIMERO, VERIFICAR QUE FALLAN antes de implementar

- [X] T049 [P] [US2] Añadir escenarios Gherkin en `src/test/resources/features/reserva-cita.feature` con etiquetas `@US2` `@P2`: escenario "Intento de reservar franja ocupada retorna HTTP 409", escenario "Concurrencia: solo un paciente reserva la franja simultáneamente", y escenario "Respuesta 409 incluye hasta 3 franjas alternativas del mismo médico" (AC3 de US2: dado que la franja está ocupada y existen franjas libres del mismo médico, cuando se intenta reservar la franja ocupada, entonces el campo `alternativasDisponibles` del cuerpo 409 contiene entre 1 y 3 elementos con `id`, `fechaHoraInicio` y `fechaHoraFin`)
- [X] T050 [P] [US2] Ampliar `src/test/java/com/intelligentidea/citasalud/unit/usecase/ReservarCitaUseCaseTest.java` con dos escenarios:
  - **Conflicto de franja**: dado franja con estado RESERVADA, cuando se invoca `ReservarCitaUseCase`, entonces lanza `FranjaNoDisponibleException` con `medicoId` y `fechaHoraFranjaSolicitada` poblados, y `CitaRepositorio.guardar` NO es invocado
  - **Alternativas disponibles**: dado que `ManejadorExcepcionesGlobal` captura `FranjaNoDisponibleException`, mock de `ConsultarDisponibilidadUseCase.buscarAlternativas` retorna 2 franjas; verificar que el cuerpo del HTTP 409 contiene `alternativasDisponibles` con exactamente 2 elementos
- [X] T051 [P] [US2] Crear prueba de integración BDD `src/test/java/com/intelligentidea/citasalud/integration/persistence/ReservaCitaConcurrenciaTest.java` con TestContainers: lanzar dos threads que invoquen `ReservarCitaUseCase` con la misma franja simultáneamente; verificar que exactamente uno persiste la `Cita` y el otro recibe `FranjaNoDisponibleException`

### Implementación de Historia de Usuario 2

- [X] T052 [US2] Verificar que `ReservarCitaUseCase` (T034) ya delega en `FranjaHoraria.reservar()` que lanza `FranjaNoDisponibleException`; si el timeout del bloqueo pesimista requiere ajuste, configurarlo mediante el `@QueryHint` de T036; no se requiere nuevo código de caso de uso
- [X] T053 [US2] Verificar en prueba funcional `src/test/java/com/intelligentidea/citasalud/functional/steps/FranjaOcupadaSteps.java` que la respuesta HTTP 409 contiene el schema `ErrorFranjaNoDisponible` del contrato: `codigo="FRANJA_NO_DISPONIBLE"`, `mensaje` no vacío, y `alternativasDisponibles` como array (puede ser vacío); para el escenario AC3 verificar que el array contiene entre 1 y 3 elementos con `id`, `fechaHoraInicio` y `fechaHoraFin` cada uno; los datos de prueba en `R__datos_prueba.sql` (T048) deben incluir al menos 1 franja LIBRE adicional del mismo médico para que AC3 no retorne lista vacía
- [X] T054 [US2] Crear step definitions `src/test/java/com/intelligentidea/citasalud/functional/steps/FranjaOcupadaSteps.java` para los escenarios `@US2` de `reserva-cita.feature`
- [X] T055 [US2] Verificar que `src/test/resources/db/R__datos_prueba.sql` (T048) ya incluye la franja pre-reservada necesaria para los escenarios BDD de US2; completar con datos adicionales si es necesario

**Punto de control**: `mvn test -Dgroups="US1 | US2"` debe pasar completamente.

---

## Fase 5: Pulido y Aspectos Transversales

**Propósito**: Verificación final de calidad y documentación

- [X] T056 [P] Ejecutar `mvn verify` completo y confirmar que todos los tests pasan y los umbrales JaCoCo (≥ 80% global, > 80% por clase) se cumplen; revisar informe de cobertura en `target/site/jacoco/index.html` y corregir clases con cobertura insuficiente
- [X] T057 [P] Verificar que las exclusiones de JaCoCo en `pom.xml` (T005) excluyen correctamente el código generado por openapi-generator (`interfaces/rest/dto/**`, `interfaces/rest/api/**`) y las entidades JPA; ajustar patrones si el informe incluye clases generadas
- [X] T058 [P] Revisar que `R__datos_iniciales.sql` (T011) inserta datos suficientes para que las pruebas de integración que dependen del seed data pasen sin datos adicionales; completar con médicos o franjas faltantes si es necesario
- [X] T059 Actualizar `README.md` con: prerrequisitos (Java 21, Maven 3.9, Docker), estructura `src/main/resources/db/` (migration + data), comandos de ejecución (`mvn spring-boot:run`, `mvn verify`), referencia al contrato OpenAPI en `src/main/resources/openapi/citas-api.yml`, ubicación del informe JaCoCo, y explicación del mecanismo de reintento de notificaciones WhatsApp
- [X] T060 [P] Crear pipeline CI/CD `.github/workflows/ci.yml` con GitHub Actions: desencadenado en `push` a cualquier rama y `pull_request` a `main`; steps: `actions/checkout@v4`, `actions/setup-java@v4` (Java 21, distribution `temurin`), cache de repositorio Maven (`~/.m2`), `mvn verify` (compila, ejecuta tests, valida JaCoCo); publicar informe de cobertura JaCoCo como artefacto del workflow usando `actions/upload-artifact@v4` apuntando a `target/site/jacoco/` con nombre `jacoco-report`; el build falla si `mvn verify` retorna código de salida distinto de cero
- [X] T061 [P] Añadir dependencia `spring-boot-starter-actuator` en `pom.xml`; en `src/main/resources/application.yml` habilitar solo el endpoint de salud: `management.endpoints.web.exposure.include=health` y `management.endpoint.health.show-details=when-authorized`; verificar que `GET /actuator/health` retorna HTTP 200 con `{"status":"UP"}` cuando el servicio está operativo y la conexión a la base de datos es exitosa; añadir prueba de integración en `src/test/java/com/intelligentidea/citasalud/integration/ActuatorHealthTest.java` con `@SpringBootTest` + TestContainers
- [X] T062 [P] Crear script de prueba de carga `load-test/reserva-cita.yml` (k6) o `load-test/ReservaCitaSimulation.scala` (Gatling) que verifique CE-006: envía `POST /api/v1/citas` con 50 usuarios virtuales durante 60 segundos; criterios de corte (`thresholds`): `http_req_duration p(95) < 500` y tasa de errores `< 1%`; documentar en `quickstart.md` cómo ejecutar la prueba (`k6 run load-test/reserva-cita.yml` o `mvn gatling:test`); la prueba se ejecuta manualmente sobre el servicio levantado localmente, NO como parte del pipeline CI (Docker requerido para el servidor)

---

## Dependencias y Orden de Ejecución

### Dependencias entre Fases

- **Fase 1 (Configuración)**: Sin dependencias — puede comenzar inmediatamente
- **Fase 2 (Fundacional)**: Depende de Fase 1 completa — BLOQUEA todas las historias
- **US1 (Fase 3)**: Depende de Fase 2 completa; sin dependencia de US2
- **US2 (Fase 4)**: Depende de Fase 2 completa; reutiliza T034, T042 de US1
- **Pulido (Fase 5)**: Depende de US1 y US2 completas

### Dependencias dentro de Historia de Usuario 1

```
T026–T031b (pruebas — deben FALLAR primero)
    ↓
T032–T034 (casos de uso — hacen pasar T029–T031b)
T033b (ConsultarCitaUseCase — hace pasar T031b)
    ↓
T035–T038b (adaptadores JPA, cliente WhatsApp, scheduled job)
    ↓
T039–T042 (controladores y exception handler)
    ↓
T043–T048 (pruebas de integración, step definitions, datos de prueba)
```

### Dependencias dentro de Historia de Usuario 2

```
T049–T051 (pruebas — deben FALLAR primero)
    ↓
T052–T053 (verificación de T034 y T042 existentes)
    ↓
T054–T055 (step definitions y verificación de datos)
```

### Oportunidades de Paralelización

- **Fase 1**: T003–T009 en paralelo después de T001–T002
- **Fase 2**: T011–T025 en paralelo después de T010 (DDL debe existir primero)
- **Fase 3 Pruebas**: T026–T031b todos en paralelo
- **Fase 3 Implementación**: T035–T038b en paralelo después de T032–T034
- **Fase 4 Pruebas**: T049–T051 en paralelo

---

## Ejemplos de Ejecución en Paralelo

### Historia de Usuario 1 — Pruebas unitarias (lanzar juntas)

```bash
# Todos los archivos son independientes — ejecutar en paralelo:
# FranjaHorariaTest, CitaTest, ListarMedicosUseCaseTest,
# ConsultarDisponibilidadUseCaseTest, ReservarCitaUseCaseTest, ConsultarCitaUseCaseTest
mvn test -Dtest="*Test" -Dgroups=US1
```

### Historia de Usuario 1 — Adaptadores JPA (implementar en paralelo)

```bash
# Archivos distintos, sin dependencias cruzadas:
# MedicoRepositorioJpa, FranjaHorariaRepositorioJpa,
# CitaRepositorioJpa, PacienteRepositorioJpa, WhatsAppNotificacionCliente
```

---

## Estrategia de Implementación

### MVP Primero (Solo Historia de Usuario 1)

1. Completar Fase 1: Configuración (incluye `spring-retry` en T001)
2. Completar Fase 2: Fundacional (incluye `PacienteRepositorio` en T020b, seed data en T011)
3. Escribir pruebas US1 (T026–T031b) → verificar que FALLAN (Red)
4. Implementar US1 (T032–T048) → pruebas pasan (Green)
5. **PARAR Y VALIDAR**: `mvn test -Dgroups=US1` — todos verdes
6. Demo: `mvn spring-boot:run` + curl del flujo completo (ver `quickstart.md`)
7. `mvn verify` → confirmar cobertura JaCoCo

### Entrega Incremental

1. Fase 1 + Fase 2 → Fundación + seed data listos
2. US1 → pruebas primero → implementar → MVP funcional (incluye `GET /citas/{id}` y retry WhatsApp)
3. US2 → pruebas primero → implementar → manejo de concurrencia
4. Fase 5 → Pulido → `mvn verify` final con cobertura ≥ 80%

---

## Notas

- `[P]` = archivos distintos, sin dependencias — pueden ejecutarse en paralelo
- `[US]` mapea la tarea a la historia de usuario para trazabilidad
- Las pruebas BDD DEBEN escribirse y FALLAR antes de la implementación (Principio II de la constitución)
- El código generado por openapi-generator reside en `target/` — NO commitearlo
- `R__datos_iniciales.sql` usa prefijo Flyway repetible: se re-aplica si su contenido cambia
- `src/test/resources/db/R__datos_prueba.sql` es SOLO para tests; no se aplica en producción
- `@EnableRetry` en `ApplicationConfig` activa Spring Retry globalmente; `@EnableScheduling` activa `ProgramadorReintentoNotificacion` para reintentos diferidos de notificaciones WhatsApp
- El índice único parcial `uq_franja_activa WHERE estado = 'CONFIRMADA'` permite re-reservar franjas de citas canceladas en historias futuras sin cambio de esquema
- Ejecutar `mvn verify` tras cada historia para validar cobertura acumulada
