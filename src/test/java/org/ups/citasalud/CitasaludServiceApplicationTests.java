package org.ups.citasalud;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.ups.citasalud.integration.TestContainersConfig;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("CitasaludService — carga de contexto Spring")
class CitasaludServiceApplicationTests extends TestContainersConfig {

    @Test
    @DisplayName("El contexto de Spring Boot carga correctamente")
    void contextLoads() {
    }
}
