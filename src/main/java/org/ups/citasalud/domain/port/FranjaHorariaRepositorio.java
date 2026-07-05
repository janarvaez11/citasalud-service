package org.ups.citasalud.domain.port;

import org.ups.citasalud.domain.model.EstadoFranja;
import org.ups.citasalud.domain.model.FranjaHoraria;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FranjaHorariaRepositorio {
    List<FranjaHoraria> listarLibresPorMedicoYFechas(UUID medicoId, LocalDate desde, LocalDate hasta);
    Optional<FranjaHoraria> buscarPorIdConBloqueo(UUID id);
    void actualizarEstado(UUID id, EstadoFranja estado);
}
