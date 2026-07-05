package org.ups.citasalud.functional.steps;

import io.cucumber.java.Before;
import io.cucumber.java.es.*;
import io.restassured.RestAssured;
import org.springframework.beans.factory.annotation.Value;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class ReservaCitaExitosaSteps {

    private static final UUID MEDICO_ID = UUID.fromString("c1000000-0000-0000-0000-000000000001");
    private static final UUID PACIENTE_ID = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID FRANJA_LIBRE_ID = UUID.fromString("d2000000-0000-0000-0000-000000000002");

    @Value("${local.server.port}")
    private int port;

    private final ContextoEscenario contexto;
    private UUID medicoId;
    private UUID pacienteId;
    private UUID franjaId;

    public ReservaCitaExitosaSteps(ContextoEscenario contexto) {
        this.contexto = contexto;
    }

    @Before
    public void setUp() {
        RestAssured.port = port;
        medicoId = MEDICO_ID;
        pacienteId = PACIENTE_ID;
        franjaId = FRANJA_LIBRE_ID;
    }

    @Dado("que existe un médico disponible con franjas libres")
    public void queExisteUnMedicoDisponibleConFranjasLibres() {
        // El médico de prueba ya está en R__datos_prueba.sql
    }

    @Y("existe un paciente con número de WhatsApp registrado")
    public void existeUnPacienteConNumeroDeWhatsAppRegistrado() {
        // El paciente de prueba ya está en R__datos_prueba.sql
    }

    @Cuando("el paciente realiza una solicitud POST a \\/api\\/v1\\/citas con el médico y una franja libre")
    public void elPacienteRealizaUnaSolicitudPOSTACoitasConElMedicoYUnaFranjaLibre() {
        Map<String, String> body = new HashMap<>();
        body.put("pacienteId", pacienteId.toString());
        body.put("medicoId", medicoId.toString());
        body.put("franjaHorariaId", franjaId.toString());

        contexto.setRespuesta(given()
                .contentType("application/json")
                .body(body)
                .when()
                .post("/api/v1/citas"));
    }

    @Cuando("el paciente reserva exitosamente una franja")
    public void elPacienteReservaExitosamenteUnaFranja() {
        elPacienteRealizaUnaSolicitudPOSTACoitasConElMedicoYUnaFranjaLibre();
    }

    // Un único step cubre ambos escenarios ("Y ..." y "Cuando ...") porque Cucumber matchea
    // steps por expresión, no por palabra clave Gherkin: dos métodos con el mismo texto
    // de step (aunque con distinta anotación @Y/@Cuando) producen DuplicateStepDefinitionException.
    @Y("se consulta GET \\/api\\/v1\\/medicos\\/\\{medicoId\\}\\/disponibilidad")
    public void seConsultaGETApiV1MedicosMedicoIdDisponibilidad() {
        contexto.setRespuesta(given()
                .queryParam("fechaDesde", java.time.LocalDate.now().toString())
                .when()
                .get("/api/v1/medicos/" + medicoId + "/disponibilidad"));
    }

    @Entonces("la franja reservada no aparece en la lista de disponibilidad")
    public void laFranjaReservadaNoApareceEnLaListaDeDisponibilidad() {
        assertThat(contexto.getRespuesta().statusCode()).isEqualTo(200);
        String body = contexto.getRespuesta().asString();
        assertThat(body).doesNotContain(franjaId.toString());
    }

    @Dado("que existe un médico con franjas en estado LIBRE y RESERVADA")
    public void queExisteUnMedicoConFranjasEnEstadoLIBREYRESERVADA() {
        // Médico de prueba tiene franja RESERVADA (d1) y franjas LIBRE (d2, d3, d4)
    }

    @Entonces("la respuesta HTTP es {int}")
    public void laRespuestaHTTPEs(int statusCode) {
        assertThat(contexto.getRespuesta().statusCode()).isEqualTo(statusCode);
    }

    @Y("solo se incluyen las franjas en estado LIBRE")
    public void soloSeIncluyenLasFranjasEnEstadoLIBRE() {
        assertThat(contexto.getRespuesta().statusCode()).isEqualTo(200);
        // La franja RESERVADA (d1) no debe aparecer
        String body = contexto.getRespuesta().asString();
        assertThat(body).doesNotContain("d1000000-0000-0000-0000-000000000001");
    }
}
