import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 10,
  duration: '2m',
  summaryTrendStats: [
    'avg',
    'min',
    'med',
    'max',
    'p(90)',
    'p(95)',
    'p(99)',
  ],
};

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const token = __ENV.BASELINE_TOKEN;

if (!token) {
  throw new Error('Chua gan BASELINE_TOKEN trong PowerShell');
}

export default function () {
  const url =
    `${baseUrl}/api/doctors/16/slots` +
    '?date=2026-11-30&status=OPEN&sort=asc&page=0&size=20';

  const response = http.get(url, {
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/json',
    },
    timeout: '30s',
  });

  let body = null;
  try {
    body = response.json();
  } catch (error) {
    // Check ben duoi se that bai neu response khong phai JSON.
  }

  check(response, {
    'HTTP 200 va response hop le': (r) =>
      r.status === 200 &&
      body?.code === 1000 &&
      body?.result?.page === 0 &&
      body?.result?.size === 20 &&
      body?.result?.totalElements === 2 &&
      Array.isArray(body?.result?.items) &&
      body.result.items.length === 2,
  });
}