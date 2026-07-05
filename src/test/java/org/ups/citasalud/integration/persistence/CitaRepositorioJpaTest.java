package org.ups.citasalud.integration.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.EstadoCita;
import org.ups.citasalud.domain.model.FranjaNoDisponibleException;
import org.ups.citasalud.infrastructure.persistence.CitaRepositorioJpa;
import org.ups.citasalud.integration.TestContainersConfig;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// @Transactional: cada @Test se envuelve en su propia transacción, que Spring revierte al
// finalizar. Sin esto, las citas insertadas por un método (p.ej. sobre la franja d2) quedaban
// persistidas y colisionaban con el índice único al ejecutarse otro método sobre la misma franja
// dentro de la misma corrida, ya que el contenedor de Postgres ahora es un singleton real
// compartido entre clases de prueba (ver TestContainersConfig).
@Transactional
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("CitaRepositorioJpa — pruebas de integración con TestContainers")
class CitaRepositorioJpaTest extends TestContainersConfig {

    @Autowired
    private CitaRepositorioJpa repositorio;

    private static final UUID PACIENTE_ID = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID MEDICO_ID = UUID.fromString("c1000000-0000-0000-0000-000000000001");
    // d5/d6 son franjas dedicadas exclusivamente a esta clase (ver R__datos_prueba.sql) para no
    // colisionar con d1-d4, que los escenarios Cucumber reservan de verdad vía HTTP (commit real).
    private static final UUID FRANJA_LIBRE_ID = UUID.fromString("d5000000-0000-0000-0000-000000000005");

    @Test
    @DisplayName("Dado datos válidos, cuando se guarda una cita, entonces persiste y retorna con id")
    void dadoDatosValidos_cuandoSeGuarda_entoncesPersiste() {
        Cita cita = new Cita(null, PACIENTE_ID, MEDICO_ID, FRANJA_LIBRE_ID,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusMinutes(20),
                EstadoCita.CONFIRMADA, Instant.now(), false);

        Cita guardada = repositorio.guardar(cita);

        assertThat(guardada.getId()).isNotNull();
        assertThat(guardada.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
    }

    @Test
    @DisplayName("Dado citaId existente, cuando se busca, entonces retorna la cita")
    void dadoCitaIdExistente_cuandoSeBusca_entoncesRetorna() {
        Cita cita = new Cita(null, PACIENTE_ID, MEDICO_ID, FRANJA_LIBRE_ID,
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusMinutes(20),
                EstadoCita.CONFIRMADA, Instant.now(), false);
        Cita guardada = repositorio.guardar(cita);

        Optional<Cita> encontrada = repositorio.buscarPorId(guardada.getId());

        assertThat(encontrada).isPresent();
        assertThat(encontrada.get().getId()).isEqualTo(guardada.getId());
    }

    @Test
    @DisplayName("Dado índice único parcial, cuando se intenta crear dos citas CONFIRMADA para la misma franja, "
            + "entonces el repositorio traduce la violación de BD a FranjaNoDisponibleException (RF-004)")
    void dadoIndiceUnicoParcial_cuandoDosReservasMismaFranja_entoncesLanzaExcepcion() {
        UUID franjaId = UUID.fromString("d6000000-0000-0000-0000-000000000006");
        Cita cita1 = new Cita(null, PACIENTE_ID, MEDICO_ID, franjaId,
                LocalDateTime.now().plusDays(1).plusHours(1),
                LocalDateTime.now().plusDays(1).plusHours(1).plusMinutes(20),
                EstadoCita.CONFIRMADA, Instant.now(), false);
        repositorio.guardar(cita1);

        Cita cita2 = new Cita(null,
                UUID.fromString("b3000000-0000-0000-0000-000000000003"),
                MEDICO_ID, franjaId,
                LocalDateTime.now().plusDays(1).plusHours(1),
                LocalDateTime.now().plusDays(1).plusHours(1).plusMinutes(20),
                EstadoCita.CONFIRMADA, Instant.now(), false);

        // El índice único parcial de PostgreSQL (uq_franja_activa) sigue siendo el mecanismo real
        // de exclusión mutua a nivel de BD; CitaRepositorioJpa.guardar() traduce la violación
        // (DataIntegrityViolationException) a la excepción de dominio FranjaNoDisponibleException.
        assertThatThrownBy(() -> repositorio.guardar(cita2))
                .isInstanceOf(FranjaNoDisponibleException.class)
                .satisfies(ex -> {
                    FranjaNoDisponibleException fnd = (FranjaNoDisponibleException) ex;
                    assertThat(fnd.getFranjaId()).isEqualTo(franjaId);
                    assertThat(fnd.getMedicoId()).isEqualTo(MEDICO_ID);
                });
    }
}
