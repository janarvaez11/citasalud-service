# Especificación de Funcionalidad: Reserva de Cita en Línea 24/7

**Rama de la funcionalidad**: `001-reserva-cita-online`

**Creado**: 2026-06-29

**Estado**: Borrador

**Épica**: E-01 · Reserva en línea

**Historia de usuario**: US-01 (8 pts)

**Entrada**: Como paciente, quiero reservar una cita en línea en cualquier momento del día,
para no tener que llamar durante mi horario de almuerzo ni acumular intentos fallidos.

## Escenarios de Usuario y Pruebas *(obligatorio)*

### Historia de Usuario 1 - Reserva exitosa de cita disponible (Prioridad: P1)

El paciente accede al sistema en cualquier momento del día (incluyendo fuera del horario
de atención telefónica), elige un médico de la lista disponible, selecciona una fecha y
franja horaria libre, confirma la reserva y recibe la confirmación por WhatsApp.

**Por qué esta prioridad**: Es el flujo principal que justifica la funcionalidad completa.
Sin este escenario no hay valor entregable para el paciente.

**Prueba independiente**: Se puede validar ejecutando el flujo completo de reserva desde
la selección de médico hasta recibir la notificación WhatsApp, sin necesidad de los
escenarios secundarios.

**Escenarios de Aceptación**:

1. **Dado** que el paciente accede al sistema fuera del horario de atención telefónica,
   **Cuando** elige un médico, una fecha y una franja horaria disponibles y confirma la reserva,
   **Entonces** la cita queda registrada en el sistema y el paciente recibe confirmación
   por WhatsApp con los detalles de la cita.

2. **Dado** que el paciente ha iniciado el proceso de reserva,
   **Cuando** selecciona un médico de la lista,
   **Entonces** el sistema muestra únicamente las franjas horarias disponibles para ese médico
   en los próximos días.

3. **Dado** que el paciente ha confirmado su cita,
   **Cuando** el sistema registra la reserva,
   **Entonces** la franja horaria seleccionada queda bloqueada y ya no aparece disponible
   para otros pacientes.

---

### Historia de Usuario 2 - Gestión de franja ocupada (Prioridad: P2)

El paciente intenta seleccionar una franja horaria que ya fue reservada por otro paciente.
El sistema identifica la no disponibilidad e invita al paciente a elegir otra alternativa
sin perder el contexto de su búsqueda (médico y fecha seleccionados).

**Por qué esta prioridad**: Previene conflictos de reserva simultánea y mejora la experiencia
cuando hay concurrencia. Es crítico para la integridad del sistema.

**Prueba independiente**: Se puede verificar intentando reservar una franja ya ocupada y
comprobando que el sistema rechaza la acción con el mensaje adecuado.

**Escenarios de Aceptación**:

1. **Dado** que el paciente intenta seleccionar una franja horaria ya ocupada,
   **Cuando** intenta confirmarla,
   **Entonces** el sistema muestra la franja como no disponible e invita al paciente
   a elegir otra franja alternativa para el mismo médico.

2. **Dado** que dos pacientes intentan reservar la misma franja simultáneamente,
   **Cuando** ambos confirman al mismo tiempo,
   **Entonces** solo uno de los dos logra la reserva y el otro recibe un aviso
   de que la franja ya no está disponible, con oferta de alternativas.

3. **Dado** que el sistema retorna HTTP 409 por franja ocupada,
   **Cuando** el cuerpo de la respuesta es inspeccionado,
   **Entonces** el campo `alternativasDisponibles` contiene entre 0 y 3 franjas libres del mismo médico,
   ordenadas por proximidad temporal a la franja originalmente solicitada.

---

### Casos Límite

- ¿Qué ocurre cuando el médico no tiene franjas disponibles en los próximos días?
  → El sistema informa al paciente y le sugiere buscar en fechas posteriores o cambiar de médico.
- ¿Qué ocurre si el paciente abandona el proceso a mitad de la reserva?
  → En el flujo atómico de US-01 no existe estado intermedio de "reserva en proceso": la franja solo cambia de LIBRE a RESERVADA en el momento de la confirmación final. Si el paciente abandona antes de confirmar, no hay cambio de estado y la franja permanece disponible para otros. El flujo de "hold temporal + confirmación diferida" es una historia de usuario futura (ver supuesto de diseño al final de este documento).
- ¿Qué ocurre si el número de WhatsApp del paciente no está registrado o no es válido?
  → La cita se registra igualmente con estado CONFIRMADA. El campo `notificacion_whatsapp_enviada` queda en `false`. El `ProgramadorReintentoNotificacion` reintentará el envío de forma diferida; si el número es inválido los reintentos fallarán silenciosamente. En esta versión no existe canal alternativo de notificación ni retroalimentación al paciente sobre el fallo de WhatsApp.
- ¿Qué ocurre si el servicio de notificación WhatsApp no está disponible en el momento de la confirmación?
  → La cita se registra igualmente y se reintenta el envío de la notificación de forma diferida.

## Requisitos *(obligatorio)*

### Requisitos Funcionales

- **RF-001**: El sistema DEBE permitir al paciente consultar la lista de médicos disponibles para reserva en línea.
- **RF-002**: El sistema DEBE mostrar las franjas horarias disponibles de un médico para una fecha seleccionada.
- **RF-003**: El sistema DEBE permitir al paciente seleccionar médico, fecha y franja horaria y confirmar la reserva.
- **RF-004**: El sistema DEBE registrar la cita confirmada e impedir que esa franja sea reservada por otro paciente.
- **RF-005**: El sistema DEBE enviar una notificación de confirmación al paciente por WhatsApp inmediatamente después de confirmar la reserva.
- **RF-006**: El sistema DEBE marcar como no disponible cualquier franja ya reservada o bloqueada.
- **RF-007**: Cuando una franja no está disponible, el sistema DEBE incluir en el cuerpo de la respuesta de error (HTTP 409) hasta 3 franjas horarias alternativas del mismo médico, ordenadas por proximidad temporal a la franja solicitada, en el campo `alternativasDisponibles`.
- **RF-008**: El sistema DEBE estar disponible para recibir reservas las 24 horas del día, los 7 días de la semana.
- **RF-009**: El sistema DEBE garantizar que no se puedan crear dos reservas para la misma franja del mismo médico (exclusión mutua). *(Mecanismo de cumplimiento de RF-004: implementado mediante bloqueo pesimista en base de datos e índice único parcial sobre citas confirmadas.)*

### Entidades Clave

- **Cita**: Registro de la reserva; contiene médico, paciente, fecha, franja horaria y estado (confirmada, cancelada).
- **Médico**: Profesional de salud; tiene nombre, especialidad y agenda de horarios disponibles para reserva en línea.
- **Paciente**: Usuario que realiza la reserva; tiene datos de identificación y número de WhatsApp para notificaciones.
- **Franja Horaria**: Intervalo de tiempo dentro de la agenda de un médico; tiene estado de disponibilidad (libre, reservada, bloqueada).

## Criterios de Éxito *(obligatorio)*

### Resultados Medibles

- **CE-001**: El paciente completa el proceso de reserva (desde inicio hasta confirmación) en menos de 5 minutos.
- **CE-002**: El paciente recibe la notificación de confirmación por WhatsApp en menos de 2 minutos tras confirmar la cita.
- **CE-003**: El sistema no permite la reserva doble de ninguna franja horaria; la tasa de conflictos de reserva simultánea es 0%.
- **CE-004**: El sistema está disponible para recibir reservas el 100% de las horas del día (24/7), con una disponibilidad objetivo de 99.9%.
- **CE-005**: Al menos el 90% de los pacientes que inician el proceso de reserva lo completan exitosamente en el primer intento.
- **CE-006**: El tiempo de respuesta del endpoint `POST /citas` es inferior a 500 ms en el percentil 95 (p95) bajo carga normal (hasta 50 reservas/minuto concurrentes).

## Supuestos

- Los pacientes ya cuentan con acceso al sistema (autenticación y perfil previos están fuera del alcance de esta historia).
- Cada paciente tiene un número de WhatsApp registrado en su perfil; el sistema no gestiona el registro del número en esta historia.
- La lista de médicos disponibles para reserva en línea es gestionada por el personal administrativo; el paciente solo consulta y elige.
- Las franjas horarias de los médicos son precargadas o gestionadas por el equipo médico; esta historia no contempla la gestión de agendas.
- El servicio de notificación WhatsApp es externo al sistema; se asume que existe una integración disponible para su uso.
- El proceso de reserva es anónimo en cuanto a pago; esta historia no incluye cobro ni gestión de tarifas.
- La franja horaria mínima de una cita es de 20 minutos; no se contemplan citas de menor duración en esta versión.
- El proceso de reserva es atómico: un único paso (selección + confirmación inmediata) produce el estado `CONFIRMADA`. No existe estado intermedio de reserva pendiente para US-01. El flujo de "hold temporal + confirmación diferida" con liberación automática por timeout queda fuera del alcance de esta historia y se modelará como historia de usuario independiente si el negocio lo requiere en el futuro.
