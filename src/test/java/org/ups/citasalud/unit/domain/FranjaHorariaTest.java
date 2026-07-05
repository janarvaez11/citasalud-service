package org.ups.citasalud.unit.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.ups.citasalud.domain.model.EstadoFranja;
import org.ups.citasalud.domain.model.FranjaHoraria;
import org.ups.citasalud.domain.model.FranjaNoDisponibleException;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FranjaHoraria — reglas de dominio")
class FranjaHorariaTest {

    private FranjaHoraria franjaLibre() {
        return new FranjaHoraria(
                UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoFranja.LIBRE);
    }

    @Test
    @DisplayName("Dado franja LIBRE, cuando se reserva, entonces el estado pasa a RESERVADA")
    void dadoFranjaLibre_cuandoSeReserva_entoncesEstadoCambiaAReservada() {
        FranjaHoraria franja = franjaLibre();

        franja.reservar();

        assertThat(franja.getEstado()).isEqualTo(EstadoFranja.RESERVADA);
    }

    @Test
    @DisplayName("Dado franja RESERVADA, cuando se intenta reservar, entonces lanza FranjaNoDisponibleException")
    void dadoFranjaReservada_cuandoSeIntentaReservar_entoncesLanzaExcepcion() {
        FranjaHoraria franja = new FranjaHoraria(
                UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoFranja.RESERVADA);

        assertThatThrownBy(franja::reservar)
                .isInstanceOf(FranjaNoDisponibleException.class);
    }

    @Test
    @DisplayName("Dado franja BLOQUEADA, cuando se intenta reservar, entonces lanza FranjaNoDisponibleException")
    void dadoFranjaBloqueada_cuandoSeIntentaReservar_entoncesLanzaExcepcion() {
        FranjaHoraria franja = new FranjaHoraria(
                UUID.randomUUID(), UUID.randomUUID(),
                LocalDateTime.of(2026, 7, 15, 9, 0),
                LocalDateTime.of(2026, 7, 15, 9, 20),
                EstadoFranja.BLOQUEADA);

        assertThatThrownBy(franja::reservar)
                .isInstanceOf(FranjaNoDisponibleException.class);
    }

    @Test
    @DisplayName("Dado franja LIBRE, entonces estaLibre retorna true")
    void dadoFranjaLibre_entoncesEstaLibreEsTrue() {
        assertThat(franjaLibre().estaLibre()).isTrue();
    }
}
