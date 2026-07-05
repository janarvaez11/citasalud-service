package org.ups.citasalud.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class FranjaNoDisponibleException extends RuntimeException {

    private final UUID franjaId;
    private final UUID medicoId;
    private final LocalDateTime fechaHoraFranjaSolicitada;

    public FranjaNoDisponibleException(UUID franjaId, UUID medicoId, LocalDateTime fechaHoraFranjaSolicitada) {
        super("La franja horaria " + franjaId + " no está disponible");
        this.franjaId = franjaId;
        this.medicoId = medicoId;
        this.fechaHoraFranjaSolicitada = fechaHoraFranjaSolicitada;
    }

    public UUID getFranjaId() { return franjaId; }
    public UUID getMedicoId() { return medicoId; }
    public LocalDateTime getFechaHoraFranjaSolicitada() { return fechaHoraFranjaSolicitada; }
}
