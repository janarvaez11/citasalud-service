-- Datos de prueba exclusivos para TestContainers
-- Prefijo R__ para que Flyway los aplique automáticamente en el contenedor de tests

-- Pacientes de prueba
INSERT INTO pacientes (id, nombre, numero_whatsapp, version) VALUES
    ('b1000000-0000-0000-0000-000000000001', 'Juan Pérez Prueba', '+573001234567', 0),
    ('b2000000-0000-0000-0000-000000000002', 'María López Prueba', null, 0),
    ('b3000000-0000-0000-0000-000000000003', 'Carlos García Prueba', '+573009876543', 0)
ON CONFLICT (id) DO NOTHING;

-- Médico de prueba dedicado para tests
INSERT INTO medicos (id, nombre, especialidad, disponible_en_linea, version) VALUES
    ('c1000000-0000-0000-0000-000000000001', 'Dr. Médico Prueba', 'Medicina General', true, 0)
ON CONFLICT (id) DO NOTHING;

-- Franja pre-reservada para escenarios de conflicto (US2)
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version) VALUES
    ('d1000000-0000-0000-0000-000000000001', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day', NOW() + INTERVAL '1 day' + INTERVAL '20 minutes', 'RESERVADA', 0)
ON CONFLICT (id) DO NOTHING;

-- Franja libre para tests de US1 (reserva exitosa)
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version) VALUES
    ('d2000000-0000-0000-0000-000000000002', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '40 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '60 minutes', 'LIBRE', 0)
ON CONFLICT (id) DO NOTHING;

-- Franjas libres adicionales del mismo médico (para alternativas en US2 AC3)
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version) VALUES
    ('d3000000-0000-0000-0000-000000000003', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '80 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '100 minutes', 'LIBRE', 0),
    ('d4000000-0000-0000-0000-000000000004', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '120 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '140 minutes', 'LIBRE', 0)
ON CONFLICT (id) DO NOTHING;

-- Franjas exclusivas de CitaRepositorioJpaTest (persistencia de bajo nivel, sin pasar por
-- FranjaHoraria.reservar()). No las use ningún escenario Cucumber ni otra clase de prueba:
-- esos flujos sí reservan franjas reales (d1-d4) vía HTTP con commit real, y compartir una
-- franja entre ambos tipos de prueba causa colisiones de índice único entre clases.
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version) VALUES
    ('d5000000-0000-0000-0000-000000000005', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '160 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '180 minutes', 'LIBRE', 0),
    ('d6000000-0000-0000-0000-000000000006', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '200 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '220 minutes', 'LIBRE', 0)
ON CONFLICT (id) DO NOTHING;

-- Franja exclusiva del escenario Cucumber de concurrencia simulada (FranjaOcupadaSteps).
-- Distinta de d4, que usa ReservaCitaConcurrenciaTest para su prueba real con hilos: ambas
-- pruebas reservan de verdad vía commit y no pueden compartir la misma franja.
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version) VALUES
    ('d7000000-0000-0000-0000-000000000007', 'c1000000-0000-0000-0000-000000000001',
     NOW() + INTERVAL '1 day' + INTERVAL '240 minutes',
     NOW() + INTERVAL '1 day' + INTERVAL '260 minutes', 'LIBRE', 0)
ON CONFLICT (id) DO NOTHING;
