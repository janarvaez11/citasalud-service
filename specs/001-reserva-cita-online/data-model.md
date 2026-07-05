# Modelo de Datos: Reserva de Cita en Línea 24/7

**Fecha**: 2026-06-29
**Funcionalidad**: US-01 · Reserva de cita en línea 24/7

## Entidades del Dominio

> Estas son las entidades de negocio puras — sin anotaciones JPA ni dependencias de frameworks.
> Los campos de infraestructura (IDs de base de datos, versiones de concurrencia) se gestionan
> en las entidades JPA de la capa de infraestructura.

---

### Medico

Profesional de salud disponible para reserva en línea.

| Campo | Tipo | Restricciones | Descripción |
|-------|------|---------------|-------------|
| `id` | UUID | Obligatorio, único | Identificador del médico |
| `nombre` | String | Obligatorio, max 200 chars | Nombre completo del médico |
| `especialidad` | String | Obligatorio, max 100 chars | Especialidad médica (ej. "Medicina General") |
| `disponibleEnLinea` | Boolean | Obligatorio | Indica si el médico acepta reservas en línea |

**Relaciones**:
- Un `Medico` tiene una o más `FranjaHoraria` en su agenda.

**Reglas de negocio**:
- Solo los médicos con `disponibleEnLinea = true` aparecen en la lista de reserva.

---

### FranjaHoraria

Intervalo de tiempo dentro de la agenda de un médico en el que se puede reservar una cita.

| Campo | Tipo | Restricciones | Descripción |
|-------|------|---------------|-------------|
| `id` | UUID | Obligatorio, único | Identificador de la franja |
| `medicoId` | UUID | Obligatorio | Referencia al médico propietario de la franja |
| `fechaHoraInicio` | LocalDateTime | Obligatorio | Inicio del intervalo (ej. 2026-07-15T09:00) |
| `fechaHoraFin` | LocalDateTime | Obligatorio | Fin del intervalo (ej. 2026-07-15T09:20) |
| `estado` | EstadoFranja | Obligatorio | `LIBRE`, `RESERVADA`, `BLOQUEADA` |

**Reglas de negocio**:
- Una franja solo puede ser reservada si su estado es `LIBRE`.
- Al confirmar una reserva, el estado pasa de `LIBRE` a `RESERVADA`.
- Una franja `BLOQUEADA` no puede reservarse (ausencia del médico, tiempo de preparación, etc.).
- La duración mínima de una franja es de 20 minutos.
- Dos franjas del mismo médico no pueden solaparse.

**Transiciones de estado**:
```
LIBRE ──[reservar]──► RESERVADA
LIBRE ──[bloquear]──► BLOQUEADA
RESERVADA ──[cancelar]──► LIBRE  (fuera del alcance de US-01)
```

---

### Paciente

Usuario del sistema que realiza la reserva. Sus datos de identificación y contacto son
gestionados por el sistema de autenticación (fuera del alcance de US-01); aquí se expone
solo lo relevante para la reserva.

| Campo | Tipo | Restricciones | Descripción |
|-------|------|---------------|-------------|
| `id` | UUID | Obligatorio, único | Identificador del paciente |
| `nombre` | String | Obligatorio, max 200 chars | Nombre completo del paciente |
| `numeroWhatsApp` | String | Opcional, formato E.164 | Número para notificación de confirmación |

**Reglas de negocio**:
- Si `numeroWhatsApp` es nulo o inválido, la cita se registra igualmente pero no se envía
  notificación WhatsApp.

---

### Cita

Registro de la reserva de una cita médica. Es el agregado raíz del dominio.

| Campo | Tipo | Restricciones | Descripción |
|-------|------|---------------|-------------|
| `id` | UUID | Obligatorio, único | Identificador de la cita |
| `pacienteId` | UUID | Obligatorio | Referencia al paciente que reservó |
| `medicoId` | UUID | Obligatorio | Referencia al médico de la cita |
| `franjaHorariaId` | UUID | Obligatorio | Referencia a la franja reservada |
| `fechaHoraInicio` | LocalDateTime | Obligatorio | Copia desnormalizada del inicio de la franja |
| `fechaHoraFin` | LocalDateTime | Obligatorio | Copia desnormalizada del fin de la franja |
| `estado` | EstadoCita | Obligatorio | `CONFIRMADA`, `CANCELADA` |
| `fechaReserva` | Instant | Obligatorio, auto | Momento en que se realizó la reserva |
| `notificacionWhatsAppEnviada` | Boolean | Obligatorio | Indica si la confirmación fue enviada por WhatsApp |

**Reglas de negocio**:
- Una `Cita` solo puede crearse si la `FranjaHoraria` está `LIBRE`.
- Crear una `Cita` cambia el estado de la `FranjaHoraria` a `RESERVADA` de forma atómica.
- El estado inicial de una `Cita` es `CONFIRMADA` (la reserva en línea es directa, sin
  aprobación adicional en esta versión).
- No pueden existir dos `Cita` activas (`CONFIRMADA`) para la misma `FranjaHoraria`.

---

## Enumeraciones

### EstadoFranja

```
LIBRE       — La franja está disponible para reserva
RESERVADA   — La franja fue reservada por un paciente
BLOQUEADA   — La franja no está disponible (ausencia, bloqueo administrativo)
```

### EstadoCita

```
CONFIRMADA  — Cita reservada y activa
CANCELADA   — Cita cancelada (fuera del alcance de US-01)
```

---

## Diagrama de Relaciones

```
Medico (1) ──────────── (N) FranjaHoraria
                                │
                                │ reservada_en
                                ▼
Paciente (1) ─────────── (N) Cita
                                │
                                │ franja_reservada
                                ▼
                         FranjaHoraria
```

---

## Esquema de Base de Datos (PostgreSQL)

> Las migraciones Flyway se ubicarán en `src/main/resources/db/migration/`.

### V1__crear_esquema_inicial.sql (referencia)

```sql
CREATE TABLE medicos (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre          VARCHAR(200) NOT NULL,
    especialidad    VARCHAR(100) NOT NULL,
    disponible_en_linea BOOLEAN NOT NULL DEFAULT TRUE,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE franjas_horarias (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    medico_id           UUID NOT NULL REFERENCES medicos(id),
    fecha_hora_inicio   TIMESTAMP NOT NULL,
    fecha_hora_fin      TIMESTAMP NOT NULL,
    estado              VARCHAR(20) NOT NULL DEFAULT 'LIBRE',
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_estado_franja CHECK (estado IN ('LIBRE', 'RESERVADA', 'BLOQUEADA')),
    CONSTRAINT ck_duracion_minima CHECK (fecha_hora_fin >= fecha_hora_inicio + INTERVAL '20 minutes')
);

CREATE TABLE pacientes (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre              VARCHAR(200) NOT NULL,
    numero_whatsapp     VARCHAR(20),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE citas (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paciente_id                 UUID NOT NULL REFERENCES pacientes(id),
    medico_id                   UUID NOT NULL REFERENCES medicos(id),
    franja_horaria_id           UUID NOT NULL REFERENCES franjas_horarias(id),
    fecha_hora_inicio           TIMESTAMP NOT NULL,
    fecha_hora_fin              TIMESTAMP NOT NULL,
    estado                      VARCHAR(30) NOT NULL DEFAULT 'CONFIRMADA',
    fecha_reserva               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notificacion_whatsapp_enviada BOOLEAN NOT NULL DEFAULT FALSE,
    version                     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_estado_cita CHECK (estado IN ('CONFIRMADA', 'CANCELADA'))
);

CREATE INDEX idx_franjas_medico_fecha ON franjas_horarias(medico_id, fecha_hora_inicio);
CREATE INDEX idx_citas_paciente ON citas(paciente_id);
-- Índice único parcial: solo una cita CONFIRMADA por franja; permite re-reservar tras cancelación
CREATE UNIQUE INDEX uq_franja_activa ON citas(franja_horaria_id) WHERE estado = 'CONFIRMADA';
```

**Nota**: El campo `version` en `franjas_horarias` habilita el bloqueo pesimista de JPA
(`@Lock(PESSIMISTIC_WRITE)`). El índice único parcial `uq_franja_activa` garantiza a nivel
de base de datos que no existan dos citas `CONFIRMADA` para la misma franja, y a diferencia
de una `UNIQUE` plana, permite que la franja vuelva a reservarse si la cita previa fue
`CANCELADA` (habilitando historias de usuario futuras sin cambio de esquema).
