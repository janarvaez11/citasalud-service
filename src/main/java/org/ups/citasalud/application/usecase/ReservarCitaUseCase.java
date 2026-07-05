package org.ups.citasalud.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ups.citasalud.domain.model.*;
import org.ups.citasalud.domain.port.*;

import java.time.Instant;
import java.util.UUID;

@Service
public class ReservarCitaUseCase {

    private final MedicoRepositorio medicoRepositorio;
    private final FranjaHorariaRepositorio franjaHorariaRepositorio;
    private final CitaRepositorio citaRepositorio;
    private final PacienteRepositorio pacienteRepositorio;
    private final NotificacionServicio notificacionServicio;

    public ReservarCitaUseCase(MedicoRepositorio medicoRepositorio,
                                FranjaHorariaRepositorio franjaHorariaRepositorio,
                                CitaRepositorio citaRepositorio,
                                PacienteRepositorio pacienteRepositorio,
                                NotificacionServicio notificacionServicio) {
        this.medicoRepositorio = medicoRepositorio;
        this.franjaHorariaRepositorio = franjaHorariaRepositorio;
        this.citaRepositorio = citaRepositorio;
        this.pacienteRepositorio = pacienteRepositorio;
        this.notificacionServicio = notificacionServicio;
    }

    @Transactional
    public Cita ejecutar(UUID pacienteId, UUID medicoId, UUID franjaId) {
        // Paso 1: recuperar paciente
        Paciente paciente = pacienteRepositorio.buscarPorId(pacienteId)
                .orElseThrow(() -> new PacienteNoEncontradoException(pacienteId));

        // Paso 2: verificar médico
        medicoRepositorio.buscarPorId(medicoId)
                .orElseThrow(() -> new MedicoNoEncontradoException(medicoId));

        // Paso 3: obtener franja con bloqueo pesimista
        FranjaHoraria franja = franjaHorariaRepositorio.buscarPorIdConBloqueo(franjaId)
                .orElseThrow(() -> new FranjaNoEncontradaException(franjaId));

        // Paso 4: reservar — lanza FranjaNoDisponibleException si no está LIBRE
        franja.reservar();

        // Paso 4b: persistir el nuevo estado de la franja mientras aún se tiene el bloqueo
        // pesimista de la fila (RF-004/RF-006/RF-009): así un segundo hilo que esperaba el lock
        // ve el estado RESERVADA real al reanudar, en vez de depender solo del índice único de citas.
        franjaHorariaRepositorio.actualizarEstado(franja.getId(), franja.getEstado());

        // Paso 5: persistir cita
        Cita cita = new Cita(
                null, pacienteId, medicoId, franjaId,
                franja.getFechaHoraInicio(), franja.getFechaHoraFin(),
                EstadoCita.CONFIRMADA, Instant.now(), false);
        Cita citaGuardada = citaRepositorio.guardar(cita);

        // Paso 6: notificar (fuera de transacción — el fallo no revierte la cita)
        notificacionServicio.enviarConfirmacion(citaGuardada, paciente);

        return citaGuardada;
    }
}
