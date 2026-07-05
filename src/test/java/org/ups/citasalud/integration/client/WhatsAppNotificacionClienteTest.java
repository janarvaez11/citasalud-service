package org.ups.citasalud.integration.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.EstadoCita;
import org.ups.citasalud.domain.model.Paciente;
import org.ups.citasalud.domain.port.CitaRepositorio;
import org.ups.citasalud.infrastructure.client.WhatsAppNotificacionCliente;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("WhatsAppNotificacionCliente — pruebas de integración con WireMock")
class WhatsAppNotificacionClienteTest {

    private WireMockServer wireMock;
    @Mock
    private CitaRepositorio citaRepositorio;

    private WhatsAppNotificacionCliente cliente;

    private final Cita cita = new Cita(
            UUID.fromString("b1000000-0000-0000-0000-000000000001"),
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            LocalDateTime.of(2026, 7, 15, 9, 0),
            LocalDateTime.of(2026, 7, 15, 9, 20),
            EstadoCita.CONFIRMADA, Instant.now(), false);

    private final Paciente paciente = new Paciente(
            UUID.randomUUID(), "Juan Pérez", "+573001234567");

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(wireMockConfig().dynamicPort());
        wireMock.start();
        WireMock.configureFor(wireMock.port());
        cliente = new WhatsAppNotificacionCliente(
                "http://localhost:" + wireMock.port(),
                citaRepositorio);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    @DisplayName("Dado endpoint disponible, cuando se envía confirmación, entonces realiza POST al endpoint")
    void dadoEndpointDisponible_cuandoSeEnviaConfirmacion_entoncesRealizaPost() {
        wireMock.stubFor(post(urlEqualTo("/send")).willReturn(ok()));

        cliente.enviarConfirmacion(cita, paciente);

        wireMock.verify(1, postRequestedFor(urlEqualTo("/send")));
    }

    @Test
    @DisplayName("Cuando se agotan los reintentos, el método de recuperación marca la notificación como fallida")
    void cuandoSeAgotanReintentos_recuperarFalloMarcaNotificacionFallida() {
        // @Recover se invoca por Spring AOP en producción; aquí lo probamos directamente
        // para verificar que la lógica de recuperación llama a marcarNotificacionFallida.
        RestClientException ex = new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR);

        cliente.recuperarFalloNotificacion(ex, cita, paciente);

        verify(citaRepositorio).marcarNotificacionFallida(cita.getId());
    }
}
