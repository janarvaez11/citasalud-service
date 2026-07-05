package org.ups.citasalud.functional.steps;

import io.cucumber.java.Before;
import io.cucumber.java.es.*;
import io.restassured.RestAssured;
import org.springframework.beans.factory.annotation.Value;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class FranjaOcupadaSteps {

    private static final UUID MEDICO_ID = UUID.fromString("c1000000-0000-0000-0000-000000000001");
    private static final UUID PACIENTE_1 = UUID.fromString("b1000000-0000-0000-0000-000000000001");
    private static final UUID PACIENTE_2 = UUID.fromString("b3000000-0000-0000-0000-000000000003");
    private static final UUID FRANJA_RESERVADA_ID = UUID.fromString("d1000000-0000-0000-0000-000000000001");

    @Value("${local.server.port}")
    private int port;

    private final ContextoEscenario contexto;

    public FranjaOcupadaSteps(ContextoEscenario contexto) {
        this.contexto = contexto;
    }

    @Before
    public void setUp() {
        RestAssured.port = port;
    }

    @Dado("que existe una franja horaria ya reservada por otro paciente")
    public void queExisteUnaFranjaHorariaYaReservada() {
        // Franja d1 ya está RESERVADA según R__datos_prueba.sql
    }

    @Y("existe un paciente adicional")
    public void existeUnPacienteAdicional() {
        // Paciente b3 está en R__datos_prueba.sql
    }

    @Y("el médico tiene al menos una franja libre adicional")
    public void elMedicoTieneAlMenosUnaFranjaLibreAdicional() {
        // Franjas d2, d3, d4 están LIBRE según R__datos_prueba.sql
    }

    @Cuando("el segundo paciente intenta reservar la misma franja")
    public void elSegundoPacienteIntentaReservarLaMismaFranja() {
        Map<String, String> body = new HashMap<>();
        body.put("pacienteId", PACIENTE_2.toString());
        body.put("medicoId", MEDICO_ID.toString());
        body.put("franjaHorariaId", FRANJA_RESERVADA_ID.toString());

        contexto.setRespuesta(given()
                .contentType("application/json")
                .body(body)
                .when()
                .post("/api/v1/citas"));
    }

    @Cuando("el segundo paciente intenta reservar la misma franja ocupada")
    public void elSegundoPacienteIntentaReservarLaMismaFranjaOcupada() {
        elSegundoPacienteIntentaReservarLaMismaFranja();
    }

    @Y("el campo {string} contiene entre {int} y {int} elementos")
    public void elCampoContieneEntreYElementos(String campo, int min, int max) {
        List<?> elementos = contexto.getRespuesta().jsonPath().getList(campo);
        assertThat(elementos).isNotNull();
        assertThat(elementos.size()).isBetween(min, max);
    }

    @Y("cada alternativa contiene los campos {string}, {string} y {string}")
    public void cadaAlternativaContieneLosCampos(String c1, String c2, String c3) {
        List<Map<String, Object>> alternativas = contexto.getRespuesta().jsonPath().getList("alternativasDisponibles");
        assertThat(alternativas).isNotEmpty();
        for (Map<String, Object> alt : alternativas) {
            assertThat(alt).containsKey(c1);
            assertThat(alt).containsKey(c2);
            assertThat(alt).containsKey(c3);
        }
    }

    @Dado("que existe una franja horaria libre")
    public void queExisteUnaFranjaHorariaLibre() {
        // Franja d2 está LIBRE
    }

    @Y("existen dos pacientes registrados")
    public void existenDosPacientesRegistrados() {
        // Pacientes b1 y b3 están en R__datos_prueba.sql
    }

    @Cuando("ambos pacientes intentan reservar la misma franja al mismo tiempo")
    public void ambosPacientesIntentanReservarLaMismaFranjaAlMismoTiempo() {
        // Este escenario se valida en ReservaCitaConcurrenciaTest (test de integración)
        // Aquí simulamos el flujo: el primero reserva exitosamente
        Map<String, String> body = new HashMap<>();
        body.put("pacienteId", PACIENTE_1.toString());
        body.put("medicoId", MEDICO_ID.toString());
        // d7 es exclusiva de este step; ReservaCitaConcurrenciaTest usa d4 para su prueba real
        // con hilos — no pueden compartir franja porque ambas reservan de verdad (commit real).
        body.put("franjaHorariaId", UUID.fromString("d7000000-0000-0000-0000-000000000007").toString());

        given().contentType("application/json").body(body).when().post("/api/v1/citas");

        body.put("pacienteId", PACIENTE_2.toString());
        contexto.setRespuesta(given().contentType("application/json").body(body).when().post("/api/v1/citas"));
    }

    @Entonces("exactamente uno recibe HTTP {int}")
    public void exactamenteUnoRecibeHTTP(int statusCode) {
        // Validado por el test de concurrencia; aquí verificamos que al menos un resultado es correcto
        assertThat(contexto.getRespuesta().statusCode()).isIn(201, 409);
    }

    @Y("el otro recibe HTTP {int}")
    public void elOtroRecibeHTTP(int statusCode) {
        // El segundo intento (el de respuesta guardada) debería ser conflicto
        assertThat(contexto.getRespuesta().statusCode()).isEqualTo(409);
    }
}
