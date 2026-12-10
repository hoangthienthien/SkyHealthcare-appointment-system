import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 1,
  iterations: 1,
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const token = __ENV.BASELINE_TOKEN;
const path = '/api/patients/170416/medical-records?page=0&size=5';
const kind = 'page';
const expectedId = 0;

if (!token) {
  throw new Error('Chua gan BASELINE_TOKEN trong PowerShell');
}

export default function () {
  const response = http.get(baseUrl + path, {
    headers: {
      Authorization: 'Bearer ' + token,
      Accept: 'application/json',
    },
    timeout: '30s',
  });

  let body = null;
  try {
    body = response.json();
  } catch (error) {
    // Check ben duoi se bao loi neu response khong phai JSON.
  }

  const result = body?.result;
  let validResult = false;
  if (kind === 'page') {
    validResult =
      Array.isArray(result?.items) &&
      result.page === 0 &&
      result.size === 5 &&
      result.totalElements >= 1 &&
      result.items.length >= 1 &&
      result.items.length <= 5;
  } else if (kind === 'list') {
    validResult = Array.isArray(result) && result.length >= 1;
  } else {
    validResult =
      result !== null &&
      typeof result === 'object' &&
      result.id === expectedId;
  }

  check(response, {
    'HTTP 200 va response hop le': (r) =>
      r.status === 200 && body?.code === 1000 && validResult,
  });

  console.log(JSON.stringify({ httpStatus: response.status, apiCode: body?.code, itemsReturned: kind === "page" ? result?.items?.length : kind === "list" ? result?.length : undefined, totalElements: result?.totalElements, id: kind === "detail" ? result?.id : undefined }));
  
}