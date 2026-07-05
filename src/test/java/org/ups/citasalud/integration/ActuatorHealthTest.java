package org.ups.citasalud.integration;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * RF-008 (spec.md): "El sistema DEBE estar disponible para recibir reservas las 24 horas
 * del día, los 7 días de la semana".
 *
 * Esta prueba NO demuestra un SLA de uptime 24/7 en producción — eso requiere monitoreo
 * externo continuo, no una suite que corre una vez. Lo que sí verifica, de forma real y
 * repetible, es la disponibilidad técnica/readiness del servicio: la aplicación arranca con
 * su configuración de producción (perfil "test"), se conecta a una base de datos PostgreSQL
 * real (TestContainers, no un mock), y expone un endpoint de salud que reporta tanto el
 * proceso como su dependencia crítica (la base de datos) como operativos. Ver
 * docs/quality/rf-008-disponibilidad.md para el detalle de qué cubre y qué no.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("RF-008 — Disponibilidad técnica/readiness del servicio (GET /actuator/health)")
class ActuatorHealthTest extends TestContainersConfig {

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    @DisplayName("RF-008: GET /actuator/health responde 200 con status UP y la base de datos "
            + "(dependencia crítica) también UP — evidencia de disponibilidad técnica, no de SLA productivo")
    void rf008_healthEndpoint_respondeUp_conBaseDeDatosOperativa() {
        given()
            .when()
            .get("/actuator/health")
            .then()
            .statusCode(200)
            .body("status", equalTo("UP"))
            .body("components.db.status", equalTo("UP"));
    }
}
