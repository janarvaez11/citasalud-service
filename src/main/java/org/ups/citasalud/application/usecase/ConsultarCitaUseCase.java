package org.ups.citasalud.application.usecase;

import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.CitaNoEncontradaException;
import org.ups.citasalud.domain.port.CitaRepositorio;

import java.util.UUID;

@Service
public class ConsultarCitaUseCase {

    private final CitaRepositorio citaRepositorio;

    public ConsultarCitaUseCase(CitaRepositorio citaRepositorio) {
        this.citaRepositorio = citaRepositorio;
    }

    public Cita ejecutar(UUID citaId) {
        return citaRepositorio.buscarPorId(citaId)
                .orElseThrow(() -> new CitaNoEncontradaException(citaId));
    }
}
