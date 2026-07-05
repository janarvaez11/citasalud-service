package org.ups.citasalud.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.EstadoCita;
import org.ups.citasalud.domain.port.CitaRepositorio;
import org.ups.citasalud.infrastructure.persistence.entity.CitaEntidad;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
interface CitaJpaRepository extends JpaRepository<CitaEntidad, UUID> {

    @Modifying
    @Query("UPDATE CitaEntidad c SET c.notificacionWhatsAppEnviada = false WHERE c.id = :id")
    void marcarNotificacionFallida(@Param("id") UUID id);

    @Query("SELECT c FROM CitaEntidad c " +
           "WHERE c.notificacionWhatsAppEnviada = false " +
           "AND c.estado = 'CONFIRMADA' " +
           "AND c.fechaReserva >= :desde")
    List<CitaEntidad> findCitasSinNotificacion(@Param("desde") Instant desde);
}

@Service
public class CitaRepositorioJpa implements CitaRepositorio {

    private final CitaJpaRepository jpa;

    public CitaRepositorioJpa(CitaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Cita guardar(Cita cita) {
        try {
            CitaEntidad entidad = toEntity(cita);

            // saveAndFlush fuerza a PostgreSQL a validar el índice único aquí,
            // dentro del repositorio, y no al final de la transacción.
            return toDomain(jpa.saveAndFlush(entidad));

        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            if (esDuplicadoDeFranjaActiva(ex)) {
                throw new org.ups.citasalud.domain.model.FranjaNoDisponibleException(
                        cita.getFranjaHorariaId(),
                        cita.getMedicoId(),
                        cita.getFechaHoraInicio()
                );
            }

            throw ex;
        }
    }

    private boolean esDuplicadoDeFranjaActiva(Throwable ex) {
        Throwable actual = ex;

        while (actual != null) {
            String mensaje = actual.getMessage();

            if (mensaje != null && mensaje.contains("uq_franja_activa")) {
                return true;
            }

            actual = actual.getCause();
        }

        return false;
    }
    @Override
    public Optional<Cita> buscarPorId(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional
    public void marcarNotificacionFallida(UUID citaId) {
        jpa.marcarNotificacionFallida(citaId);
    }

    @Override
    public List<Cita> buscarCitasSinNotificacion(int maxAntiguedadMinutos) {
        Instant desde = Instant.now().minusSeconds((long) maxAntiguedadMinutos * 60);
        return jpa.findCitasSinNotificacion(desde).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private CitaEntidad toEntity(Cita c) {
        CitaEntidad e = new CitaEntidad();
        e.setId(c.getId());
        e.setPacienteId(c.getPacienteId());
        e.setMedicoId(c.getMedicoId());
        e.setFranjaHorariaId(c.getFranjaHorariaId());
        e.setFechaHoraInicio(c.getFechaHoraInicio());
        e.setFechaHoraFin(c.getFechaHoraFin());
        e.setEstado(c.getEstado().name());
        e.setFechaReserva(c.getFechaReserva() != null ? c.getFechaReserva() : Instant.now());
        e.setNotificacionWhatsAppEnviada(c.isNotificacionWhatsAppEnviada());
        return e;
    }

    private Cita toDomain(CitaEntidad e) {
        return new Cita(e.getId(), e.getPacienteId(), e.getMedicoId(), e.getFranjaHorariaId(),
                e.getFechaHoraInicio(), e.getFechaHoraFin(),
                EstadoCita.valueOf(e.getEstado()), e.getFechaReserva(),
                e.isNotificacionWhatsAppEnviada());
    }
}
