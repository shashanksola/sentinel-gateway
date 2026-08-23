import http from 'k6/http';
import { check, sleep } from 'k6';

// Amazon Black Friday Flash Sale Load Test Simulation
export const options = {
    stages: [
        { duration: '10s', target: 20 },   // Warmup: 20 Virtual Users
        { duration: '20s', target: 100 },  // Normal High Traffic: 100 VUs
        { duration: '30s', target: 500 },  // 💥 BLACK FRIDAY FLASH SALE SPIKE: 500 VUs!
        { duration: '10s', target: 0 },    // Cooldown
    ],
    thresholds: {
        http_req_failed: ['rate<0.9'], // Expect throttling under heavy load
    },
};

const BASE_URL = __ENV.TARGET_URL || 'http://localhost:8080';

const endpoints = [
    { method: 'GET', path: '/api/v1/orders' },
    { method: 'POST', path: '/api/v1/login' },
    { method: 'GET', path: '/api/v1/products' },
];

export default function () {
    const ep = endpoints[Math.floor(Math.random() * endpoints.length)];
    const clientIp = `10.0.0.${Math.floor(Math.random() * 20) + 1}`; // 20 distinct client IP buckets

    const params = {
        headers: {
            'Content-Type': 'application/json',
            'X-Forwarded-For': clientIp,
            'X-API-KEY': `black_friday_user_${clientIp}`,
        },
    };

    let res;
    if (ep.method === 'POST') {
        res = http.post(`${BASE_URL}${ep.path}`, JSON.stringify({ item: "FlashSaleDeal" }), params);
    } else {
        res = http.get(`${BASE_URL}${ep.path}`, params);
    }

    check(res, {
        'status is 200 or 429': (r) => r.status === 200 || r.status === 429,
        'rate limit remaining header exists': (r) => r.headers['X-Ratelimit-Remaining'] !== undefined,
    });

    sleep(0.01); // 10ms pacing = High throughput hammering!
}
