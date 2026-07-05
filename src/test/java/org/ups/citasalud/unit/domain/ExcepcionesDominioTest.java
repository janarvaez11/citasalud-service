package org.ups.citasalud.unit.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.ups.citasalud.domain.model.CitaNoEncontradaException;
import org.ups.citasalud.domain.model.FranjaNoEncontradaException;
import org.ups.citasalud.domain.model.MedicoNoEncontradoException;
import org.ups.citasalud.domain.model.PacienteNoEncontradoException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Excepciones de dominio \"no encontrado\" — exponen el id que falló la búsqueda")
class ExcepcionesDominioTest {

    @Test
    @DisplayName("CitaNoEncontradaException expone el citaId")
    void citaNoEncontradaExponeCitaId() {
        UUID citaId = UUID.randomUUID();
        CitaNoEncontradaException ex = new CitaNoEncontradaException(citaId);

        assertThat(ex.getCitaId()).isEqualTo(citaId);
        assertThat(ex.getMessage()).contains(citaId.toString());
    }

    @Test
    @DisplayName("PacienteNoEncontradoException expone el pacienteId")
    void pacienteNoEncontradoExponePacienteId() {
        UUID pacienteId = UUID.randomUUID();
        PacienteNoEncontradoException ex = new PacienteNoEncontradoException(pacienteId);

        assertThat(ex.getPacienteId()).isEqualTo(pacienteId);
        assertThat(ex.getMessage()).contains(pacienteId.toString());
    }

    @Test
    @DisplayName("MedicoNoEncontradoException expone el medicoId")
    void medicoNoEncontradoExponeMedicoId() {
        UUID medicoId = UUID.randomUUID();
        MedicoNoEncontradoException ex = new MedicoNoEncontradoException(medicoId);

        assertThat(ex.getMedicoId()).isEqualTo(medicoId);
        assertThat(ex.getMessage()).contains(medicoId.toString());
    }

    @Test
    @DisplayName("FranjaNoEncontradaException expone el franjaId")
    void franjaNoEncontradaExponeFranjaId() {
        UUID franjaId = UUID.randomUUID();
        FranjaNoEncontradaException ex = new FranjaNoEncontradaException(franjaId);

        assertThat(ex.getFranjaId()).isEqualTo(franjaId);
        assertThat(ex.getMessage()).contains(franjaId.toString());
    }
}
