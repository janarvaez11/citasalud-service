<!--
SYNC IMPACT REPORT
==================
Versión: N/A (sin versión previa) → 1.0.0
Tipo de cambio: MAJOR — primera constitución real (reemplaza plantilla vacía con tokens)

Principios modificados:
  - [PRINCIPLE_1_NAME] → I. Arquitectura Limpia (Clean Architecture)
  - [PRINCIPLE_2_NAME] → II. Pruebas BDD (Unitarias, Integración y Funcionales)
  - [PRINCIPLE_3_NAME] → III. Buenas Prácticas de Programación (SOLID, YAGNI, DRY)
  - [PRINCIPLE_4_NAME] → IV. API First con OpenAPI y openapi-generator
  - [PRINCIPLE_5_NAME] → V. Métricas de Calidad y Cobertura de Pruebas

Secciones añadidas:
  - Flujo de Desarrollo
  - Estándares de Código
  - Gobierno

Plantillas actualizadas:
  ✅ .specify/memory/constitution.md (este archivo)
  ⚠ .specify/templates/plan-template.md — "Constitution Check" debe referenciar
    los cinco principios listados arriba al generar planes de implementación.
  ⚠ .specify/templates/spec-template.md — los escenarios de aceptación DEBEN
    seguir el formato BDD: Given / When / Then.
  ⚠ .specify/templates/tasks-template.md — las tareas DEBEN incluir generación
    de contrato OpenAPI y ejecución de Jacoco como pasos obligatorios.

TODOs diferidos:
  - Ninguno. Todos los campos han sido resueltos.
-->

# citasalud-service Constitution

## Principios Fundamentales

### I. Arquitectura Limpia (Clean Architecture)

El proyecto DEBE implementar la Arquitectura Limpia definida por Robert C. Martin.
Las capas son **Entidades → Casos de Uso → Adaptadores de Interfaz → Infraestructura**,
y la dependencia SIEMPRE apunta hacia adentro (hacia las entidades).

Reglas no negociables:
- El dominio (entidades y casos de uso) NO DEBE depender de frameworks, bases de datos
  ni cualquier detalle de infraestructura.
- Cada capa DEBE comunicarse con la capa adyacente a través de interfaces (puertos),
  nunca directamente sobre implementaciones concretas.
- Los adaptadores (controladores REST, repositorios JPA, gateways externos) DEBEN
  residir en la capa de infraestructura y traducir entre el mundo exterior y el dominio.
- No se DEBE importar ninguna clase de Spring, JPA u otro framework dentro de
  los paquetes `domain` o `usecase`.
- La estructura de paquetes DEBE reflejar las capas:
  `domain/`, `application/`, `infrastructure/`, `interfaces/`.

**Rationale**: Garantiza que el núcleo de negocio sea independiente de la tecnología,
facilitando pruebas, mantenibilidad y evolución del sistema sin acoplamientos externos.

### II. Pruebas BDD (Unitarias, Integración y Funcionales)

Todos los desarrollos DEBEN contar con tres niveles de prueba escritas bajo el
paradigma **BDD (Behavior-Driven Development)** usando el formato
`Given / When / Then` en los escenarios de aceptación.

Reglas no negociables:
- **Pruebas unitarias**: DEBEN cubrir casos de uso y entidades del dominio de forma
  aislada (sin dependencias externas). Se DEBEN escribir ANTES de la implementación
  (ciclo Red-Green-Refactor).
- **Pruebas de integración**: DEBEN verificar la comunicación entre capas, incluyendo
  repositorios contra una base de datos real (en memoria o contenedor) y adaptadores
  externos.
- **Pruebas funcionales (E2E)**: DEBEN validar los flujos completos del usuario a
  través de los contratos OpenAPI publicados, ejecutándose contra un ambiente levantado.
- Las descripciones de todos los escenarios DEBEN seguir el formato:
  `Dado [estado inicial], Cuando [acción], Entonces [resultado esperado]`.
- Ninguna funcionalidad nueva DEBE ser aceptada sin sus pruebas BDD correspondientes.

**Rationale**: BDD alinea las pruebas con el comportamiento esperado del negocio,
reduce la brecha entre especificación y código, y produce documentación viva.

### III. Buenas Prácticas de Programación (SOLID, YAGNI, DRY)

Todo el código producido DEBE cumplir los principios **SOLID**, **YAGNI** y **DRY**.

Reglas no negociables:
- **Single Responsibility (S)**: Cada clase DEBE tener una única razón para cambiar.
- **Open/Closed (O)**: Las entidades de software DEBEN estar abiertas para extensión
  y cerradas para modificación.
- **Liskov Substitution (L)**: Los subtipos DEBEN ser sustituibles por sus tipos base
  sin alterar la corrección del programa.
- **Interface Segregation (I)**: Los clientes NO DEBEN depender de interfaces que no
  utilizan; se DEBEN crear interfaces específicas y cohesivas.
- **Dependency Inversion (D)**: Los módulos de alto nivel NO DEBEN depender de módulos
  de bajo nivel; ambos DEBEN depender de abstracciones.
- **YAGNI (You Aren't Gonna Need It)**: NO SE DEBE implementar funcionalidad que no
  sea requerida explícitamente en el momento actual. Toda adición especulativa DEBE
  ser rechazada en revisión.
- **DRY (Don't Repeat Yourself)**: Cada pieza de conocimiento DEBE tener una única
  representación autoritativa en el sistema. La duplicación de lógica DEBE eliminarse
  mediante abstracción adecuada.

**Rationale**: Estos principios producen código mantenible, extensible y testeable,
reduciendo la deuda técnica y el coste de cambio a largo plazo.

### IV. API First con OpenAPI y openapi-generator

El diseño de cada API DEBE comenzar con un contrato **OpenAPI 3.x** antes de escribir
cualquier código de implementación.

Reglas no negociables:
- Todo endpoint DEBE estar definido en un archivo de contrato OpenAPI ubicado en
  `src/main/resources/openapi/` antes de que comience la implementación.
- El contrato OpenAPI es la **única fuente de verdad** para la interfaz HTTP.
  Ninguna desviación entre contrato e implementación es aceptable.
- Las interfaces de los controladores REST DEBEN ser generadas automáticamente usando
  **openapi-generator** (plugin Maven/Gradle) a partir del contrato OpenAPI.
  El código generado NO DEBE modificarse manualmente.
- Los modelos de request/response DEBEN generarse también desde el contrato;
  se prohíbe definirlos a mano si ya están declarados en el OpenAPI.
- El contrato DEBE incluir: descripción de cada operación, códigos de respuesta
  posibles (incluyendo errores), esquemas de request y response, y ejemplos.
- Los cambios en la API DEBEN reflejarse primero en el contrato y luego regenerar
  el código antes de modificar la lógica.

**Rationale**: API First garantiza que el contrato esté acordado entre equipos antes
de la implementación, elimina inconsistencias y facilita la generación de clientes,
mocks y documentación de manera automatizada.

### V. Métricas de Calidad y Cobertura de Pruebas

El proyecto DEBE mantener métricas de cobertura mínimas verificadas automáticamente
en cada build, con reportes generados por **JaCoCo**.

Reglas no negociables:
- La **cobertura global del proyecto** DEBE ser mayor o igual al **80%** (líneas e
  instrucciones). El build DEBE fallar si no se alcanza este umbral.
- La **cobertura por clase** DEBE ser mayor al **80%**. Clases con cobertura inferior
  DEBEN ser justificadas y aprobadas explícitamente antes de ser aceptadas.
- Los reportes de cobertura DEBEN generarse con el plugin **JaCoCo** en cada
  ejecución de pruebas (fases `test` y `verify` de Maven / tarea `test` de Gradle).
- Los reportes HTML y XML de JaCoCo DEBEN publicarse como artefactos en el pipeline
  de CI/CD para su revisión.
- Las clases excluidas del cálculo de cobertura (código generado por openapi-generator,
  DTOs, configuraciones de Spring) DEBEN listarse explícitamente en la configuración
  de JaCoCo y NO DEBEN ocultarse sin justificación.
- Ninguna Pull Request DEBE ser aceptada si reduce la cobertura por debajo de los
  umbrales definidos.

**Rationale**: Las métricas de cobertura objetivas previenen la regresión en la calidad
de pruebas y proporcionan visibilidad continua del estado de salud del código.

## Flujo de Desarrollo

### Ciclo Obligatorio por Funcionalidad

1. **Diseñar el contrato OpenAPI** para los endpoints de la funcionalidad.
2. **Generar interfaces** con openapi-generator (no escribir a mano).
3. **Escribir pruebas BDD** (unitarias e integración) que fallen inicialmente (Red).
4. **Implementar** la funcionalidad respetando la Arquitectura Limpia y SOLID/YAGNI/DRY.
5. **Hacer pasar las pruebas** (Green) y refactorizar (Refactor).
6. **Verificar cobertura** con JaCoCo; el build falla si no se alcanzan los umbrales.
7. **Revisión de código** validando los cinco principios de esta constitución.

### Estructura de Paquetes Mandatoria

```
src/main/java/com/intelligentidea/citasalud/
├── domain/
│   ├── model/          # Entidades y value objects (sin dependencias externas)
│   └── port/           # Interfaces de repositorios y servicios externos
├── application/
│   └── usecase/        # Casos de uso; orquestan lógica de dominio
├── infrastructure/
│   ├── persistence/    # Adaptadores JPA/repositorios
│   ├── client/         # Clientes HTTP externos
│   └── config/         # Configuración de Spring, beans, etc.
└── interfaces/
    └── rest/           # Controladores generados por openapi-generator

src/main/resources/
└── openapi/            # Contratos OpenAPI (fuente de verdad)

src/test/java/com/intelligentidea/citasalud/
├── unit/               # Pruebas unitarias BDD (dominio y casos de uso)
├── integration/        # Pruebas de integración BDD (capas + BD)
└── functional/         # Pruebas funcionales E2E BDD
```

## Estándares de Código

- El idioma de codificación (nombres de clases, métodos, variables, comentarios
  de código y documentación técnica) es el **español**.
- Los mensajes de commit DEBEN seguir Conventional Commits en español:
  `tipo(alcance): descripción` (ej. `feat(citas): agregar endpoint de reserva`).
- Toda Pull Request DEBE referenciar al menos una historia de usuario o tarea.
- El código generado automáticamente (openapi-generator) NO DEBE commitearse en el
  repositorio; DEBE regenerarse en cada build mediante el plugin correspondiente.

## Gobierno

Esta constitución TIENE PRECEDENCIA sobre cualquier otra guía, convención o preferencia
individual de desarrollo en el proyecto **citasalud-service**.

**Proceso de enmienda**:
1. Cualquier miembro del equipo puede proponer una enmienda mediante una Pull Request
   que modifique este archivo.
2. La enmienda DEBE incluir: justificación del cambio, impacto en los artefactos
   dependientes (plantillas, pipelines) y plan de migración si aplica.
3. Se requiere aprobación de al menos dos revisores antes de hacer merge.
4. Tras la aprobación, DEBE incrementarse la versión siguiendo semver:
   MAJOR para incompatibilidades, MINOR para adiciones, PATCH para aclaraciones.

**Política de versioning**: `MAJOR.MINOR.PATCH` (semver).

**Revisión de cumplimiento**: En cada ciclo de sprint, el equipo DEBE verificar que
los entregables cumplen los cinco principios. Las violaciones detectadas DEBEN
registrarse como deuda técnica y priorizarse en el siguiente sprint.

**Archivo de guía de desarrollo**: Para orientación adicional de ejecución, consultar
el plan activo en `.specify/memory/` y los artefactos en `specs/`.

**Version**: 1.0.0 | **Ratificada**: 2026-06-29 | **Última modificación**: 2026-06-29
