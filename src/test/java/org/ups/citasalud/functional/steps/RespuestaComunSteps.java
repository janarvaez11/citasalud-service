package org.ups.citasalud.functional.steps;

import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps de aserción HTTP comunes a varios escenarios (reserva exitosa y franja ocupada),
 * centralizados aquí para evitar DuplicateStepDefinitionException entre clases de steps.
 */
public class RespuestaComunSteps {

    private final ContextoEscenario contexto;

    public RespuestaComunSteps(ContextoEscenario contexto) {
        this.contexto = contexto;
    }

    @Entonces("el sistema responde HTTP {int}")
    public void elSistemaRespondeHTTP(int statusCode) {
        assertThat(contexto.getRespuesta().statusCode()).isEqualTo(statusCode);
    }

    @Y("el cuerpo contiene el campo {string} igual a {string}")
    public void elCuerpoContieneElCampoIgualA(String campo, String valor) {
        assertThat(contexto.getRespuesta().jsonPath().getString(campo)).isEqualTo(valor);
    }

    @Y("el cuerpo contiene el campo {string}")
    public void elCuerpoContieneElCampo(String campo) {
        assertThat((Object) contexto.getRespuesta().jsonPath().get(campo)).isNotNull();
    }
}
