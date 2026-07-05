package org.ups.citasalud.domain.port;

import org.ups.citasalud.domain.model.Paciente;

import java.util.Optional;
import java.util.UUID;

public interface PacienteRepositorio {
    Optional<Paciente> buscarPorId(UUID id);
}
