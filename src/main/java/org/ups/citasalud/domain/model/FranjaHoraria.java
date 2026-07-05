package org.ups.citasalud.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class FranjaHoraria {

    private final UUID id;
    private final UUID medicoId;
    private final LocalDateTime fechaHoraInicio;
    private final LocalDateTime fechaHoraFin;
    private EstadoFranja estado;

    public FranjaHoraria(UUID id, UUID medicoId, LocalDateTime fechaHoraInicio,
                         LocalDateTime fechaHoraFin, EstadoFranja estado) {
        this.id = id;
        this.medicoId = medicoId;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraFin = fechaHoraFin;
        this.estado = estado;
    }

    public boolean estaLibre() {
        return estado == EstadoFranja.LIBRE;
    }

    public void reservar() {
        if (!estaLibre()) {
            throw new FranjaNoDisponibleException(id, medicoId, fechaHoraInicio);
        }
        this.estado = EstadoFranja.RESERVADA;
    }

    public UUID getId() { return id; }
    public UUID getMedicoId() { return medicoId; }
    public LocalDateTime getFechaHoraInicio() { return fechaHoraInicio; }
    public LocalDateTime getFechaHoraFin() { return fechaHoraFin; }
    public EstadoFranja getEstado() { return estado; }
}
