package org.ups.citasalud.domain.model;

import java.util.UUID;

public class CitaNoEncontradaException extends RuntimeException {

    private final UUID citaId;

    public CitaNoEncontradaException(UUID citaId) {
        super("No se encontró la cita con id " + citaId);
        this.citaId = citaId;
    }

    public UUID getCitaId() { return citaId; }
}
