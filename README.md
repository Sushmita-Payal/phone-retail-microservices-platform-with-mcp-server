# Phone Retail Chain Management System

A production-oriented Java microservices portfolio project demonstrating independently deployable Spring Boot services, OAuth2/JWT security, Kafka-based Saga orchestration, concurrency-safe stock reservation, Redis caching and rate limiting, Resilience4j circuit breaking, observability, and automated tests.

## Architecture

```text
Angular / API client
        |
        v
API Gateway :8080 ---- Keycloak :8180
   |       |       |
   v       v       v
Store    Order   Inventory
:8081    :8083    :8082
  |        |        |
Redis    Kafka <----+
           |
           v
       Payment :8084 ---- Circuit breaker ---- WireMock provider :9099
```

All services use separate logical MongoDB databases while sharing one MongoDB instance locally.

| Service | Responsibility | Database |
|---|---|---|
| API Gateway | Routing, JWT validation, RBAC, rate limiting, correlation IDs | None |
| Store | Product catalog and Redis cache-aside access | `store_db` |
| Inventory | Atomic stock reservation and release | `inventory_db` |
| Order | Order lifecycle and Saga orchestration | `order_db` |
| Payment | Idempotent payment attempts and provider isolation | `payment_db` |

## Technology baseline

- Java 21
- Spring Boot 4.1.1
- Spring Cloud 2025.1.3
- MongoDB 8
- Kafka 3.9
- Redis 7.4
- Keycloak 26
- Testcontainers, JUnit 5, Mockito, WireMock, k6

GitHub Actions runs `mvn clean verify` on every push to `main` and on pull requests.

## Saga flow

```text
POST /api/orders
  -> REST call to Store Service (server-side price and active-product validation)
  -> PENDING
  -> ReserveInventoryCommand
  -> INVENTORY_RESERVED or INVENTORY_REJECTED
  -> ProcessPaymentCommand
  -> PAYMENT_COMPLETED or PAYMENT_FAILED
  -> CONFIRMED or CANCELLED
```

On payment failure, Order Service publishes `ReleaseInventoryCommand`. This is a Saga compensation, not a database rollback. Duplicate events are ignored through conditional state transitions and idempotent reservation/payment logic.

> The demonstration order endpoint intentionally accepts one product line per order. This keeps the atomic reservation and compensation behavior easy to inspect. Extend the Saga with a reservation command per line for multi-item orders.

## Build and run

Prerequisites: Java 21, Maven 3.9+, Docker, and Docker Compose.

```bash
mvn clean verify
docker compose up --build
```

The Dockerfiles copy the jars produced by `mvn clean verify`, so package the project before starting Compose.

Health check:

```bash
curl http://localhost:8080/actuator/health
```

## Local Keycloak setup

Copy `.env.example` to `.env`, then set private local values for
`KEYCLOAK_ADMIN_USERNAME` and `KEYCLOAK_ADMIN_PASSWORD`. The `.env` file is
ignored by Git and must never be committed.

After Keycloak starts, sign in to `http://localhost:8180/admin`. Select the
`phone-retail` realm and create local test users with the `CUSTOMER` or `ADMIN`
realm role. Use permanent passwords and leave required actions empty.

The realm enables Direct Access Grants only to make command-line testing easy. A browser UI should use Authorization Code Flow with PKCE, and production should disable the password grant.

Get an admin access token for local testing:

```bash
TOKEN=$(curl -s -X POST \
  http://localhost:8180/realms/phone-retail/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  -d 'client_id=phone-retail-ui' \
  -d "username=$PHONE_RETAIL_ADMIN_USERNAME" \
  -d "password=$PHONE_RETAIL_ADMIN_PASSWORD" \
  -d 'grant_type=password' | jq -r '.access_token')
```

Keep these shell variables local and never commit their values. In Postman, set
the `adminUsername` and `adminPassword` collection variables locally before
running **Get Admin Token**.

## Try the application

Create a product as admin:

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "productId":"PHONE-101",
    "name":"Galaxy Demo",
    "brand":"Samsung",
    "description":"Demo phone",
    "price":74999,
    "active":true
  }'
```

Create inventory as admin:

```bash
curl -X PUT http://localhost:8080/api/inventory/PHONE-101 \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"productId":"PHONE-101","availableQuantity":100}'
```

Browse products without authentication:

```bash
curl http://localhost:8080/api/products
```

Create an order using a customer token:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":"PHONE-101","quantity":1}]}'
```

The initial response is `202 Accepted` with status `PENDING`. Poll `GET /api/orders/{orderId}` to see it become `CONFIRMED` or `CANCELLED`.
The Order Service obtains the price from Store Service; it never trusts a price supplied by the client. The call is protected by a Resilience4j circuit breaker.

After completion, inspect the payment with `GET /api/payments/orders/{orderId}`.

## Postman

Import `postman/Phone-Retail-System.postman_collection.json`. Run **Get Admin Token** first; its test script stores the JWT for the remaining requests.

## Concurrency handling

Inventory Service uses a single conditional MongoDB update:

```text
productId matches
AND availableQuantity >= requestedQuantity
AND orderId has not already reserved stock
```

The update decrements available stock, increments reserved stock, and appends the reservation atomically. `InventoryConcurrencyIT` starts MongoDB with Testcontainers and verifies that 200 simultaneous requests against stock of 50 produce exactly 50 successful reservations and never oversell.

## Reliability design

- Kafka buffers Saga commands while a consumer is temporarily unavailable.
- Consumers use order state and business keys to make duplicate delivery safe.
- Payment Service checks `orderId` before charging again.
- Resilience4j opens the circuit after repeated payment-provider failures.
- Failed payment triggers inventory compensation.
- Gateway creates and propagates `X-Correlation-ID`.
- Gateway removes a client-supplied `X-User-ID` and replaces it with the validated JWT subject.
- Actuator exposes health, readiness, metrics, cache, gateway, and circuit-breaker information.

### Production hardening still required

This repository demonstrates the patterns, but real financial production use should additionally include:

- Transactional outbox or change-stream based event publication
- Schema Registry with Avro/Protobuf compatibility rules
- Kafka retry topics and dead-letter topics
- TLS and secret management through Vault/Kubernetes Secrets
- JWT validation in downstream services for zero-trust deployments
- Multi-node Kafka, MongoDB replica set, Redis HA, backups and disaster recovery
- OpenTelemetry traces and centralized logs
- Provider-level idempotency keys and reconciliation jobs
- Kubernetes manifests, autoscaling and network policies

## Testing

```bash
mvn test
```

The Testcontainers concurrency test is named `InventoryConcurrencyIT`. Maven Surefire runs unit tests; run the integration test explicitly when Docker is available:

```bash
mvn -pl inventory-service -Dtest=InventoryConcurrencyIT test
```

Run the catalog load test after starting the stack:

```bash
k6 run scripts/load-test.js
```

The initial thresholds are less than 1% errors and p95 latency below 250 ms. Treat results as environment-specific and record only measurements you actually reproduce.

## Why a monorepo?

The repository is convenient for one developer, but each service remains an independent build artifact, runtime process, database owner, Docker image, and scaling unit. A larger organization could move services to separate repositories without changing the runtime architecture.
