package org.ups.citasalud.domain.model;

import java.util.UUID;

public class FranjaNoEncontradaException extends RuntimeException {

    private final UUID franjaId;

    public FranjaNoEncontradaException(UUID franjaId) {
        super("No se encontró la franja horaria con id " + franjaId);
        this.franjaId = franjaId;
    }

    public UUID getFranjaId() { return franjaId; }
}
