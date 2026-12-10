import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const businessFailures = new Rate('business_failures');

// Same fixtures as the individual GET baselines. One admin token covers ownership checks.
const routes = [
  { weight: 20, name: 'doctors', path: '/api/doctors?page=0&size=20', kind: 'page', size: 20 },
  { weight: 20, name: 'specialties', path: '/api/specialties', kind: 'list' },
  { weight: 30, name: 'doctor_slots', path: '/api/doctors/16/slots?date=2026-11-30&status=OPEN&sort=asc&page=0&size=20', kind: 'page', size: 20 },
  { weight: 10, name: 'patient_appointments', path: '/api/patients/64763/appointments?page=0&size=20', kind: 'page', size: 20 },
  { weight: 10, name: 'patient_medical_records', path: '/api/patients/170416/medical-records?page=0&size=5', kind: 'page', size: 5 },
  { weight: 10, name: 'appointment_detail', path: '/api/appointments/1', kind: 'detail', id: 1 },
];

export function validateEnvironment() {
  if (!__ENV.BASELINE_TOKEN) {
    throw new Error('Gan admin access token vao BASELINE_TOKEN truoc khi chay k6');
  }
}

function selectRoute() {
  const choice = Math.random() * 100;
  let cumulative = 0;
  for (const route of routes) {
    cumulative += route.weight;
    if (choice < cumulative) return route;
  }
  return routes[routes.length - 1];
}

function isValidResult(route, result) {
  if (route.kind === 'list') {
    return Array.isArray(result) && result.length > 0;
  }
  if (route.kind === 'detail') {
    return result !== null && typeof result === 'object' && result.id === route.id;
  }
  return Array.isArray(result?.items)
    && result.page === 0
    && result.size === route.size
    && result.totalElements > 0
    && result.items.length > 0
    && result.items.length <= route.size;
}

export function runMixedRequest() {
  const route = selectRoute();
  const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
  const response = http.get(baseUrl + route.path, {
    headers: {
      Authorization: 'Bearer ' + __ENV.BASELINE_TOKEN,
      Accept: 'application/json',
    },
    timeout: '30s',
    tags: { name: route.name, endpoint: route.name },
  });

  let body = null;
  try {
    body = response.json();
  } catch (error) {
    // Invalid JSON is counted as a business failure below.
  }

  const ok = response.status === 200
    && body?.code === 1000
    && isValidResult(route, body?.result);

  check(response, {
    'HTTP 200 va response hop le': () => ok,
  }, { endpoint: route.name });
  businessFailures.add(!ok, { endpoint: route.name });

  // Closed workload: each VU waits before sending its next request.
  sleep(1 + Math.random() * 2);
}
