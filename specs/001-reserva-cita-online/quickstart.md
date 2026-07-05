# Guía de Validación: Reserva de Cita en Línea 24/7

**Fecha**: 2026-06-29
**Funcionalidad**: US-01 · Reserva de cita en línea 24/7

Esta guía describe cómo verificar que la funcionalidad funciona de extremo a extremo
una vez implementada. No incluye código de implementación; para eso consultar `tasks.md`.

## Prerrequisitos

- Java 21 instalado (`java -version`)
- Maven 3.9.x instalado (`mvn -version`)
- Docker Desktop en ejecución (requerido por TestContainers para pruebas de integración)
- Variables de entorno configuradas (ver `src/main/resources/application.yml`)

## Ejecución de Pruebas

### Todas las pruebas (unidad + integración + funcionales + cobertura)

```bash
mvn verify
```

Al finalizar, Maven:
1. Genera las interfaces REST desde el contrato OpenAPI.
2. Compila el proyecto.
3. Ejecuta todas las pruebas (Cucumber + JUnit 5).
4. Valida umbrales de cobertura JaCoCo (falla el build si cobertura < 80%).
5. Genera el informe HTML de cobertura en `target/site/jacoco/index.html`.

### Solo pruebas unitarias (rápidas, sin Docker)

```bash
mvn test -Dgroups=unitaria
```

### Solo pruebas de integración (requiere Docker)

```bash
mvn verify -Dgroups=integracion
```

### Solo pruebas funcionales E2E (requiere Docker + servidor levantado)

```bash
mvn verify -Dgroups=funcional
```

### Ver informe de cobertura

```bash
# Abrir en el navegador tras ejecutar mvn verify
open target/site/jacoco/index.html      # macOS
start target/site/jacoco/index.html     # Windows
xdg-open target/site/jacoco/index.html # Linux
```

---

## Validación Manual del Flujo Principal (US-01, Historia P1)

Una vez levantado el servicio con `mvn spring-boot:run`, ejecutar los siguientes
pasos para validar el escenario BDD principal.

### Paso 1: Consultar médicos disponibles

```bash
curl -X GET "http://localhost:8080/api/v1/medicos" \
  -H "Accept: application/json"
```

**Resultado esperado** (HTTP 200):
```json
[
  {
    "id": "<uuid-medico>",
    "nombre": "Dra. Ana García López",
    "especialidad": "Medicina General"
  }
]
```

### Paso 2: Consultar disponibilidad del médico

```bash
curl -X GET "http://localhost:8080/api/v1/medicos/<uuid-medico>/disponibilidad?fechaDesde=2026-07-15" \
  -H "Accept: application/json"
```

**Resultado esperado** (HTTP 200):
```json
{
  "medicoId": "<uuid-medico>",
  "nombreMedico": "Dra. Ana García López",
  "franjas": [
    {
      "id": "<uuid-franja>",
      "fechaHoraInicio": "2026-07-15T09:00:00",
      "fechaHoraFin": "2026-07-15T09:20:00"
    }
  ]
}
```

### Paso 3: Reservar una cita

```bash
curl -X POST "http://localhost:8080/api/v1/citas" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "pacienteId": "<uuid-paciente>",
    "medicoId": "<uuid-medico>",
    "franjaHorariaId": "<uuid-franja>"
  }'
```

**Resultado esperado** (HTTP 201):
```json
{
  "id": "<uuid-cita>",
  "estado": "CONFIRMADA",
  "notificacionWhatsAppEnviada": true,
  "fechaHoraInicio": "2026-07-15T09:00:00",
  "fechaHoraFin": "2026-07-15T09:20:00"
}
```

### Paso 4: Verificar que la franja ya no aparece disponible

Repetir el Paso 2 con la misma fecha — la franja reservada NO debe aparecer en la respuesta.

---

## Validación del Escenario de Franja Ocupada (US-01, Historia P2)

### Intento de reservar la misma franja dos veces

```bash
# Segunda solicitud con el mismo uuid-franja ya reservado
curl -X POST "http://localhost:8080/api/v1/citas" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d '{
    "pacienteId": "<uuid-paciente-2>",
    "medicoId": "<uuid-medico>",
    "franjaHorariaId": "<uuid-franja>"
  }'
```

**Resultado esperado** (HTTP 409):
```json
{
  "codigo": "FRANJA_NO_DISPONIBLE",
  "mensaje": "La franja horaria seleccionada ya no está disponible. Por favor, elija otra franja."
}
```

---

## Escenarios BDD Automatizados

Los escenarios Gherkin en `src/test/resources/features/reserva-cita.feature` deben
cubrir y pasar los siguientes casos:

| Escenario | Etiqueta | Tipo de prueba |
|-----------|----------|----------------|
| Reserva exitosa de franja disponible | `@P1` `@funcional` | Funcional E2E |
| Franja reservada no aparece en disponibilidad | `@P1` `@integracion` | Integración |
| Intento de reservar franja ocupada retorna 409 | `@P2` `@funcional` | Funcional E2E |
| Concurrencia: solo un paciente reserva la franja | `@P2` `@integracion` | Integración |
| Notificación WhatsApp enviada tras confirmación | `@P1` `@integracion` | Integración |
| Médico sin disponible_en_linea no aparece en lista | `@unitaria` | Unitario |
| Franja con duración menor a 20 min es rechazada | `@unitaria` | Unitario |

---

## Referencia de Artefactos

| Artefacto | Ruta |
|-----------|------|
| Contrato OpenAPI | `specs/001-reserva-cita-online/contracts/citas-api.yml` |
| Modelo de datos | `specs/001-reserva-cita-online/data-model.md` |
| Escenarios Gherkin | `src/test/resources/features/reserva-cita.feature` |
| Informe de cobertura | `target/site/jacoco/index.html` (generado por `mvn verify`) |
