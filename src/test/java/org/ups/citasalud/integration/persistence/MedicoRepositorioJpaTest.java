package org.ups.citasalud.integration.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.infrastructure.persistence.MedicoRepositorioJpa;
import org.ups.citasalud.integration.TestContainersConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("MedicoRepositorioJpa — pruebas de integración con TestContainers")
class MedicoRepositorioJpaTest extends TestContainersConfig {

    @Autowired
    private MedicoRepositorioJpa repositorio;

    @Test
    @DisplayName("Dado seed data cargado, cuando se listan disponibles, entonces retorna solo médicos con disponibleEnLinea=true")
    void dadoSeedData_cuandoSeListanDisponibles_entoncesRetornaMedicosDisponibles() {
        List<Medico> medicos = repositorio.listarDisponibles(null);

        assertThat(medicos).isNotEmpty();
        assertThat(medicos).allMatch(Medico::isDisponibleEnLinea);
    }

    @Test
    @DisplayName("Dado filtro de especialidad, cuando se lista, entonces filtra correctamente")
    void dadoFiltroEspecialidad_cuandoSeLista_entoncesFiltra() {
        List<Medico> medicos = repositorio.listarDisponibles("Medicina General");

        assertThat(medicos).isNotEmpty();
        assertThat(medicos).allMatch(m -> m.getEspecialidad().contains("Medicina General"));
    }
}
