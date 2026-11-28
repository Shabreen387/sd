#!/usr/bin/env node
// End-to-end check of a running SwiftDispatch deployment, entirely through the API Gateway.
// Usage: node scripts/smoke-test.mjs [gatewayUrl]   (default http://localhost:8080, Node 18+)
const GW = process.argv[2] || process.env.GATEWAY_URL || 'http://localhost:8080';
let failures = 0;

function check(ok, label, detail = '') {
  console.log(`${ok ? '  ✔' : '  ✘'} ${label}${detail ? ` — ${detail}` : ''}`);
  if (!ok) failures++;
  return ok;
}

async function call(path, { method = 'GET', token, body } = {}) {
  const res = await fetch(GW + path, {
    method,
    headers: {
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { json = text; }
  return { status: res.status, json, servedBy: res.headers.get('x-served-by') };
}

async function login(username, password) {
  const r = await call('/auth/login', { method: 'POST', body: { username, password } });
  check(r.status === 200, `login as ${username}`, `HTTP ${r.status}`);
  return r.json?.token;
}

console.log(`SwiftDispatch smoke test against ${GW}\n`);

console.log('1. Security');
check((await call('/api/shipments')).status === 401, 'request without JWT is rejected with 401');
check((await call('/api/shipments', { token: 'forged.token.value' })).status === 401, 'forged JWT is rejected');
check((await call('/internal/tracking/summaries', { method: 'POST', body: [] })).status === 404,
  'internal service endpoints are not reachable through the gateway');

const customer = await login('demo', 'demo123');
const admin = await login('admin', 'admin123');
if (!customer || !admin) {
  console.error('\nCannot continue without tokens. Are all services registered in Eureka?');
  process.exit(1);
}

console.log('\n2. Booking (Shipment Service → Tracking Service → Notification Service)');
const booked = await call('/api/shipments', {
  method: 'POST', token: customer,
  body: {
    senderName: 'Smoke Test', senderPhone: '+91 90000 00001', receiverName: 'Ravi Kumar',
    receiverPhone: '+91 90000 00002', receiverAddress: '1 Test Street', origin: 'Mumbai',
    destination: 'Delhi', weightKg: 2.5, packageDescription: 'Smoke test parcel', serviceType: 'EXPRESS',
  },
});
check(booked.status === 201, 'shipment booked', `HTTP ${booked.status} ${booked.json?.message ?? ''}`);
const tn = booked.json?.trackingNumber;
check(/^SD\d{6}[A-Z0-9]{6}$/.test(tn ?? ''), 'tracking number issued', tn);
check(booked.json?.liveStatus === 'BOOKED', 'tracking initialised synchronously', booked.json?.liveStatus);

console.log('\n3. Live tracking');
let t = await call(`/api/tracking/${tn}`, { token: customer });
check(t.status === 200 && t.json.status === 'BOOKED', 'customer can track the parcel', t.json?.currentLocation);
check((await call(`/api/tracking/${tn}/advance`, { method: 'POST', token: customer })).status === 403,
  'customers cannot move parcels');
for (let i = 0; i < 2; i++) await call(`/api/tracking/${tn}/advance`, { method: 'POST', token: admin });
t = await call(`/api/tracking/${tn}`, { token: customer });
check(t.json?.status === 'IN_TRANSIT', 'dispatcher advanced parcel to IN_TRANSIT',
  `${t.json?.currentLocation}, ${t.json?.progress}%`);
check(t.json?.events?.length >= 3, 'journey log records each checkpoint', `${t.json?.events?.length} events`);

console.log('\n4. Notifications');
await new Promise((r) => setTimeout(r, 500));
const n = await call(`/api/notifications?trackingNumber=${tn}`, { token: customer });
const types = (n.json || []).map((x) => x.type);
check(types.includes('BOOKED') && types.includes('PICKED_UP') && types.includes('IN_TRANSIT'),
  'customer alerted at each milestone', types.join(', '));

console.log('\n5. Load balancing (round robin across Eureka instances)');
const seen = {};
for (let i = 0; i < 20; i++) {
  const r = await call(`/api/tracking/${tn}`, { token: customer });
  seen[r.servedBy] = (seen[r.servedBy] || 0) + 1;
}
Object.entries(seen).forEach(([k, v]) => console.log(`     ${k}: ${v} requests`));
check(Object.keys(seen).length >= 2, 'tracking requests spread over multiple instances',
  `${Object.keys(seen).length} instance(s)`);

console.log('\n6. Cancellation rules');
const c = await call(`/api/shipments/${tn}/cancel`, { method: 'POST', token: customer });
check(c.status === 409, 'cannot cancel after pickup', `HTTP ${c.status}`);

console.log(failures === 0 ? '\nAll checks passed.' : `\n${failures} check(s) failed.`);
process.exit(failures === 0 ? 0 : 1);
