import { runMixedRequest, validateEnvironment } from './workload.js';

validateEnvironment();

export const options = {
  scenarios: {
    mixed: {
      executor: 'constant-vus',
      vus: 10,
      duration: '5m',
      gracefulStop: '30s',
      exec: 'mixed',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

export function mixed() {
  runMixedRequest();
}
