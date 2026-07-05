package org.ups.citasalud.interfaces.rest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.ups.citasalud.application.usecase.ConsultarDisponibilidadUseCase;
import org.ups.citasalud.domain.model.*;
import org.ups.citasalud.interfaces.rest.dto.ErrorFranjaNoDisponible;
import org.ups.citasalud.interfaces.rest.dto.ErrorRespuesta;
import org.ups.citasalud.interfaces.rest.dto.FranjaHorariaDisponible;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@RestControllerAdvice
public class ManejadorExcepcionesGlobal {

    private final ConsultarDisponibilidadUseCase consultarDisponibilidadUseCase;

    public ManejadorExcepcionesGlobal(ConsultarDisponibilidadUseCase consultarDisponibilidadUseCase) {
        this.consultarDisponibilidadUseCase = consultarDisponibilidadUseCase;
    }

    @ExceptionHandler(MedicoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> manejarMedicoNoEncontrado(MedicoNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorRespuesta("MEDICO_NO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(FranjaNoEncontradaException.class)
    public ResponseEntity<ErrorRespuesta> manejarFranjaNoEncontrada(FranjaNoEncontradaException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorRespuesta("FRANJA_NO_ENCONTRADA", ex.getMessage()));
    }

    @ExceptionHandler(CitaNoEncontradaException.class)
    public ResponseEntity<ErrorRespuesta> manejarCitaNoEncontrada(CitaNoEncontradaException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorRespuesta("CITA_NO_ENCONTRADA", ex.getMessage()));
    }

    @ExceptionHandler(PacienteNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> manejarPacienteNoEncontrado(PacienteNoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorRespuesta("PACIENTE_NO_ENCONTRADO", ex.getMessage()));
    }

    @ExceptionHandler(FranjaNoDisponibleException.class)
    public ResponseEntity<ErrorFranjaNoDisponible> manejarFranjaNoDisponible(FranjaNoDisponibleException ex) {
        List<FranjaHorariaDisponible> alternativas =
                obtenerAlternativas(ex.getMedicoId(), ex.getFechaHoraFranjaSolicitada());

        ErrorFranjaNoDisponible error = new ErrorFranjaNoDisponible();
        error.setCodigo("FRANJA_NO_DISPONIBLE");
        error.setMensaje("La franja horaria seleccionada ya no está disponible. Por favor, elija otra franja.");
        error.setDetalle("Franja " + ex.getFranjaId() + " no disponible");
        error.setAlternativasDisponibles(alternativas);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> manejarParametrosInvalidos(MethodArgumentNotValidException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorRespuesta("PARAMETROS_INVALIDOS", "Los datos de la solicitud no son válidos."));
    }

    private List<FranjaHorariaDisponible> obtenerAlternativas(
            java.util.UUID medicoId, LocalDateTime fechaHora) {
        try {
            return consultarDisponibilidadUseCase
                    .buscarAlternativas(medicoId, fechaHora, 3)
                    .stream()
                    .map(f -> {
                        FranjaHorariaDisponible dto = new FranjaHorariaDisponible();
                        dto.setId(f.getId());
                        dto.setFechaHoraInicio(f.getFechaHoraInicio().atOffset(ZoneOffset.UTC));
                        dto.setFechaHoraFin(f.getFechaHoraFin().atOffset(ZoneOffset.UTC));
                        return dto;
                    })
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private ErrorRespuesta errorRespuesta(String codigo, String mensaje) {
        ErrorRespuesta error = new ErrorRespuesta();
        error.setCodigo(codigo);
        error.setMensaje(mensaje);
        return error;
    }
}
