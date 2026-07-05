package org.ups.citasalud.domain.port;

import org.ups.citasalud.domain.model.Cita;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CitaRepositorio {
    Cita guardar(Cita cita);
    Optional<Cita> buscarPorId(UUID id);
    void marcarNotificacionFallida(UUID citaId);
    List<Cita> buscarCitasSinNotificacion(int maxAntiguedadMinutos);
}
