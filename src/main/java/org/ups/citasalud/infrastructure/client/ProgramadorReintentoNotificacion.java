package org.ups.citasalud.infrastructure.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.port.CitaRepositorio;
import org.ups.citasalud.domain.port.NotificacionServicio;
import org.ups.citasalud.domain.port.PacienteRepositorio;

import java.util.List;

@Component
public class ProgramadorReintentoNotificacion {

    private static final Logger log = LoggerFactory.getLogger(ProgramadorReintentoNotificacion.class);

    private final CitaRepositorio citaRepositorio;
    private final PacienteRepositorio pacienteRepositorio;
    private final NotificacionServicio notificacionServicio;

    public ProgramadorReintentoNotificacion(CitaRepositorio citaRepositorio,
                                            PacienteRepositorio pacienteRepositorio,
                                            NotificacionServicio notificacionServicio) {
        this.citaRepositorio = citaRepositorio;
        this.pacienteRepositorio = pacienteRepositorio;
        this.notificacionServicio = notificacionServicio;
    }

    @Scheduled(fixedDelayString = "${notificacion.reintento.intervalo.ms:120000}")
    public void reintentarNotificacionesPendientes() {
        List<Cita> pendientes = citaRepositorio.buscarCitasSinNotificacion(5);
        if (pendientes.isEmpty()) return;

        log.info("Reintentando notificación para {} citas sin confirmar", pendientes.size());
        for (Cita cita : pendientes) {
            pacienteRepositorio.buscarPorId(cita.getPacienteId()).ifPresent(paciente -> {
                try {
                    notificacionServicio.enviarConfirmacion(cita, paciente);
                } catch (Exception ex) {
                    log.warn("Fallo en reintento programado para cita {}: {}", cita.getId(), ex.getMessage());
                }
            });
        }
    }
}
