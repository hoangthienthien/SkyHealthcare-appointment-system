import { runMixedRequest, validateEnvironment } from './workload.js';

validateEnvironment();

export const options = {
  scenarios: {
    stress: {
      executor: 'ramping-vus',
      startVUs: 10,
      stages: [
        { duration: '1m', target: 10 },  // Minute 0-1: hold 10
        { duration: '2m', target: 30 },  // Minute 1-3: ramp to 30
        { duration: '2m', target: 50 },  // Minute 3-5: ramp to 50
        { duration: '2m', target: 100 }, // Minute 5-7: ramp to 100
        { duration: '1m', target: 10 },  // Recovery: ramp down
        { duration: '1m', target: 10 },  // Recovery: hold 10
      ],
      gracefulRampDown: '30s',
      exec: 'stress',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

export function stress() {
  runMixedRequest();
}
