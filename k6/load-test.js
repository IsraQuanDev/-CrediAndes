import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '10s', target: 25 },
    { duration: '30s', target: 50 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  const doc = `${10020000 + __VU * 1000 + __ITER}`;
  const payload = JSON.stringify({
    tipoDocumento: 'CC',
    numeroDocumento: doc,
    monto: 3000000,
    plazoMeses: 12,
    ingresosMensuales: 4500000,
    egresosMensuales: 1800000,
  });

  const postRes = http.post(`${BASE_URL}/api/solicitudes`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  check(postRes, {
    'POST status es 201': (r) => r.status === 201,
    'POST retorna id': (r) => Boolean(r.json('id')),
  });

  if (postRes.status === 201) {
    const id = postRes.json('id');
    const getRes = http.get(`${BASE_URL}/api/solicitudes/${id}`);
    check(getRes, {
      'GET status es 200': (r) => r.status === 200,
      'GET estado consistente': (r) => r.json('id') === id,
    });
  }

  sleep(0.2);
}
