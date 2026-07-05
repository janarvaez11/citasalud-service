package org.ups.citasalud.domain.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public class Cita {

    private final UUID id;
    private final UUID pacienteId;
    private final UUID medicoId;
    private final UUID franjaHorariaId;
    private final LocalDateTime fechaHoraInicio;
    private final LocalDateTime fechaHoraFin;
    private final EstadoCita estado;
    private final Instant fechaReserva;
    private final boolean notificacionWhatsAppEnviada;

    public Cita(UUID id, UUID pacienteId, UUID medicoId, UUID franjaHorariaId,
                LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin,
                EstadoCita estado, Instant fechaReserva, boolean notificacionWhatsAppEnviada) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.medicoId = medicoId;
        this.franjaHorariaId = franjaHorariaId;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraFin = fechaHoraFin;
        this.estado = estado;
        this.fechaReserva = fechaReserva;
        this.notificacionWhatsAppEnviada = notificacionWhatsAppEnviada;
    }

    public UUID getId() { return id; }
    public UUID getPacienteId() { return pacienteId; }
    public UUID getMedicoId() { return medicoId; }
    public UUID getFranjaHorariaId() { return franjaHorariaId; }
    public LocalDateTime getFechaHoraInicio() { return fechaHoraInicio; }
    public LocalDateTime getFechaHoraFin() { return fechaHoraFin; }
    public EstadoCita getEstado() { return estado; }
    public Instant getFechaReserva() { return fechaReserva; }
    public boolean isNotificacionWhatsAppEnviada() { return notificacionWhatsAppEnviada; }
}
