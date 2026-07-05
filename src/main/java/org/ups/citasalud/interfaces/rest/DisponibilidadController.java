package org.ups.citasalud.interfaces.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.ups.citasalud.application.usecase.ConsultarDisponibilidadUseCase;
import org.ups.citasalud.domain.model.FranjaHoraria;
import org.ups.citasalud.interfaces.rest.api.DisponibilidadApi;
import org.ups.citasalud.interfaces.rest.dto.DisponibilidadMedico;
import org.ups.citasalud.interfaces.rest.dto.FranjaHorariaDisponible;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@RestController
public class DisponibilidadController implements DisponibilidadApi {

    private final ConsultarDisponibilidadUseCase consultarDisponibilidadUseCase;

    public DisponibilidadController(ConsultarDisponibilidadUseCase consultarDisponibilidadUseCase) {
        this.consultarDisponibilidadUseCase = consultarDisponibilidadUseCase;
    }

    @Override
    public ResponseEntity<DisponibilidadMedico> consultarDisponibilidad(
            UUID medicoId, LocalDate fechaDesde, LocalDate fechaHasta) {
        LocalDate hasta = fechaHasta != null ? fechaHasta : fechaDesde.plusDays(7);
        ConsultarDisponibilidadUseCase.ResultadoDisponibilidad resultado =
                consultarDisponibilidadUseCase.consultarDisponibilidad(medicoId, fechaDesde, hasta);

        DisponibilidadMedico dto = new DisponibilidadMedico();
        dto.setMedicoId(resultado.medico().getId());
        dto.setNombreMedico(resultado.medico().getNombre());
        dto.setFranjas(resultado.franjas().stream().map(this::toFranjaDto).toList());
        dto.setMensaje(resultado.mensaje());
        return ResponseEntity.ok(dto);
    }

    private FranjaHorariaDisponible toFranjaDto(FranjaHoraria f) {
        FranjaHorariaDisponible dto = new FranjaHorariaDisponible();
        dto.setId(f.getId());
        dto.setFechaHoraInicio(f.getFechaHoraInicio().atOffset(ZoneOffset.UTC));
        dto.setFechaHoraFin(f.getFechaHoraFin().atOffset(ZoneOffset.UTC));
        return dto;
    }
}
