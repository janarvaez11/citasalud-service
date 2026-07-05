package org.ups.citasalud.functional.steps;

import io.cucumber.spring.ScenarioScope;
import io.restassured.response.Response;
import org.springframework.stereotype.Component;

/**
 * Estado HTTP compartido entre clases de step definitions dentro del mismo escenario Cucumber.
 * Instancia nueva por escenario (ScenarioScope de cucumber-spring).
 */
@Component
@ScenarioScope
public class ContextoEscenario {

    private Response respuesta;

    public Response getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(Response respuesta) {
        this.respuesta = respuesta;
    }
}
