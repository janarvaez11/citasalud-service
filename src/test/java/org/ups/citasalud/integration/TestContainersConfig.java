package org.ups.citasalud.integration;

import org.flywaydb.core.Flyway;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

// NOTA: el contenedor NO se anota con @Container a propósito (patrón "singleton container"
// de Testcontainers). Con @Container, la extensión JUnit detiene el contenedor al terminar
// CADA clase de prueba que extiende esta base, aunque el campo static es compartido por todas
// las subclases — esto provocaba que las clases de integración que corrían después de la
// primera perdieran la conexión (puerto ya no válido tras el stop). El ciclo de vida se
// gestiona manualmente abajo: se arranca una sola vez y vive hasta que termina la JVM de test.
@Testcontainers(disabledWithoutDocker = true)
public abstract class TestContainersConfig {

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:15-alpine")
                    .withDatabaseName("citasalud_test")
                    .withUsername("test")
                    .withPassword("test");

    private static boolean migrado = false;

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        try {
            DockerClientFactory.instance().client();
        } catch (Exception e) {
            return;
        }

        if (!POSTGRES.isRunning()) {
            POSTGRES.start();
        }

        migrarBaseSiHaceFalta();

        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    private static synchronized void migrarBaseSiHaceFalta() {
        if (migrado) {
            return;
        }

        Flyway.configure()
                .dataSource(
                        POSTGRES.getJdbcUrl(),
                        POSTGRES.getUsername(),
                        POSTGRES.getPassword()
                )
                .locations(
                        "classpath:db/migration",
                        "classpath:db/data",
                        "classpath:db"
                )
                .load()
                .migrate();

        migrado = true;
    }
}