package org.ups.citasalud.domain.model;

import java.util.UUID;

public class MedicoNoEncontradoException extends RuntimeException {

    private final UUID medicoId;

    public MedicoNoEncontradoException(UUID medicoId) {
        super("No se encontró el médico con id " + medicoId);
        this.medicoId = medicoId;
    }

    public UUID getMedicoId() { return medicoId; }
}
