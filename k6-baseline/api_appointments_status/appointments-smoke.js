import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 1,
  iterations: 1,
};

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const token = __ENV.BASELINE_TOKEN;

if (!token) {
  throw new Error('Chưa đặt biến môi trường BASELINE_TOKEN');
}

export default function () {
  const url =
    `${baseUrl}/api/appointments?status=COMPLETED&page=0&size=20`;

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
    // Check bên dưới sẽ báo response không phải JSON hợp lệ.
  }

  check(response, {
    'HTTP status la 200': (r) => r.status === 200,
    'API code la 1000': () => body?.code === 1000,
    'items la mang': () => Array.isArray(body?.result?.items),
    'page la 0': () => body?.result?.page === 0,
    'size la 20': () => body?.result?.size === 20,
    'items khong vuot qua 20': () =>
      Array.isArray(body?.result?.items) &&
      body.result.items.length <= 20,
  });

  console.log(
    JSON.stringify({
      httpStatus: response.status,
      apiCode: body?.code,
      page: body?.result?.page,
      size: body?.result?.size,
      totalElements: body?.result?.totalElements,
      totalPages: body?.result?.totalPages,
      itemsReturned: body?.result?.items?.length,
    })
  );
}