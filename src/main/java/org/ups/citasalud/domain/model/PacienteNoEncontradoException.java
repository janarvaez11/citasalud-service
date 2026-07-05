package org.ups.citasalud.domain.model;

import java.util.UUID;

public class PacienteNoEncontradoException extends RuntimeException {

    private final UUID pacienteId;

    public PacienteNoEncontradoException(UUID pacienteId) {
        super("No se encontró el paciente con id " + pacienteId);
        this.pacienteId = pacienteId;
    }

    public UUID getPacienteId() { return pacienteId; }
}
