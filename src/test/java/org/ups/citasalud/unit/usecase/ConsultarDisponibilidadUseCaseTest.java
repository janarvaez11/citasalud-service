package org.ups.citasalud.unit.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.citasalud.application.usecase.ConsultarDisponibilidadUseCase;
import org.ups.citasalud.domain.model.*;
import org.ups.citasalud.domain.port.FranjaHorariaRepositorio;
import org.ups.citasalud.domain.port.MedicoRepositorio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConsultarDisponibilidadUseCase — pruebas unitarias BDD")
class ConsultarDisponibilidadUseCaseTest {

    @Mock
    private FranjaHorariaRepositorio franjaHorariaRepositorio;
    @Mock
    private MedicoRepositorio medicoRepositorio;

    private ConsultarDisponibilidadUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ConsultarDisponibilidadUseCase(medicoRepositorio, franjaHorariaRepositorio);
    }

    @Test
    @DisplayName("Dado médico existente, cuando se consulta disponibilidad, entonces retorna franjas LIBRE")
    void dadoMedicoExistente_cuandoSeConsultaDisponibilidad_entoncesRetornaFranjasLibres() {
        UUID medicoId = UUID.randomUUID();
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);
        LocalDate desde = LocalDate.of(2026, 7, 15);
        LocalDate hasta = LocalDate.of(2026, 7, 16);
        List<FranjaHoraria> franjas = List.of(
                new FranjaHoraria(UUID.randomUUID(), medicoId,
                        LocalDateTime.of(2026, 7, 15, 9, 0),
                        LocalDateTime.of(2026, 7, 15, 9, 20), EstadoFranja.LIBRE));

        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.of(medico));
        when(franjaHorariaRepositorio.listarLibresPorMedicoYFechas(medicoId, desde, hasta)).thenReturn(franjas);

        ConsultarDisponibilidadUseCase.ResultadoDisponibilidad resultado =
                useCase.consultarDisponibilidad(medicoId, desde, hasta);

        assertThat(resultado.medico()).isEqualTo(medico);
        assertThat(resultado.franjas()).hasSize(1);
        assertThat(resultado.mensaje()).isNull();
    }

    @Test
    @DisplayName("Dado médico sin franjas disponibles en el rango consultado (EDGE-medico-sin-franjas), "
            + "cuando se consulta disponibilidad, entonces retorna lista vacía con mensaje sugiriendo "
            + "otra fecha o médico")
    void dadoMedicoSinFranjasDisponibles_cuandoSeConsultaDisponibilidad_entoncesRetornaMensajeSugerencia() {
        UUID medicoId = UUID.randomUUID();
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);
        LocalDate desde = LocalDate.of(2026, 7, 15);
        LocalDate hasta = LocalDate.of(2026, 7, 16);

        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.of(medico));
        when(franjaHorariaRepositorio.listarLibresPorMedicoYFechas(medicoId, desde, hasta))
                .thenReturn(List.of());

        ConsultarDisponibilidadUseCase.ResultadoDisponibilidad resultado =
                useCase.consultarDisponibilidad(medicoId, desde, hasta);

        assertThat(resultado.franjas()).isEmpty();
        assertThat(resultado.mensaje())
                .isNotBlank()
                .containsIgnoringCase("fecha")
                .containsIgnoringCase("médico");
    }

    @Test
    @DisplayName("Dado médico inexistente, cuando se consulta disponibilidad, entonces lanza MedicoNoEncontradoException")
    void dadoMedicoInexistente_cuandoSeConsulta_entoncesLanzaExcepcion() {
        UUID medicoId = UUID.randomUUID();
        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                useCase.consultarDisponibilidad(medicoId, LocalDate.now(), LocalDate.now().plusDays(1)))
                .isInstanceOf(MedicoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Dado médico y franja solicitada, cuando buscarAlternativas, entonces retorna lista hasta el máximo solicitado")
    void dadoMedicoYFranja_cuandoBuscarAlternativas_entoncesRetornaListaAcotada() {
        UUID medicoId = UUID.randomUUID();
        LocalDateTime franjaHora = LocalDateTime.of(2026, 7, 15, 9, 0);
        List<FranjaHoraria> franjas = List.of(
                new FranjaHoraria(UUID.randomUUID(), medicoId,
                        LocalDateTime.of(2026, 7, 15, 9, 40),
                        LocalDateTime.of(2026, 7, 15, 10, 0), EstadoFranja.LIBRE),
                new FranjaHoraria(UUID.randomUUID(), medicoId,
                        LocalDateTime.of(2026, 7, 15, 10, 0),
                        LocalDateTime.of(2026, 7, 15, 10, 20), EstadoFranja.LIBRE),
                new FranjaHoraria(UUID.randomUUID(), medicoId,
                        LocalDateTime.of(2026, 7, 15, 10, 20),
                        LocalDateTime.of(2026, 7, 15, 10, 40), EstadoFranja.LIBRE));

        when(franjaHorariaRepositorio.listarLibresPorMedicoYFechas(any(), any(), any())).thenReturn(franjas);

        List<FranjaHoraria> alternativas = useCase.buscarAlternativas(medicoId, franjaHora, 2);

        assertThat(alternativas).hasSize(2);
    }
}
