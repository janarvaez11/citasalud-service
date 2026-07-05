# language: es
Característica: Reserva de cita en línea 24/7
  Como paciente
  Quiero reservar una cita en línea en cualquier momento del día
  Para no tener que llamar durante mi horario de almuerzo ni acumular intentos fallidos

  @US1 @P1 @funcional
  Escenario: Reserva exitosa de franja disponible
    Dado que existe un médico disponible con franjas libres
    Y existe un paciente con número de WhatsApp registrado
    Cuando el paciente realiza una solicitud POST a /api/v1/citas con el médico y una franja libre
    Entonces el sistema responde HTTP 201
    Y el cuerpo contiene el campo "estado" igual a "CONFIRMADA"
    Y el cuerpo contiene el campo "notificacionWhatsAppEnviada"

  @US1 @P1 @integracion
  Escenario: La franja confirmada ya no aparece disponible para otros pacientes
    Dado que existe un médico disponible con franjas libres
    Y existe un paciente con número de WhatsApp registrado
    Cuando el paciente reserva exitosamente una franja
    Y se consulta GET /api/v1/medicos/{medicoId}/disponibilidad
    Entonces la franja reservada no aparece en la lista de disponibilidad

  @US1 @P1 @integracion
  Escenario: Solo se muestran franjas LIBRE del médico al consultar disponibilidad
    Dado que existe un médico con franjas en estado LIBRE y RESERVADA
    Cuando se consulta GET /api/v1/medicos/{medicoId}/disponibilidad
    Entonces la respuesta HTTP es 200
    Y solo se incluyen las franjas en estado LIBRE

  @US2 @P2 @funcional
  Escenario: Intento de reservar franja ocupada retorna HTTP 409
    Dado que existe una franja horaria ya reservada por otro paciente
    Y existe un paciente adicional
    Cuando el segundo paciente intenta reservar la misma franja
    Entonces el sistema responde HTTP 409
    Y el cuerpo contiene el campo "codigo" igual a "FRANJA_NO_DISPONIBLE"
    Y el cuerpo contiene el campo "alternativasDisponibles"

  @US2 @P2 @integracion
  Escenario: Concurrencia: solo un paciente reserva la franja simultáneamente
    Dado que existe una franja horaria libre
    Y existen dos pacientes registrados
    Cuando ambos pacientes intentan reservar la misma franja al mismo tiempo
    Entonces exactamente uno recibe HTTP 201
    Y el otro recibe HTTP 409

  @US2 @P2 @funcional
  Escenario: Respuesta 409 incluye hasta 3 franjas alternativas del mismo médico
    Dado que existe una franja horaria ya reservada por otro paciente
    Y el médico tiene al menos una franja libre adicional
    Y existe un paciente adicional
    Cuando el segundo paciente intenta reservar la misma franja ocupada
    Entonces el sistema responde HTTP 409
    Y el campo "alternativasDisponibles" contiene entre 1 y 3 elementos
    Y cada alternativa contiene los campos "id", "fechaHoraInicio" y "fechaHoraFin"
