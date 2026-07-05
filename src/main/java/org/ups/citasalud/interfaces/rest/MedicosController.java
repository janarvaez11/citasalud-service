package org.ups.citasalud.interfaces.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.ups.citasalud.application.usecase.ListarMedicosUseCase;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.interfaces.rest.api.MedicosApi;
import org.ups.citasalud.interfaces.rest.dto.MedicoResumen;

import java.util.List;

@RestController
public class MedicosController implements MedicosApi {

    private final ListarMedicosUseCase listarMedicosUseCase;

    public MedicosController(ListarMedicosUseCase listarMedicosUseCase) {
        this.listarMedicosUseCase = listarMedicosUseCase;
    }

    @Override
    public ResponseEntity<List<MedicoResumen>> listarMedicos(String especialidad) {
        List<MedicoResumen> resultado = listarMedicosUseCase.ejecutar(especialidad)
                .stream().map(this::toDto).toList();
        return ResponseEntity.ok(resultado);
    }

    private MedicoResumen toDto(Medico m) {
        MedicoResumen dto = new MedicoResumen();
        dto.setId(m.getId());
        dto.setNombre(m.getNombre());
        dto.setEspecialidad(m.getEspecialidad());
        return dto;
    }
}
