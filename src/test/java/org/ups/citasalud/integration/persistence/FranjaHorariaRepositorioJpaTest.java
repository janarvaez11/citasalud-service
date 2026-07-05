package org.ups.citasalud.integration.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.ups.citasalud.domain.model.FranjaHoraria;
import org.ups.citasalud.infrastructure.persistence.FranjaHorariaRepositorioJpa;
import org.ups.citasalud.integration.TestContainersConfig;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// @Transactional: buscarPorIdConBloqueo usa un lock pesimista (SELECT ... FOR UPDATE) que
// requiere una transacción activa; en producción la aporta @Transactional de ReservarCitaUseCase.
@Transactional
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("FranjaHorariaRepositorioJpa — pruebas de integración con TestContainers")
class FranjaHorariaRepositorioJpaTest extends TestContainersConfig {

    @Autowired
    private FranjaHorariaRepositorioJpa repositorio;

    private static final UUID MEDICO_PRUEBA_ID = UUID.fromString("c1000000-0000-0000-0000-000000000001");
    private static final UUID FRANJA_LIBRE_ID = UUID.fromString("d2000000-0000-0000-0000-000000000002");

    @Test
    @DisplayName("Dado médico con franjas libres, cuando se listan, entonces retorna solo las LIBRE")
    void dadoMedicoConFranjasLibres_cuandoSeListan_entoncesRetornaSoloLibres() {
        List<FranjaHoraria> franjas = repositorio.listarLibresPorMedicoYFechas(
                MEDICO_PRUEBA_ID,
                LocalDate.now(),
                LocalDate.now().plusDays(7));

        assertThat(franjas).isNotEmpty();
        assertThat(franjas).noneMatch(f ->
                f.getEstado().name().equals("RESERVADA") || f.getEstado().name().equals("BLOQUEADA"));
    }

    @Test
    @DisplayName("Dado franjaId existente, cuando se busca con bloqueo, entonces retorna la franja")
    void dadoFranjaIdExistente_cuandoSeBuscaConBloqueo_entoncesRetornaFranja() {
        Optional<FranjaHoraria> franja = repositorio.buscarPorIdConBloqueo(FRANJA_LIBRE_ID);

        assertThat(franja).isPresent();
        assertThat(franja.get().getId()).isEqualTo(FRANJA_LIBRE_ID);
    }
}
