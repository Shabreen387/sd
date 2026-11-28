# SwiftDispatch — Real-Time Logistics Telemetry & Courier Tracking Platform (PS013)

End-to-end parcel tracking. Customers book shipments and follow them checkpoint by checkpoint, and they get an alert at every milestone. The backend is a set of Spring Boot microservices. Eureka handles discovery, a Spring Cloud Gateway validates JWTs at the edge, and Feign plus Spring Cloud LoadBalancer carry the service-to-service calls. The frontend is React.

```mermaid
flowchart LR
    UI[React frontend<br/>nginx :3000] -->|/api, /auth| GW[API Gateway :8080<br/>JWT filter + lb:// routes]
    GW --> AUTH[Auth Service<br/>issues JWT]
    GW --> SHIP[Shipment Service ×2]
    GW --> TRK[Tracking Service ×2]
    GW --> NOTI[Notification Service ×2]
    SHIP -- Feign: init / summaries / cancel --> TRK
    TRK -- Feign: milestone alerts --> NOTI
    TRK -. simulator tick<br/>ShedLock .-> TRK
    EUREKA[(Eureka :8761)]
    GW & AUTH & SHIP & TRK & NOTI -. register / discover .-> EUREKA
    AUTH & SHIP & TRK & NOTI --> PG[(PostgreSQL<br/>DB per service)]
```

| Live tracking | My shipments | Dispatch console |
|---|---|---|
| ![](docs/screenshots/live-tracking.png) | ![](docs/screenshots/my-shipments.png) | ![](docs/screenshots/dispatch-console.png) |

## Services

| Module | Port | Responsibility |
|---|---|---|
| `eureka-server` | 8761 | Service registry. Every service registers here. The gateway and Feign clients resolve `lb://<service>` through it. |
| `api-gateway` | 8080 | Single entry point. `JwtAuthenticationFilter` rejects any `/api/**` call without a valid token, strips spoofed identity headers, and forwards `X-User-Name` / `X-User-Role`. Routes round-robin across instances. |
| `auth-service` | 8081 | Register / login with BCrypt-hashed passwords, issues HS-signed JWTs (`sub`, `role`, `name`). Seeds `admin/admin123` (dispatcher) and `demo/demo123` (customer). |
| `shipment-service` | 8082 | Booking, weight-based pricing and quotes, tracking-number generation, ownership checks, cancellation. Starts tracking through Feign and **rolls the booking back** if Tracking is unreachable. |
| `tracking-service` | 8083 | Live status and location, journey log, routing over 30 hub cities. A scheduled **simulator** moves every active parcel to its next checkpoint. **ShedLock** makes sure only one replica runs it per tick. Dispatchers can push or override checkpoints. Sends milestone alerts through Feign. |
| `notification-service` | 8084 | Stores per-user alerts (inbox, unread count, mark read) and dispatches simulated e-mail/SMS. The SMS goes to the receiver for out-for-delivery and delivered. |
| `frontend` | 3000 | React + Vite UI: sign-in, booking with live quote, shipment cards, a live route map and journey log, an alerts drawer, a dispatcher console, and a "served by" strip that shows load balancing as it happens. |

### The inter-service chain

```
POST /api/shipments ─► Gateway (JWT ok) ─► Shipment Service
                                              │  Feign  POST /internal/tracking
                                              ▼
                                         Tracking Service ── BOOKED event
                                              │  Feign  POST /internal/notifications
                                              ▼
                                         Notification Service ── "Shipment booked" alert
Simulator (every tick, one replica): BOOKED → PICKED_UP → IN_TRANSIT (checkpoint 1..N) → OUT_FOR_DELIVERY → DELIVERED
                                     each milestone ─► Notification Service
```

The gateway has no route for `/internal/**`, so internal endpoints can only be called from inside the network.

## Run it

### Docker (full stack, with replicas)

```bash
docker compose up --build
```

- UI: http://localhost:3000. Sign in as `demo / demo123` (customer) or `admin / admin123` (dispatcher)
- Gateway: http://localhost:8080 · Eureka dashboard: http://localhost:8761

Shipment, tracking and notification each run **2 replicas**. Open a shipment and watch the "Served by" strip at the bottom: requests alternate between instances.

Parcels advance every 15 s by default. Change that with `SIMULATOR_STEP_SECONDS=5 docker compose up`.

### Without Docker

Needs Java 17+ and Maven 3.9+. Uses in-memory H2 and one instance of each service.

```bash
scripts/run-local.sh          # builds and starts Eureka, then every service
cd frontend && npm install && npm run dev   # http://localhost:5173 (proxies to :8080)
scripts/stop-local.sh
```

## Tests

```bash
mvn verify                          # unit + integration tests, all modules
cd frontend && npm test             # frontend helpers (Vitest)
node scripts/smoke-test.mjs         # end-to-end against a running stack
```

| Module | Unit tests | Integration tests (Spring context + H2 + MockMvc/WebTestClient) |
|---|---|---|
| eureka-server | — | registry boots and reports UP |
| api-gateway | `JwtUtilTest`: valid, expired, wrong-key tokens; open paths | `GatewaySecurityIntegrationTest`: 401 without/with bad token, a valid token passes the filter, `/auth` is open |
| auth-service | `JwtServiceTest`, `AuthServiceTest` (hashing, duplicates, bad password) | register → login → validate, seeded admin, validation errors |
| shipment-service | `PricingCalculatorTest`, `TrackingNumberGeneratorTest`, `ShipmentServiceTest` (Feign mocked: rollback on outage, ownership, cancellation) | booking + listing with live status, 400/401/503 paths, quotes |
| tracking-service | `ProgressEngineTest`, `CityDirectoryTest`, `TrackingServiceTest`, `TrackingSimulatorTest`, `NotificationPublisherTest` | init → advance → track with journey log, role checks, manual override, cancel rules, batch summaries |
| notification-service | `NotificationDispatcherTest`, `NotificationServiceTest` | inbox per user, filters, unread count, mark-all-read, validation |

`scripts/smoke-test.mjs` checks the deployed system end to end through the gateway:

- JWT enforcement, and that `/internal` is not exposed
- booking down the full Shipment → Tracking → Notification chain
- role checks
- the milestone alerts
- that repeated requests are spread across more than one instance

CI (`.github/workflows/ci.yml`) runs all three: `mvn verify`, the frontend build and tests, then `docker compose up --wait` followed by the smoke test.

## API (through the gateway)

| Method & path | Who | Notes |
|---|---|---|
| `POST /auth/register`, `POST /auth/login` | anyone | returns `{ token, role, ... }` |
| `GET /auth/validate` | token holder | introspect a token |
| `POST /api/shipments` | customer | book; returns tracking number, price, live status |
| `GET /api/shipments` | customer / admin | own shipments (admin: all), merged with live status |
| `GET /api/shipments/{tn}` · `POST /api/shipments/{tn}/cancel` | owner / admin | cancel only before pickup |
| `GET /api/shipments/quote?weightKg=&serviceType=` | any | price quote (INR) |
| `GET /api/tracking/{tn}` | any signed-in user | status, progress, coordinates, ETA, journey log |
| `GET /api/tracking/cities` | any | hub cities with coordinates |
| `POST /api/tracking/{tn}/advance` · `PUT /api/tracking/{tn}/status` | admin | push next checkpoint / override `{status, location, note}` |
| `GET /api/notifications[?trackingNumber=]` · `GET /api/notifications/unread-count` | owner | alert inbox |
| `PUT /api/notifications/{id}/read` · `PUT /api/notifications/read-all` | owner | |

## Configuration

| Variable | Default | Used by |
|---|---|---|
| `JWT_SECRET` | dev value (≥ 32 chars) | gateway, auth: **must match, change in production** |
| `JWT_EXPIRATION_MS` | 86400000 | auth |
| `EUREKA_URL` | `http://localhost:8761/eureka` | all clients |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | in-memory H2 | auth, shipment, tracking, notification |
| `SIMULATOR_ENABLED`, `SIMULATOR_STEP_SECONDS`, `SIMULATOR_TICK_MS` | true, 15, 5000 | tracking |

## Design notes

- **High availability.** Stateless services behind Eureka with several replicas. The gateway caches the registry briefly (5 s), so dead instances drop out quickly. Postgres holds all state, so any replica can serve any request.
- **Consistency.** Booking and tracking initialisation succeed or fail together: Shipment rolls back if Tracking is down. Notifications are best-effort, so an outage never blocks a location update. `@Version` optimistic locking protects tracking records when the simulator and a dispatcher update the same parcel at once.
- **Security.** JWT is validated once at the edge. Downstream services trust only gateway-set identity headers, which the gateway strips from incoming requests first. Services are not published to the host in Compose. Role checks (customer vs dispatcher) are in the services.
- **Swapping in real feeds.** `TrackingSimulator` stands in for courier GPS/scanner input: a real feed would call `TrackingService.advance/updateStatus`. `NotificationDispatcher` is the single place to plug in SES/SendGrid/Twilio.
- **Schema.** Hibernate `ddl-auto: update` keeps the demo self-contained. Use Flyway/Liquibase for production. On a cold first start, two replicas can race to create tables. If one exits, the `restart` policy brings it back.
