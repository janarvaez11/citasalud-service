package org.ups.citasalud.unit.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.EstadoCita;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Cita — construcción y estado inicial")
class CitaTest {

    @Test
    @DisplayName("Dado datos válidos, cuando se construye una Cita, entonces el estado es CONFIRMADA")
    void dadoDatosValidos_cuandoSeConstruye_entoncesEstadoEsConfirmada() {
        Cita cita = new Cita(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoCita.CONFIRMADA, Instant.now(), false);

        assertThat(cita.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
    }

    @Test
    @DisplayName("Dado una Cita recién creada, entonces notificacionWhatsAppEnviada inicia en false")
    void dadoCitaRecienCreada_entoncesNotificacionIniciaEnFalse() {
        Cita cita = new Cita(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoCita.CONFIRMADA, Instant.now(), false);

        assertThat(cita.isNotificacionWhatsAppEnviada()).isFalse();
    }

    @Test
    @DisplayName("Dado una Cita, entonces todos los campos obligatorios están poblados")
    void dadoCita_entoncesTodosLosCamposObligatoriosEstanPoblados() {
        UUID id = UUID.randomUUID();
        UUID pacienteId = UUID.randomUUID();
        UUID medicoId = UUID.randomUUID();
        UUID franjaId = UUID.randomUUID();
        LocalDateTime inicio = LocalDateTime.of(2026, 7, 15, 9, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 7, 15, 9, 20);
        Instant ahora = Instant.now();

        Cita cita = new Cita(id, pacienteId, medicoId, franjaId, inicio, fin,
                EstadoCita.CONFIRMADA, ahora, false);

        assertThat(cita.getId()).isEqualTo(id);
        assertThat(cita.getPacienteId()).isEqualTo(pacienteId);
        assertThat(cita.getMedicoId()).isEqualTo(medicoId);
        assertThat(cita.getFranjaHorariaId()).isEqualTo(franjaId);
        assertThat(cita.getFechaHoraInicio()).isEqualTo(inicio);
        assertThat(cita.getFechaHoraFin()).isEqualTo(fin);
        assertThat(cita.getFechaReserva()).isEqualTo(ahora);
    }
}
