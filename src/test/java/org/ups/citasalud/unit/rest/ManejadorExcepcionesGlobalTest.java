package org.ups.citasalud.unit.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.ups.citasalud.application.usecase.ConsultarDisponibilidadUseCase;
import org.ups.citasalud.domain.model.*;
import org.ups.citasalud.interfaces.rest.ManejadorExcepcionesGlobal;
import org.ups.citasalud.interfaces.rest.dto.ErrorFranjaNoDisponible;
import org.ups.citasalud.interfaces.rest.dto.ErrorRespuesta;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ManejadorExcepcionesGlobal — mapeo de excepciones de dominio a respuestas HTTP")
class ManejadorExcepcionesGlobalTest {

    @Mock
    private ConsultarDisponibilidadUseCase consultarDisponibilidadUseCase;

    @Test
    @DisplayName("MedicoNoEncontradoException se traduce a 404 con código MEDICO_NO_ENCONTRADO")
    void medicoNoEncontrado_seTraduceA404() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);
        UUID medicoId = UUID.randomUUID();

        ResponseEntity<ErrorRespuesta> respuesta =
                manejador.manejarMedicoNoEncontrado(new MedicoNoEncontradoException(medicoId));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("MEDICO_NO_ENCONTRADO");
    }

    @Test
    @DisplayName("FranjaNoEncontradaException se traduce a 404 con código FRANJA_NO_ENCONTRADA")
    void franjaNoEncontrada_seTraduceA404() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);

        ResponseEntity<ErrorRespuesta> respuesta =
                manejador.manejarFranjaNoEncontrada(new FranjaNoEncontradaException(UUID.randomUUID()));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("FRANJA_NO_ENCONTRADA");
    }

    @Test
    @DisplayName("CitaNoEncontradaException se traduce a 404 con código CITA_NO_ENCONTRADA")
    void citaNoEncontrada_seTraduceA404() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);

        ResponseEntity<ErrorRespuesta> respuesta =
                manejador.manejarCitaNoEncontrada(new CitaNoEncontradaException(UUID.randomUUID()));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("CITA_NO_ENCONTRADA");
    }

    @Test
    @DisplayName("PacienteNoEncontradoException se traduce a 404 con código PACIENTE_NO_ENCONTRADO")
    void pacienteNoEncontrado_seTraduceA404() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);

        ResponseEntity<ErrorRespuesta> respuesta =
                manejador.manejarPacienteNoEncontrado(new PacienteNoEncontradoException(UUID.randomUUID()));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("PACIENTE_NO_ENCONTRADO");
    }

    @Test
    @DisplayName("MethodArgumentNotValidException se traduce a 400 con código PARAMETROS_INVALIDOS")
    void parametrosInvalidos_seTraduceA400() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);
        MethodParameter parametro = mock(MethodParameter.class);
        BindingResult bindingResult = mock(BindingResult.class);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parametro, bindingResult);

        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarParametrosInvalidos(ex);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("PARAMETROS_INVALIDOS");
    }

    @Test
    @DisplayName("FranjaNoDisponibleException se traduce a 409 con alternativas obtenidas del caso de uso")
    void franjaNoDisponible_seTraduceA409ConAlternativas() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();
        java.time.LocalDateTime fechaSolicitada = java.time.LocalDateTime.now().plusDays(1);
        FranjaHoraria alternativa = new FranjaHoraria(UUID.randomUUID(), medicoId,
                fechaSolicitada.plusMinutes(20), fechaSolicitada.plusMinutes(40), EstadoFranja.LIBRE);
        when(consultarDisponibilidadUseCase.buscarAlternativas(any(), any(), org.mockito.ArgumentMatchers.eq(3)))
                .thenReturn(java.util.List.of(alternativa));

        ResponseEntity<ErrorFranjaNoDisponible> respuesta = manejador.manejarFranjaNoDisponible(
                new FranjaNoDisponibleException(franjaId, medicoId, fechaSolicitada));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody().getCodigo()).isEqualTo("FRANJA_NO_DISPONIBLE");
        assertThat(respuesta.getBody().getAlternativasDisponibles()).hasSize(1);
    }

    @Test
    @DisplayName("Si el cálculo de alternativas falla, la respuesta 409 igual se retorna sin alternativas")
    void franjaNoDisponible_siFallaCalculoAlternativas_retornaListaVacia() {
        ManejadorExcepcionesGlobal manejador = new ManejadorExcepcionesGlobal(consultarDisponibilidadUseCase);
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();
        when(consultarDisponibilidadUseCase.buscarAlternativas(any(), any(), org.mockito.ArgumentMatchers.eq(3)))
                .thenThrow(new RuntimeException("error inesperado"));

        ResponseEntity<ErrorFranjaNoDisponible> respuesta = manejador.manejarFranjaNoDisponible(
                new FranjaNoDisponibleException(franjaId, medicoId, java.time.LocalDateTime.now()));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody().getAlternativasDisponibles()).isEmpty();
    }
}
