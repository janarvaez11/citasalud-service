package org.ups.citasalud.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.Medico;
import org.ups.citasalud.domain.port.MedicoRepositorio;
import org.ups.citasalud.infrastructure.persistence.entity.MedicoEntidad;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
interface MedicoJpaRepository extends JpaRepository<MedicoEntidad, UUID> {
    List<MedicoEntidad> findByDisponibleEnLineaTrue();
    List<MedicoEntidad> findByDisponibleEnLineaTrueAndEspecialidadContainingIgnoreCase(String especialidad);
}

@Service
public class MedicoRepositorioJpa implements MedicoRepositorio {

    private final MedicoJpaRepository jpa;

    public MedicoRepositorioJpa(MedicoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Medico> listarDisponibles(String especialidadFiltro) {
        List<MedicoEntidad> entidades = (especialidadFiltro == null || especialidadFiltro.isBlank())
                ? jpa.findByDisponibleEnLineaTrue()
                : jpa.findByDisponibleEnLineaTrueAndEspecialidadContainingIgnoreCase(especialidadFiltro);
        return entidades.stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public Optional<Medico> buscarPorId(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    private Medico toDomain(MedicoEntidad e) {
        return new Medico(e.getId(), e.getNombre(), e.getEspecialidad(), e.isDisponibleEnLinea());
    }
}
