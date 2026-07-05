package org.ups.citasalud.interfaces.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.ups.citasalud.application.usecase.ConsultarCitaUseCase;
import org.ups.citasalud.application.usecase.ReservarCitaUseCase;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.interfaces.rest.api.CitasApi;
import org.ups.citasalud.interfaces.rest.dto.CitaConfirmada;
import org.ups.citasalud.interfaces.rest.dto.SolicitudReservaCita;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@RestController
public class CitasController implements CitasApi {

    private final ReservarCitaUseCase reservarCitaUseCase;
    private final ConsultarCitaUseCase consultarCitaUseCase;

    public CitasController(ReservarCitaUseCase reservarCitaUseCase,
                           ConsultarCitaUseCase consultarCitaUseCase) {
        this.reservarCitaUseCase = reservarCitaUseCase;
        this.consultarCitaUseCase = consultarCitaUseCase;
    }

    @Override
    public ResponseEntity<CitaConfirmada> reservarCita(SolicitudReservaCita solicitud) {
        Cita cita = reservarCitaUseCase.ejecutar(
                solicitud.getPacienteId(),
                solicitud.getMedicoId(),
                solicitud.getFranjaHorariaId());
        CitaConfirmada dto = toDto(cita);
        return ResponseEntity.created(URI.create("/api/v1/citas/" + cita.getId())).body(dto);
    }

    @Override
    public ResponseEntity<CitaConfirmada> consultarCita(UUID citaId) {
        Cita cita = consultarCitaUseCase.ejecutar(citaId);
        return ResponseEntity.ok(toDto(cita));
    }

    private CitaConfirmada toDto(Cita c) {
        CitaConfirmada dto = new CitaConfirmada();
        dto.setId(c.getId());
        dto.setPacienteId(c.getPacienteId());
        dto.setMedicoId(c.getMedicoId());
        dto.setFranjaHorariaId(c.getFranjaHorariaId());
        dto.setFechaHoraInicio(c.getFechaHoraInicio().atOffset(ZoneOffset.UTC));
        dto.setFechaHoraFin(c.getFechaHoraFin().atOffset(ZoneOffset.UTC));
        dto.setEstado(CitaConfirmada.EstadoEnum.valueOf(c.getEstado().name()));
        dto.setFechaReserva(c.getFechaReserva() != null
                ? OffsetDateTime.ofInstant(c.getFechaReserva(), ZoneOffset.UTC)
                : null);
        dto.setNotificacionWhatsAppEnviada(c.isNotificacionWhatsAppEnviada());
        return dto;
    }
}
