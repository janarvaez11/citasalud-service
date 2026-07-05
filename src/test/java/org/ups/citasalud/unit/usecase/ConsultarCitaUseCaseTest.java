package org.ups.citasalud.unit.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.citasalud.application.usecase.ConsultarCitaUseCase;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.CitaNoEncontradaException;
import org.ups.citasalud.domain.model.EstadoCita;
import org.ups.citasalud.domain.port.CitaRepositorio;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConsultarCitaUseCase — pruebas unitarias BDD")
class ConsultarCitaUseCaseTest {

    @Mock
    private CitaRepositorio citaRepositorio;

    private ConsultarCitaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ConsultarCitaUseCase(citaRepositorio);
    }

    @Test
    @DisplayName("Dado citaId existente, cuando se consulta, entonces retorna la Cita")
    void dadoCitaIdExistente_cuandoSeConsulta_entoncesRetornaCita() {
        UUID citaId = UUID.randomUUID();
        Cita cita = new Cita(citaId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoCita.CONFIRMADA, Instant.now(), true);

        when(citaRepositorio.buscarPorId(citaId)).thenReturn(Optional.of(cita));

        Cita resultado = useCase.ejecutar(citaId);

        assertThat(resultado.getId()).isEqualTo(citaId);
        assertThat(resultado.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
    }

    @Test
    @DisplayName("Dado citaId inexistente, cuando se consulta, entonces lanza CitaNoEncontradaException")
    void dadoCitaIdInexistente_cuandoSeConsulta_entoncesLanzaExcepcion() {
        UUID citaId = UUID.randomUUID();
        when(citaRepositorio.buscarPorId(citaId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.ejecutar(citaId))
                .isInstanceOf(CitaNoEncontradaException.class);
    }
}
