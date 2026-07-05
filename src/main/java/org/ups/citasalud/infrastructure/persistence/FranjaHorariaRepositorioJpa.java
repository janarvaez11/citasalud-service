package org.ups.citasalud.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.EstadoFranja;
import org.ups.citasalud.domain.model.FranjaHoraria;
import org.ups.citasalud.domain.port.FranjaHorariaRepositorio;
import org.ups.citasalud.infrastructure.persistence.entity.FranjaHorariaEntidad;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
interface FranjaHorariaJpaRepository extends JpaRepository<FranjaHorariaEntidad, UUID> {

    @Query("SELECT f FROM FranjaHorariaEntidad f " +
           "WHERE f.medicoId = :medicoId " +
           "AND f.estado = 'LIBRE' " +
           "AND CAST(f.fechaHoraInicio AS LocalDate) >= :desde " +
           "AND CAST(f.fechaHoraInicio AS LocalDate) <= :hasta " +
           "ORDER BY f.fechaHoraInicio ASC")
    List<FranjaHorariaEntidad> findLibresByMedicoAndFechas(
            @Param("medicoId") UUID medicoId,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("SELECT f FROM FranjaHorariaEntidad f WHERE f.id = :id")
    Optional<FranjaHorariaEntidad> findByIdWithLock(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE FranjaHorariaEntidad f SET f.estado = :estado WHERE f.id = :id")
    void actualizarEstado(@Param("id") UUID id, @Param("estado") String estado);
}

@Service
public class FranjaHorariaRepositorioJpa implements FranjaHorariaRepositorio {

    private final FranjaHorariaJpaRepository jpa;

    public FranjaHorariaRepositorioJpa(FranjaHorariaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<FranjaHoraria> listarLibresPorMedicoYFechas(UUID medicoId, LocalDate desde, LocalDate hasta) {
        return jpa.findLibresByMedicoAndFechas(medicoId, desde, hasta).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<FranjaHoraria> buscarPorIdConBloqueo(UUID id) {
        return jpa.findByIdWithLock(id).map(this::toDomain);
    }

    @Override
    public void actualizarEstado(UUID id, EstadoFranja estado) {
        jpa.actualizarEstado(id, estado.name());
    }

    private FranjaHoraria toDomain(FranjaHorariaEntidad e) {
        return new FranjaHoraria(e.getId(), e.getMedicoId(),
                e.getFechaHoraInicio(), e.getFechaHoraFin(),
                EstadoFranja.valueOf(e.getEstado()));
    }
}
