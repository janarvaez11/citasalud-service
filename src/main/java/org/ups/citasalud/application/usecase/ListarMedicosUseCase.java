package org.ups.citasalud.application.usecase;

import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.domain.port.MedicoRepositorio;

import java.util.List;

@Service
public class ListarMedicosUseCase {

    private final MedicoRepositorio medicoRepositorio;

    public ListarMedicosUseCase(MedicoRepositorio medicoRepositorio) {
        this.medicoRepositorio = medicoRepositorio;
    }

    public List<Medico> ejecutar(String especialidadFiltro) {
        return medicoRepositorio.listarDisponibles(especialidadFiltro);
    }
}
