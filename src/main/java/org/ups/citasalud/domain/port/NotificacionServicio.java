package org.ups.citasalud.domain.port;

import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.Paciente;

public interface NotificacionServicio {
    void enviarConfirmacion(Cita cita, Paciente paciente);
}
