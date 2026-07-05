package org.ups.citasalud.unit.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.ups.citasalud.application.usecase.ListarMedicosUseCase;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.interfaces.rest.MedicosController;
import org.ups.citasalud.interfaces.rest.dto.MedicoResumen;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MedicosController — pruebas unitarias")
class MedicosControllerTest {

    @Mock
    private ListarMedicosUseCase listarMedicosUseCase;

    @Test
    @DisplayName("Dado médicos disponibles, cuando se listan, entonces retorna 200 con el resumen mapeado")
    void dadoMedicosDisponibles_cuandoSeListan_entoncesRetorna200ConResumen() {
        MedicosController controller = new MedicosController(listarMedicosUseCase);
        UUID medicoId = UUID.randomUUID();
        Medico medico = new Medico(medicoId, "Dra. Ana García", "Medicina General", true);
        when(listarMedicosUseCase.ejecutar("General")).thenReturn(List.of(medico));

        ResponseEntity<List<MedicoResumen>> respuesta = controller.listarMedicos("General");

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).hasSize(1);
        MedicoResumen dto = respuesta.getBody().get(0);
        assertThat(dto.getId()).isEqualTo(medicoId);
        assertThat(dto.getNombre()).isEqualTo("Dra. Ana García");
        assertThat(dto.getEspecialidad()).isEqualTo("Medicina General");
    }

    @Test
    @DisplayName("Dado ningún médico disponible, cuando se listan, entonces retorna 200 con lista vacía")
    void dadoNingunMedicoDisponible_cuandoSeListan_entoncesRetornaListaVacia() {
        MedicosController controller = new MedicosController(listarMedicosUseCase);
        when(listarMedicosUseCase.ejecutar(null)).thenReturn(List.of());

        ResponseEntity<List<MedicoResumen>> respuesta = controller.listarMedicos(null);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).isEmpty();
    }
}
