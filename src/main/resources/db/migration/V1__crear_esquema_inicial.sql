CREATE TABLE medicos (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre               VARCHAR(200) NOT NULL,
    especialidad         VARCHAR(100) NOT NULL,
    disponible_en_linea  BOOLEAN NOT NULL DEFAULT TRUE,
    version              BIGINT NOT NULL DEFAULT 0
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
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paciente_id                     UUID NOT NULL REFERENCES pacientes(id),
    medico_id                       UUID NOT NULL REFERENCES medicos(id),
    franja_horaria_id               UUID NOT NULL REFERENCES franjas_horarias(id),
    fecha_hora_inicio               TIMESTAMP NOT NULL,
    fecha_hora_fin                  TIMESTAMP NOT NULL,
    estado                          VARCHAR(30) NOT NULL DEFAULT 'CONFIRMADA',
    fecha_reserva                   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notificacion_whatsapp_enviada   BOOLEAN NOT NULL DEFAULT FALSE,
    version                         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_estado_cita CHECK (estado IN ('CONFIRMADA', 'CANCELADA'))
);

CREATE INDEX idx_franjas_medico_fecha ON franjas_horarias(medico_id, fecha_hora_inicio);
CREATE INDEX idx_citas_paciente ON citas(paciente_id);
-- Índice único parcial: solo una cita CONFIRMADA por franja; permite re-reservar tras cancelación
CREATE UNIQUE INDEX uq_franja_activa ON citas(franja_horaria_id) WHERE estado = 'CONFIRMADA';
