-- Migración repetible Flyway: datos base para todos los ambientes
-- Se re-aplica automáticamente si el contenido cambia

-- Médicos disponibles en línea
INSERT INTO medicos (id, nombre, especialidad, disponible_en_linea, version)
VALUES
    ('a1b2c3d4-0001-0001-0001-000000000001', 'Dra. Ana García López',    'Medicina General',   true, 0),
    ('a1b2c3d4-0002-0002-0002-000000000002', 'Dr. Carlos Martínez Ruiz', 'Pediatría',           true, 0),
    ('a1b2c3d4-0003-0003-0003-000000000003', 'Dra. Laura Sánchez Vega',  'Medicina Interna',   true, 0),
    ('a1b2c3d4-0004-0004-0004-000000000004', 'Dr. Roberto Díaz Torres',  'Cardiología',        false, 0)
ON CONFLICT (id) DO NOTHING;

-- Franjas horarias para los próximos 30 días (08:00-17:00, Lunes-Viernes, cada 20 min)
-- Médico 1: Dra. Ana García López — semana siguiente (ejemplo representativo)
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version)
SELECT
    gen_random_uuid(),
    'a1b2c3d4-0001-0001-0001-000000000001',
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL),
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL + INTERVAL '20 minutes'),
    'LIBRE',
    0
FROM
    generate_series(1, 30) AS n,
    generate_series(8, 16) AS h,
    (VALUES (0), (20), (40)) AS t(m)
WHERE EXTRACT(DOW FROM (CURRENT_DATE + (n || ' days')::INTERVAL)) BETWEEN 1 AND 5
ON CONFLICT DO NOTHING;

-- Médico 2: Dr. Carlos Martínez Ruiz — franjas para el próximo mes
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version)
SELECT
    gen_random_uuid(),
    'a1b2c3d4-0002-0002-0002-000000000002',
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL),
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL + INTERVAL '20 minutes'),
    'LIBRE',
    0
FROM
    generate_series(1, 30) AS n,
    generate_series(8, 16) AS h,
    (VALUES (0), (20), (40)) AS t(m)
WHERE EXTRACT(DOW FROM (CURRENT_DATE + (n || ' days')::INTERVAL)) BETWEEN 1 AND 5
ON CONFLICT DO NOTHING;

-- Médico 3: Dra. Laura Sánchez Vega — franjas para el próximo mes
INSERT INTO franjas_horarias (id, medico_id, fecha_hora_inicio, fecha_hora_fin, estado, version)
SELECT
    gen_random_uuid(),
    'a1b2c3d4-0003-0003-0003-000000000003',
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL),
    (CURRENT_DATE + (n || ' days')::INTERVAL + (h || ' hours')::INTERVAL + (m || ' minutes')::INTERVAL + INTERVAL '20 minutes'),
    'LIBRE',
    0
FROM
    generate_series(1, 30) AS n,
    generate_series(8, 16) AS h,
    (VALUES (0), (20), (40)) AS t(m)
WHERE EXTRACT(DOW FROM (CURRENT_DATE + (n || ' days')::INTERVAL)) BETWEEN 1 AND 5
ON CONFLICT DO NOTHING;
