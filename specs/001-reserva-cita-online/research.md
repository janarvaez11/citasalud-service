# Investigación: Reserva de Cita en Línea 24/7

**Fecha**: 2026-06-29
**Funcionalidad**: US-01 · Reserva de cita en línea 24/7

## Decisiones Tecnológicas

### 1. Lenguaje y plataforma base

**Decisión**: Java 21 + Spring Boot 3.3.x

**Justificación**:
- Java 21 es la versión LTS más reciente con soporte extendido; incluye Virtual Threads
  (Project Loom) que optimiza la concurrencia de peticiones I/O-bound sin cambiar el modelo
  de programación.
- Spring Boot 3.3 es la versión estable actual con soporte nativo para Java 21 y
  compatible con GraalVM Native Image si se requiere startup rápido en contenedores.
- El nombre del paquete en la constitución (`com.intelligentidea.citasalud`) y el nombre
  del proyecto (`citasalud-service`) confirman que el ecosistema Java es el elegido.

**Alternativas consideradas**:
- Quarkus: buena opción para native, pero menor ecosistema de plugins empresariales.
- Micronaut: similar beneficio de arranque rápido, pero la madurez del ecosistema Spring
  para JPA + openapi-generator supera las ventajas en este contexto.

---

### 2. Generación de API desde OpenAPI

**Decisión**: openapi-generator-maven-plugin 7.x con generador `spring`

**Justificación**:
- La constitución (Principio IV) exige que los contratos OpenAPI sean la fuente de verdad y
  que las interfaces se generen automáticamente.
- El generador `spring` produce interfaces anotadas con `@RequestMapping` que el controlador
  implementa; el código generado reside en `target/` y no se commitea.
- Se configura con `interfaceOnly=true` para generar solo la interfaz, no la implementación.
- Se usa `delegatePattern=false` para mantener el modelo más simple (el controlador implementa
  directamente la interfaz generada).

**Configuración clave en pom.xml**:
```xml
<generateApiTests>false</generateApiTests>  <!-- Las pruebas se escriben manualmente en BDD -->
<generateModelTests>false</generateModelTests>
<modelPackage>com.intelligentidea.citasalud.interfaces.rest.dto</modelPackage>
<apiPackage>com.intelligentidea.citasalud.interfaces.rest.api</apiPackage>
```

**Clases excluidas de JaCoCo** (código generado):
```xml
<exclude>com/intelligentidea/citasalud/interfaces/rest/dto/**</exclude>
<exclude>com/intelligentidea/citasalud/interfaces/rest/api/**</exclude>
```

---

### 3. Pruebas BDD

**Decisión**: Cucumber 7.x + JUnit 5 (Vintage Engine) + Mockito 5.x + TestContainers

**Justificación**:
- Cucumber es el estándar de facto para BDD en Java; integra directamente con JUnit 5.
- Los archivos `.feature` en español permiten que los criterios de aceptación sean legibles
  por negocio y sirvan como documentación viva.
- **Pruebas unitarias**: JUnit 5 + Mockito — los casos de uso se prueban con repositorios
  mockeados; las entidades de dominio con lógica pura sin mocks.
- **Pruebas de integración**: TestContainers levanta una instancia real de PostgreSQL en Docker
  durante la ejecución de pruebas, garantizando que el comportamiento de JPA sea exacto.
- **Pruebas funcionales E2E**: Spring Boot Test con `@SpringBootTest(webEnvironment=RANDOM_PORT)`
  + RestAssured para llamadas HTTP reales sobre el servidor levantado; TestContainers provee
  la base de datos.

**Estructura de archivos Gherkin** (en español, per constitución):
```
src/test/resources/features/
└── reserva-cita.feature
```

---

### 4. Base de datos y migración

**Decisión**: PostgreSQL 15 + Flyway 9.x para migraciones

**Justificación**:
- PostgreSQL ofrece bloqueo optimista con `SELECT FOR UPDATE SKIP LOCKED` que es la
  estrategia idónea para evitar la reserva doble de franjas horarias (RF-010).
- Flyway gestiona las migraciones de esquema de forma versionada, compatible con el ciclo
  de CI/CD.
- En pruebas de integración se usa TestContainers con imagen `postgres:15-alpine`.

**Control de concurrencia**:
- Las franjas horarias tienen un campo `version` para bloqueo optimista con `@Version` de JPA.
- En el caso de uso `ReservarCitaUseCase`, la franja se obtiene con bloqueo pesimista
  (`LockModeType.PESSIMISTIC_WRITE`) para la operación de reserva, garantizando exclusión
  mutua sin sacrificar rendimiento en lecturas.

---

### 5. Notificaciones WhatsApp

**Decisión**: Integración via API de WhatsApp Business (Meta) a través de adaptador en capa
de infraestructura; en entornos de prueba se usa WireMock como servidor HTTP stub.

**Justificación**:
- La constitución exige que las dependencias externas estén en la capa de infraestructura
  detrás de una interfaz (puerto) en el dominio.
- El puerto `NotificacionServicio` del dominio no conoce WhatsApp; el adaptador
  `WhatsAppNotificacionCliente` implementa ese puerto usando el cliente HTTP externo.
- En pruebas de integración se configura WireMock para simular respuestas del API de WhatsApp.
- Si el envío falla, la cita queda registrada y se reintenta de forma diferida
  (mecanismo de reintento con Spring Retry o evento asíncrono — fuera del alcance de US-01).

---

### 6. Cobertura y calidad

**Decisión**: JaCoCo Maven Plugin 0.8.x con umbrales de fallo automático

**Configuración de umbrales**:
```xml
<limit>
  <counter>CLASS</counter>
  <value>COVEREDRATIO</value>
  <minimum>0.80</minimum>  <!-- > 80% por clase -->
</limit>
<limit>
  <counter>INSTRUCTION</counter>
  <value>COVEREDRATIO</value>
  <minimum>0.80</minimum>  <!-- >= 80% global -->
</limit>
```

**Exclusiones del informe de cobertura**:
- Código generado por openapi-generator (`interfaces/rest/dto/`, `interfaces/rest/api/`)
- Clases de configuración Spring (`infrastructure/config/`)
- Clase principal de Spring Boot (`CitasaludServiceApplication.java`)
- Entidades JPA (`infrastructure/persistence/entity/`)

**Informes generados**: HTML en `target/site/jacoco/` y XML en `target/site/jacoco/jacoco.xml`
(el XML es consumido por herramientas de CI como SonarQube o GitHub Actions).

---

### 7. Herramienta de construcción

**Decisión**: Maven 3.9.x

**Justificación**:
- El plugin openapi-generator-maven-plugin tiene soporte maduro y primera clase en Maven.
- JaCoCo también cuenta con plugin Maven oficial y bien documentado.
- Ciclo de vida estándar: `mvn verify` ejecuta pruebas + JaCoCo en un solo comando.

**Fases de Maven relevantes**:
- `generate-sources` → openapi-generator genera interfaces
- `test` → JUnit 5 + Cucumber ejecutan todas las pruebas
- `verify` → JaCoCo valida los umbrales de cobertura; falla el build si no se alcanzan
