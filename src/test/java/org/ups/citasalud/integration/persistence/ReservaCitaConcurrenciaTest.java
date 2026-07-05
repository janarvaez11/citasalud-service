package org.ups.citasalud.integration.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.ups.citasalud.application.usecase.ReservarCitaUseCase;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.FranjaNoDisponibleException;
import org.ups.citasalud.integration.TestContainersConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("ReservaCitaConcurrencia — prueba de integración de exclusión mutua")
class ReservaCitaConcurrenciaTest extends TestContainersConfig {

    @Autowired
    private ReservarCitaUseCase reservarCitaUseCase;

    private static final UUID PACIENTE_1 = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID PACIENTE_2 = UUID.fromString("b3000000-0000-0000-0000-000000000003");
    private static final UUID MEDICO_ID = UUID.fromString("c1000000-0000-0000-0000-000000000001");
    private static final UUID FRANJA_LIBRE_ID = UUID.fromString("d4000000-0000-0000-0000-000000000004");

    @Test
    @DisplayName("Dado dos pacientes, cuando reservan la misma franja simultáneamente, entonces exactamente uno tiene éxito")
    void dadoDosPacientes_cuandoReservanMismaFranjaSimultaneamente_entoncesExactamenteUnoTieneExito()
            throws InterruptedException {
        AtomicInteger exitosos = new AtomicInteger(0);
        AtomicInteger conflictos = new AtomicInteger(0);
        List<Exception> otrosErrores = new ArrayList<>();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CyclicBarrier barrera = new CyclicBarrier(2);

        List<Future<?>> futuros = List.of(
                executor.submit(() -> intentarReserva(PACIENTE_1, FRANJA_LIBRE_ID,
                        barrera, exitosos, conflictos, otrosErrores)),
                executor.submit(() -> intentarReserva(PACIENTE_2, FRANJA_LIBRE_ID,
                        barrera, exitosos, conflictos, otrosErrores)));

        for (Future<?> f : futuros) {
            try { f.get(10, TimeUnit.SECONDS); } catch (ExecutionException | TimeoutException ignored) {}
        }
        executor.shutdown();

        assertThat(otrosErrores).isEmpty();
        assertThat(exitosos.get()).isEqualTo(1);
        assertThat(conflictos.get()).isEqualTo(1);
    }

    private void intentarReserva(UUID pacienteId, UUID franjaId,
                                  CyclicBarrier barrera, AtomicInteger exitosos,
                                  AtomicInteger conflictos, List<Exception> otrosErrores) {
        try {
            barrera.await();
            Cita cita = reservarCitaUseCase.ejecutar(pacienteId, MEDICO_ID, franjaId);
            if (cita != null) exitosos.incrementAndGet();
        } catch (FranjaNoDisponibleException ex) {
            conflictos.incrementAndGet();
        } catch (Exception ex) {
            synchronized (otrosErrores) { otrosErrores.add(ex); }
        }
    }
}
