# RF-008 — Disponibilidad 24/7

**Requisito (spec.md):** "El sistema DEBE estar disponible para recibir reservas las 24 horas
del día, los 7 días de la semana."

**Criterio de éxito relacionado (spec.md):** CE-004 — "El sistema está disponible para recibir
reservas el 100% de las horas del día (24/7), con una disponibilidad objetivo de 99.9%."

## Evidencia en este repositorio

`src/test/java/org/ups/citasalud/integration/ActuatorHealthTest.java`,
método `rf008_healthEndpoint_respondeUp_conBaseDeDatosOperativa`.

## Qué se verifica

- La aplicación arranca por completo con su configuración real (perfil `test`), incluyendo
  Flyway y el contexto de Spring Boot completo (no un slice ni un mock).
- Se conecta a una base de datos PostgreSQL real, levantada con TestContainers (no un stub
  de datasource).
- El endpoint `GET /actuator/health` responde `200 OK`.
- El indicador de salud global (`status`) reporta `UP`.
- El indicador de salud del componente `db` (dependencia crítica del servicio) también
  reporta `UP` — es decir, no solo que el proceso Java está vivo, sino que el servicio está
  en condiciones reales de atender una reserva.

Esto es una prueba de **disponibilidad técnica / readiness**: confirma que, en el momento en
que corre la suite, el servicio y su dependencia crítica están operativos y listos para
recibir tráfico.

## Qué NO se verifica

- **Uptime real en producción.** Esta prueba corre una vez, en un entorno de CI/local, y no
  mide disponibilidad a lo largo del tiempo.
- **El objetivo de 99.9% de CE-004.** Un porcentaje de disponibilidad es una métrica que se
  mide en producción sobre una ventana de tiempo (mensual, anual), no algo que una suite de
  pruebas pueda demostrar en una sola ejecución.
- **Ausencia de ventanas de mantenimiento, caídas de infraestructura, o incidentes de red**
  entre el cliente y el servicio.
- **Comportamiento bajo carga sostenida** (para eso existe el criterio de rendimiento CE-006,
  cubierto por separado en `load-test/reserva-cita.js`, no por esta prueba).
- **Recuperación automática ante fallos** (failover de base de datos, reinicio de pods,
  balanceo entre instancias) — eso depende de la infraestructura de despliegue, no del código
  de este repositorio.

## Por qué esto no demuestra un SLA 24/7 real

Un SLA de disponibilidad es una propiedad *operacional*, observada en producción a lo largo
del tiempo, no una propiedad que se pueda demostrar ejecutando una suite de pruebas una vez.
Esta prueba responde a una pregunta distinta pero necesaria: *"¿el servicio, tal como está
construido, expone un mecanismo verificable de que está listo para recibir tráfico, y ese
mecanismo funciona correctamente contra sus dependencias reales?"* Eso es una condición
necesaria (sin un health check confiable no se puede automatizar ningún tipo de alta
disponibilidad), pero no es suficiente para afirmar 24/7 real.

## Qué evidencia adicional se requeriría en producción

- **Monitoreo externo / uptime checks**: un servicio de terceros (o interno) que haga ping
  periódico a `/actuator/health` desde fuera de la red del servicio y registre el porcentaje
  de respuestas exitosas a lo largo del tiempo (esto es lo que realmente mide un SLA).
- **Alertas** ante caídas del health check, con on-call y tiempos de respuesta definidos.
- **Múltiples réplicas + balanceo de carga**, para que la caída de una instancia no
  interrumpa el servicio.
- **Despliegue sin downtime** (rolling updates / blue-green), para que las actualizaciones no
  cuenten como indisponibilidad.
- **Runbooks de recuperación ante desastres** para la base de datos (réplicas, backups,
  failover automático).
- **Dashboards históricos** de disponibilidad (p.ej. Grafana/Datadog) que permitan calcular
  el porcentaje real de CE-004 sobre ventanas mensuales.

Ninguno de estos puntos es responsabilidad del código de `citasalud-service`; son
responsabilidad de la infraestructura y operación del servicio en producción.
