package org.ups.citasalud.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.ups.citasalud.domain.model.Paciente;
import org.ups.citasalud.domain.port.PacienteRepositorio;
import org.ups.citasalud.infrastructure.persistence.entity.PacienteEntidad;

import java.util.Optional;
import java.util.UUID;

@Repository
interface PacienteJpaRepository extends JpaRepository<PacienteEntidad, UUID> {}

@Service
public class PacienteRepositorioJpa implements PacienteRepositorio {

    private final PacienteJpaRepository jpa;

    public PacienteRepositorioJpa(PacienteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Paciente> buscarPorId(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    private Paciente toDomain(PacienteEntidad e) {
        return new Paciente(e.getId(), e.getNombre(), e.getNumeroWhatsApp());
    }
}
