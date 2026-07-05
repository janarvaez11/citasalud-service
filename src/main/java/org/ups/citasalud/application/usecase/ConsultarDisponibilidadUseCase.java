package org.ups.citasalud.application.usecase;

import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.FranjaHoraria;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.domain.model.MedicoNoEncontradoException;
import org.ups.citasalud.domain.port.FranjaHorariaRepositorio;
import org.ups.citasalud.domain.port.MedicoRepositorio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ConsultarDisponibilidadUseCase {

    static final String MENSAJE_SIN_FRANJAS =
            "Este médico no tiene franjas disponibles en los próximos días. "
                    + "Intente con otra fecha o elija otro médico.";

    private final MedicoRepositorio medicoRepositorio;
    private final FranjaHorariaRepositorio franjaHorariaRepositorio;

    public ConsultarDisponibilidadUseCase(MedicoRepositorio medicoRepositorio,
                                          FranjaHorariaRepositorio franjaHorariaRepositorio) {
        this.medicoRepositorio = medicoRepositorio;
        this.franjaHorariaRepositorio = franjaHorariaRepositorio;
    }

    public ResultadoDisponibilidad consultarDisponibilidad(UUID medicoId, LocalDate desde, LocalDate hasta) {
        Medico medico = medicoRepositorio.buscarPorId(medicoId)
                .orElseThrow(() -> new MedicoNoEncontradoException(medicoId));
        List<FranjaHoraria> franjas =
                franjaHorariaRepositorio.listarLibresPorMedicoYFechas(medicoId, desde, hasta);
        String mensaje = franjas.isEmpty() ? MENSAJE_SIN_FRANJAS : null;
        return new ResultadoDisponibilidad(medico, franjas, mensaje);
    }

    public List<FranjaHoraria> buscarAlternativas(UUID medicoId, LocalDateTime fechaHoraSolicitada, int max) {
        try {
            LocalDate desde = fechaHoraSolicitada.toLocalDate();
            LocalDate hasta = fechaHoraSolicitada.plusDays(1).toLocalDate();
            List<FranjaHoraria> franjas =
                    franjaHorariaRepositorio.listarLibresPorMedicoYFechas(medicoId, desde, hasta);
            return franjas.stream()
                    .sorted(Comparator.comparingLong(f ->
                            Math.abs(f.getFechaHoraInicio().toEpochSecond(
                                    java.time.ZoneOffset.UTC) -
                                    fechaHoraSolicitada.toEpochSecond(java.time.ZoneOffset.UTC))))
                    .limit(max)
                    .toList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public record ResultadoDisponibilidad(Medico medico, List<FranjaHoraria> franjas, String mensaje) {}
}
