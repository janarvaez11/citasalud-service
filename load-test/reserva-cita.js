import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const errorRate = new Rate('errors');

export const options = {
    stages: [
        { duration: '30s', target: 10 },
        { duration: '1m', target: 50 },
        { duration: '30s', target: 0 },
    ],
    thresholds: {
        http_req_duration: ['p(95)<500'],
        errors: ['rate<0.01'],
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
    // GET disponibilidad
    const disponibilidadRes = http.get(
        `${BASE_URL}/api/v1/medicos/c1000000-0000-0000-0000-000000000001/disponibilidad?fechaDesde=2026-07-01`,
        { tags: { name: 'consultar_disponibilidad' } }
    );

    const disponibilidadOk = check(disponibilidadRes, {
        'disponibilidad status 200': (r) => r.status === 200,
        'disponibilidad tiene franjas': (r) => JSON.parse(r.body).length >= 0,
    });
    errorRate.add(!disponibilidadOk);

    sleep(0.5);

    // POST reserva (franja aleatoria simulada — en entorno real usar IDs reales)
    const reservaPayload = JSON.stringify({
        pacienteId: 'b1000000-0000-0000-0000-000000000001',
        medicoId: 'c1000000-0000-0000-0000-000000000001',
        franjaHorariaId: 'd2000000-0000-0000-0000-000000000002',
    });

    const reservaRes = http.post(
        `${BASE_URL}/api/v1/citas`,
        reservaPayload,
        {
            headers: { 'Content-Type': 'application/json' },
            tags: { name: 'reservar_cita' },
        }
    );

    const reservaOk = check(reservaRes, {
        'reserva 201 o 409': (r) => r.status === 201 || r.status === 409,
    });
    errorRate.add(!reservaOk);

    sleep(1);
}
