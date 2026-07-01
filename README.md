# spring-resilient-edge-seed

[![CI](https://github.com/tyussef/spring-resilient-edge-seed/actions/workflows/ci.yml/badge.svg)](https://github.com/tyussef/spring-resilient-edge-seed/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-blue)](https://adoptium.net)
[![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen)](https://spring.io/projects/spring-boot)

Community seed project that demonstrates **Senior-level Spring Boot** patterns in a single, runnable application.

## What it is

A **Resilient Public Data Aggregator**: queries a public institution registry (via JSONPlaceholder as demo), lets users mark favorites and add notes, and keeps responding gracefully when the external API is slow or down.

## Stack

| Technology | Version | Role |
|---|---|---|
| Java | 21 | Runtime (records, sealed types, virtual thread-ready) |
| Spring Boot | 3.3.x | Framework |
| Spring Data JPA + Hibernate | 6.x | ORM |
| Liquibase | 4.x | DB migration & seed data |
| Resilience4j | 2.2.x | Circuit Breaker + Rate Limiter |
| Micrometer + Prometheus | - | Metrics & observability |
| Caffeine | - | Local in-process cache (dev/test) |
| H2 | - | Embedded DB (dev/test — no Docker needed) |
| PostgreSQL 16 + Redis 7 | - | Production stores (docker profile) |
| springdoc-openapi | 2.5.x | Swagger UI |

---

## Quick start (no Docker needed)

**Prerequisite:** JDK 21 must be installed and `JAVA_HOME` must point to it.

```bash
# Check your Java version
java -version   # must be 21.x

# Make the wrapper executable (once after cloning)
chmod +x mvnw

# Run with the dev profile (H2 in-memory, H2 console at /h2-console)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Run all tests
./mvnw clean verify
```

Endpoints once running:
```
GET  http://localhost:8080/api/v1/institutions
GET  http://localhost:8080/api/v1/institutions/post-1
POST http://localhost:8080/api/v1/institutions/post-1/favorites   (add Idempotency-Key header)
POST http://localhost:8080/api/v1/institutions/post-1/comments    (add Idempotency-Key header)
GET  http://localhost:8080/actuator/health
GET  http://localhost:8080/actuator/metrics
GET  http://localhost:8080/swagger-ui.html
```

---

## Architecture: Hexagonal (Ports & Adapters)

```
┌─────────────────────────────────────────────────────────────┐
│                         domain/                             │
│  model: PublicEntity, Comment, InstitutionSummary          │
│  port/in: QueryPublicEntitiesUseCase, ...                  │
│  port/out: InstitutionRepositoryPort, PublicEntityProvider  │
│  NO Spring, NO JPA, NO framework dependencies              │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│                       application/                          │
│  QueryPublicEntitiesService, ManageFavoritesService, ...   │
│  Implements port/in, depends only on port/out interfaces   │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│                     infrastructure/                         │
│  persistence/  → JPA entities, @EntityGraph, projections   │
│  external/     → WebClient + Circuit Breaker + fallbacks   │
│  web/          → Controllers, GlobalExceptionHandler        │
│  observability/ → AtomicInteger + volatile + Micrometer    │
│  config/       → CacheConfig, WebMvcConfig, OpenApiConfig  │
└─────────────────────────────────────────────────────────────┘
```

### Trade-off: why Hexagonal and not a classic layered (Service/Repository) architecture?

| | Layered | Hexagonal |
|---|---|---|
| Boilerplate | Less | More (ports = extra interfaces) |
| Testability | Service tests need DB mocks | Service tests need no Spring context |
| Framework coupling | Services import JPA/Spring | Domain is pure Java — swap frameworks without touching business logic |
| Recommended when | CRUD apps, short lifecycles | Long-lived apps, multiple adapters (REST + event-driven), strong test discipline |

For a seed with an educational goal, Hexagonal is the right choice: it forces you to think in terms of what the system *does* (ports/use cases) vs. *how* it does it (adapters).

---

## Key patterns explained

### 1. JPA + Liquibase ownership

**Liquibase owns the schema. JPA validates it.**

`spring.jpa.hibernate.ddl-auto=validate` means Hibernate NEVER generates DDL — it only checks at startup that the entity mappings match the Liquibase-created tables. This prevents accidental schema changes in production from a mis-configured `ddl-auto=update`.

Changesets are in `src/main/resources/db/changelog/`:
- `001` — creates `institution` table
- `002` — creates `comment` table with FK
- `003` — seeds 3 sample institutions

### 2. Anti N+1 with @EntityGraph and DTO Projections

**The N+1 problem:** loading N institutions and then accessing `institution.getComments()` for each fires 1 + N SQL queries (1 for the list, 1 per institution for the LAZY collection). With 100 institutions that's 101 queries.

Two solutions used in this project:

```java
// For detail view — load WITH comments in a single LEFT JOIN
@EntityGraph(attributePaths = "comments")
Optional<InstitutionJpaEntity> findWithCommentsByExternalId(String externalId);

// For list view — only fetch summary columns, never touch comments
List<InstitutionSummaryProjection> findAllProjectedBy();
```

`InstitutionRepositoryTest` demonstrates both by counting Hibernate statistics (query count).

### 3. Resilience4j Circuit Breaker + Rate Limiter

```
External API call
     │
     ▼
[Rate Limiter] — max 20 req/sec → RequestNotPermitted (429)
     │
     ▼
[Circuit Breaker]
  CLOSED ──(50% failures in 10 calls)──► OPEN ──(10s)──► HALF-OPEN
     │                                      │
  normal call                         fallback() called immediately
                                      (no network hop, no timeout)
```

The fallback returns an empty list or `Optional.empty()` and sets `degradedMode=true`, which is exposed as a Micrometer metric (`aggregator.degraded.mode`).

### 4. Idempotency-Key header

Prevents duplicate processing when clients retry POST requests:

```
Client → POST /comments  (Idempotency-Key: abc-123)
           │
           ▼
    IdempotencyInterceptor.preHandle()
           │── key seen? → 409 Conflict
           │── key new?  → allow request
    Response 201
           │
    IdempotencyInterceptor.afterCompletion()
           └── status 2xx → store "abc-123" in Caffeine cache (24h TTL)

Client retries → POST /comments  (Idempotency-Key: abc-123) → 409 Conflict
```

**Trade-off:** the key is stored only after a successful response. A failed first attempt (500) allows a retry. After the TTL (24h), duplicates can slip through — for production, use Redis with a longer TTL.

### 5. Java Memory Model (JMM) — AtomicInteger + volatile

```java
// AtomicInteger: CAS-based counter — thread-safe without synchronization
private final AtomicInteger successCount = new AtomicInteger(0);

// volatile: guarantees cross-thread visibility of a single flag
// Without volatile, JVM may cache degradedMode in a thread's registers,
// and other threads may never see the updated value.
private volatile boolean degradedMode = false;
```

Rule of thumb:
- `AtomicInteger/AtomicBoolean`: need atomic read-modify-write (compare-and-set)
- `volatile`: single-writer/multi-reader flag (visibility only, no atomicity)
- `synchronized/Lock`: compound operations (check-then-act) that must be atomic

### 6. Observability — detecting memory leaks via Actuator

```bash
# Watch heap usage (saw-tooth pattern = healthy GC; monotonic growth = leak)
watch -n 5 'curl -s http://localhost:8080/actuator/metrics/jvm.memory.used?tag=area:heap'

# Check GC activity
curl http://localhost:8080/actuator/metrics/jvm.gc.pause

# Custom metrics from this app
curl http://localhost:8080/actuator/metrics/aggregator.requests.successful
curl http://localhost:8080/actuator/metrics/aggregator.degraded.mode

# Circuit breaker state
curl http://localhost:8080/actuator/circuitbreakers
```

### 7. Docker — multi-stage build

Stage 1 uses the full Maven+JDK image (700 MB+) to compile.
Stage 2 uses only the JRE (200 MB) to run the resulting JAR.
The final image is ~220 MB vs ~750 MB for a naive single-stage build.

---

## Running with Docker (when Docker Desktop WSL integration is enabled)

```bash
docker compose up --build

# Verify
curl http://localhost:8080/actuator/health
```

The `docker` Spring profile activates PostgreSQL + Redis automatically via `application-docker.yml`.

---

## Test coverage

| Test class | Type | What it verifies |
|---|---|---|
| `PublicEntityTest` | Unit | equals/hashCode by business key, defensive copy |
| `QueryPublicEntitiesServiceTest` | Unit | Mockito, orchestration, no N+1 in service layer |
| `InstitutionRepositoryTest` | @DataJpaTest | @EntityGraph (1 query), DTO projection (1 query), Liquibase |
| `PublicDataApiClientTest` | @SpringBootTest + WireMock | Circuit breaker open/fallback behavior |
| `PublicEntityControllerTest` | @WebMvcTest | 404 ProblemDetail, 409 idempotency, 400 validation |
| `AggregatorApplicationTest` | @SpringBootTest | Smoke: full context loads |

```bash
./mvnw clean verify
```
