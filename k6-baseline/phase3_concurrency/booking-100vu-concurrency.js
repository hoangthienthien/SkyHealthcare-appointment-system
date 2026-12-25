import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const created201 = new Counter('booking_created_201');
const slotFull409 = new Counter('booking_slot_full_409');
const conflictOther409 = new Counter('booking_conflict_other_409');
const serverError5xx = new Counter('booking_server_error_5xx');
const otherStatus = new Counter('booking_other_status');

const TOTAL_VUS = Number(__ENV.VUS || 100);
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const SLOT_ID = Number(__ENV.SLOT_ID);
const PASSWORD = __ENV.BENCH_PASSWORD || 'Phase1Bench!2026';

if (!SLOT_ID || Number.isNaN(SLOT_ID)) {
  throw new Error('Chua truyen SLOT_ID (vi du: k6 run -e SLOT_ID=50001 .\\booking-100vu-concurrency.js)');
}

export const options = {
  setupTimeout: '180s',
  scenarios: {
    concurrent_booking: {
      executor: 'per-vu-iterations',
      vus: TOTAL_VUS,
      iterations: 1,
      maxDuration: '60s',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

function padPatientNumber(num) {
  return String(num).padStart(6, '0');
}

export function setup() {
  const tokens = [];
  const batchSize = 20;

  for (let start = 0; start < TOTAL_VUS; start += batchSize) {
    const reqs = [];
    const end = Math.min(start + batchSize, TOTAL_VUS);

    for (let i = start; i < end; i++) {
      // Benchmark patients start at p1_patient_000002
      const username = `p1_patient_${padPatientNumber(i + 2)}`;
      reqs.push([
        'POST',
        `${BASE_URL}/api/v1/auth/login`,
        JSON.stringify({ username, password: PASSWORD }),
        { headers: { 'Content-Type': 'application/json' }, timeout: '30s' },
      ]);
    }

    const responses = http.batch(reqs);
    for (let j = 0; j < responses.length; j++) {
      const res = responses[j];
      if (res.status !== 200) {
        throw new Error(`Login that bai tai index ${start + j}: HTTP ${res.status} - ${res.body}`);
      }
      const token = res.json('result.accessToken');
      if (!token) {
        throw new Error(`Khong lay duoc accessToken tai index ${start + j}`);
      }
      tokens.push(token);
    }
  }

  return { tokens };
}

export default function (data) {
  const vuIndex = __VU - 1;
  const token = data.tokens[vuIndex];

  const payload = JSON.stringify({
    timeSlotId: SLOT_ID,
    reason: `Phase 3 concurrency test - VU ${__VU}`,
  });

  const response = http.post(`${BASE_URL}/api/appointments`, payload, {
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      Accept: 'application/json',
    },
    timeout: '30s',
  });

  let code = null;
  try {
    code = response.json('code');
  } catch (e) {
    // Non-JSON response
  }

  if (response.status === 201 && code === 1000) {
    created201.add(1);
  } else if (response.status === 409 && code === 1013) {
    slotFull409.add(1);
  } else if (response.status === 409) {
    conflictOther409.add(1);
  } else if (response.status >= 500) {
    serverError5xx.add(1);
  } else {
    otherStatus.add(1);
  }

  check(response, {
    'HTTP 201 (Booked) hoac 409 (Conflict)': (r) => r.status === 201 || r.status === 409,
  });
}
