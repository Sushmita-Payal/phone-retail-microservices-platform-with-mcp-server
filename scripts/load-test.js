import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    browse_products: {
      executor: 'constant-arrival-rate',
      rate: 100,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 20,
      maxVUs: 100
    }
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<250']
  }
};

export default function () {
  const response = http.get('http://localhost:8080/api/products');
  check(response, { 'status is 200': (r) => r.status === 200 });
}

