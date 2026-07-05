package org.ups.citasalud.unit.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.citasalud.application.usecase.ListarMedicosUseCase;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.domain.port.MedicoRepositorio;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListarMedicosUseCase — pruebas unitarias BDD")
class ListarMedicosUseCaseTest {

    @Mock
    private MedicoRepositorio medicoRepositorio;

    private ListarMedicosUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new ListarMedicosUseCase(medicoRepositorio);
    }

    @Test
    @DisplayName("Dado que existen médicos disponibles, cuando se lista sin filtro, entonces retorna todos disponibles")
    void dadoMedicosDisponibles_cuandoSinFiltro_entoncesRetornaTodos() {
        List<Medico> medicos = List.of(
                new Medico(UUID.randomUUID(), "Dra. Ana García", "Medicina General", true),
                new Medico(UUID.randomUUID(), "Dr. Carlos Martínez", "Pediatría", true));
        when(medicoRepositorio.listarDisponibles(null)).thenReturn(medicos);

        List<Medico> resultado = useCase.ejecutar(null);

        assertThat(resultado).hasSize(2);
        verify(medicoRepositorio).listarDisponibles(null);
    }

    @Test
    @DisplayName("Dado filtro de especialidad, cuando se lista, entonces delega el filtro al repositorio")
    void dadoFiltroEspecialidad_cuandoSeLista_entoncesFiltraCorrectamente() {
        String especialidad = "Pediatría";
        List<Medico> medicos = List.of(
                new Medico(UUID.randomUUID(), "Dr. Carlos Martínez", "Pediatría", true));
        when(medicoRepositorio.listarDisponibles(especialidad)).thenReturn(medicos);

        List<Medico> resultado = useCase.ejecutar(especialidad);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getEspecialidad()).isEqualTo("Pediatría");
        verify(medicoRepositorio).listarDisponibles(especialidad);
    }
}
