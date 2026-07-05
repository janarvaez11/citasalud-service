package org.ups.citasalud.domain.port;

import org.ups.citasalud.domain.model.Medico;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicoRepositorio {
    List<Medico> listarDisponibles(String especialidadFiltro);
    Optional<Medico> buscarPorId(UUID id);
}
