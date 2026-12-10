import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 1,
  iterations: 1,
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
    // Cac check ben duoi se that bai neu response khong phai JSON.
  }

  check(response, {
    'HTTP status la 200': (r) => r.status === 200,
    'API code la 1000': () => body?.code === 1000,
    'items la mang': () => Array.isArray(body?.result?.items),
    'page la 0': () => body?.result?.page === 0,
    'size la 20': () => body?.result?.size === 20,
    'co 2 slot OPEN dung ngay': () =>
      Array.isArray(body?.result?.items) &&
      body.result.items.length === 2 &&
      body.result.items.every(
        (item) =>
          item.slotDate === '2026-11-30' &&
          item.status === 'OPEN'
      ),
  });

  console.log(
    JSON.stringify({
      httpStatus: response.status,
      apiCode: body?.code,
      page: body?.result?.page,
      size: body?.result?.size,
      totalElements: body?.result?.totalElements,
      itemsReturned: body?.result?.items?.length,
    })
  );
}