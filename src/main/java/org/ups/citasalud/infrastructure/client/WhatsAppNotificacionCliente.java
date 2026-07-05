package org.ups.citasalud.infrastructure.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.ups.citasalud.domain.model.Cita;
import org.ups.citasalud.domain.model.Paciente;
import org.ups.citasalud.domain.port.CitaRepositorio;
import org.ups.citasalud.domain.port.NotificacionServicio;

import java.net.http.HttpClient;
import java.util.Map;

@Service
public class WhatsAppNotificacionCliente implements NotificacionServicio {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppNotificacionCliente.class);

    private final RestClient restClient;
    private final CitaRepositorio citaRepositorio;

    public WhatsAppNotificacionCliente(
            @Value("${notificacion.whatsapp.url}") String whatsappUrl,
            CitaRepositorio citaRepositorio) {
        // Forzar HTTP/1.1 — Spring 7 usa JDK HttpClient que intenta HTTP/2 upgrade,
        // lo que WireMock y muchos endpoints de webhook rechazan con RST_STREAM.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        this.restClient = RestClient.builder()
                .baseUrl(whatsappUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
        this.citaRepositorio = citaRepositorio;
    }

    @Override
    @Retryable(
            retryFor = RestClientException.class,
            maxAttemptsExpression = "${notificacion.whatsapp.reintentos.max:3}",
            backoff = @Backoff(
                    delayExpression = "${notificacion.whatsapp.reintento.espera.ms:10000}",
                    multiplier = 2.0))
    public void enviarConfirmacion(Cita cita, Paciente paciente) {
        Map<String, Object> cuerpo = Map.of(
                "numero", paciente.getNumeroWhatsApp() != null ? paciente.getNumeroWhatsApp() : "",
                "citaId", cita.getId().toString(),
                "fechaHoraInicio", cita.getFechaHoraInicio().toString(),
                "medico", cita.getMedicoId().toString(),
                "paciente", paciente.getNombre());

        restClient.post()
                .uri("/send")
                .body(cuerpo)
                .retrieve()
                .toBodilessEntity();

        log.info("Notificación WhatsApp enviada para cita {}", cita.getId());
    }

    @Recover
    public void recuperarFalloNotificacion(RestClientException ex, Cita cita, Paciente paciente) {
        log.warn("Agotados los reintentos de notificación WhatsApp para cita {}. Error: {}",
                cita.getId(), ex.getMessage());
        citaRepositorio.marcarNotificacionFallida(cita.getId());
    }
}
