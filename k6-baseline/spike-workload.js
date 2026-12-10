import { runMixedRequest, validateEnvironment } from './workload.js';

validateEnvironment();

export const options = {
  scenarios: {
    spike: {
      executor: 'ramping-vus',
      startVUs: 5,
      stages: [
        { duration: '1m', target: 5 },   // Normal traffic
        { duration: '10s', target: 80 }, // Sudden spike
        { duration: '1m', target: 80 },  // Hold spike to observe saturation
        { duration: '10s', target: 5 },  // Traffic returns to normal
        { duration: '2m', target: 5 },   // Observe recovery
      ],
      gracefulRampDown: '30s',
      exec: 'spike',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

export function spike() {
  runMixedRequest();
}
