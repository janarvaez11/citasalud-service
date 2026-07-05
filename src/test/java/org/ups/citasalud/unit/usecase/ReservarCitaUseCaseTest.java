package org.ups.citasalud.unit.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.citasalud.application.usecase.ReservarCitaUseCase;
import org.ups.citasalud.domain.model.*;
import org.ups.citasalud.domain.port.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReservarCitaUseCase — pruebas unitarias BDD")
class ReservarCitaUseCaseTest {

    @Mock
    private MedicoRepositorio medicoRepositorio;
    @Mock
    private FranjaHorariaRepositorio franjaHorariaRepositorio;
    @Mock
    private CitaRepositorio citaRepositorio;
    @Mock
    private PacienteRepositorio pacienteRepositorio;
    @Mock
    private NotificacionServicio notificacionServicio;

    private ReservarCitaUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ReservarCitaUseCase(
                medicoRepositorio, franjaHorariaRepositorio,
                citaRepositorio, pacienteRepositorio, notificacionServicio);
    }

    @Test
    @DisplayName("Dado paciente, médico y franja LIBRE, cuando se reserva, entonces la cita queda CONFIRMADA")
    void dadoDatosValidos_cuandoSeReserva_entoncesCitaConfirmada() {
        UUID pacienteId = UUID.randomUUID();
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();

        Paciente paciente = new Paciente(pacienteId, "Juan Pérez", "+573001234567");
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);
        FranjaHoraria franja = new FranjaHoraria(franjaId, medicoId,
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20), EstadoFranja.LIBRE);
        Cita citaGuardada = new Cita(UUID.randomUUID(), pacienteId, medicoId, franjaId,
                franja.getFechaHoraInicio(), franja.getFechaHoraFin(),
                EstadoCita.CONFIRMADA, java.time.Instant.now(), false);

        when(pacienteRepositorio.buscarPorId(pacienteId)).thenReturn(Optional.of(paciente));
        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.of(medico));
        when(franjaHorariaRepositorio.buscarPorIdConBloqueo(franjaId)).thenReturn(Optional.of(franja));
        when(citaRepositorio.guardar(any())).thenReturn(citaGuardada);

        Cita resultado = useCase.ejecutar(pacienteId, medicoId, franjaId);

        assertThat(resultado.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
        verify(notificacionServicio).enviarConfirmacion(any(), eq(paciente));
        // RF-004/RF-006: la franja reservada debe quedar persistida como no disponible,
        // no solo mutada en memoria.
        verify(franjaHorariaRepositorio).actualizarEstado(franjaId, EstadoFranja.RESERVADA);
    }

    @Test
    @DisplayName("Dado paciente inexistente, cuando se reserva, entonces lanza PacienteNoEncontradoException")
    void dadoPacienteInexistente_cuandoSeReserva_entoncesLanzaExcepcion() {
        UUID pacienteId = UUID.randomUUID();
        when(pacienteRepositorio.buscarPorId(pacienteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                useCase.ejecutar(pacienteId, UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(PacienteNoEncontradoException.class);

        verify(citaRepositorio, never()).guardar(any());
        verify(notificacionServicio, never()).enviarConfirmacion(any(), any());
    }

    @Test
    @DisplayName("Dado franja RESERVADA, cuando se intenta reservar, entonces lanza FranjaNoDisponibleException con medicoId")
    void dadoFranjaReservada_cuandoSeReserva_entoncesLanzaExcepcionConMedicoId() {
        UUID pacienteId = UUID.randomUUID();
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();

        Paciente paciente = new Paciente(pacienteId, "Juan Pérez", "+573001234567");
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);
        FranjaHoraria franja = new FranjaHoraria(franjaId, medicoId,
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20), EstadoFranja.RESERVADA);

        when(pacienteRepositorio.buscarPorId(pacienteId)).thenReturn(Optional.of(paciente));
        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.of(medico));
        when(franjaHorariaRepositorio.buscarPorIdConBloqueo(franjaId)).thenReturn(Optional.of(franja));

        assertThatThrownBy(() -> useCase.ejecutar(pacienteId, medicoId, franjaId))
                .isInstanceOf(FranjaNoDisponibleException.class)
                .satisfies(ex -> {
                    FranjaNoDisponibleException fnde = (FranjaNoDisponibleException) ex;
                    assertThat(fnde.getMedicoId()).isEqualTo(medicoId);
                    assertThat(fnde.getFechaHoraFranjaSolicitada()).isNotNull();
                });

        verify(citaRepositorio, never()).guardar(any());
    }

    @Test
    @DisplayName("Dado franja inexistente, cuando se reserva, entonces lanza FranjaNoEncontradaException")
    void dadoFranjaInexistente_cuandoSeReserva_entoncesLanzaExcepcion() {
        UUID pacienteId = UUID.randomUUID();
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();

        Paciente paciente = new Paciente(pacienteId, "Juan Pérez", "+573001234567");
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);

        when(pacienteRepositorio.buscarPorId(pacienteId)).thenReturn(Optional.of(paciente));
        when(medicoRepositorio.buscarPorId(medicoId)).thenReturn(Optional.of(medico));
        when(franjaHorariaRepositorio.buscarPorIdConBloqueo(franjaId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.ejecutar(pacienteId, medicoId, franjaId))
                .isInstanceOf(FranjaNoEncontradaException.class);
    }
}
