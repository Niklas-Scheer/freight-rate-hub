# Architecture

## Boundaries
Rate service: HTTP controller -> application service -> pricing domain / JDBC repositories. PostgreSQL is the source of truth. Flyway manages schema and synthetic demo data. The pricing engine is pure Java and has no Spring dependency, making calculations easy to unit test. The persistence layer uses explicit SQL rather than an ORM to keep transactional behavior visible.

Import service: HTTP controller -> import application service -> CSV reader or external HTTP client -> validation -> preview response. A slow LLM cannot block the rate service's own request threads. The browser coordinates approval by sending a draft to the rate API. The importer currently needs no persistent store. This is a deliberately lightweight demonstration of two independently deployable services, not a distributed workflow engine.

## Consistency
Creation and charge insertion happen in one database transaction. A unique external_reference and PostgreSQL ON CONFLICT handle concurrent duplicate imports. The service compares the normalized candidate to the existing data and rejects changed data under the same reference. Quotation creation locks its selected rate; retirement and quotation creation serialize on that row. The quote is stored in the same transaction. The snapshot is JSONB for straightforward historical retrieval, with no mutable pointer as its sole source of truth.

## Operational choices
Nginx serves the static frontend and forwards requests to internal services. Compose binds published ports to localhost. Service health and HTTP metrics are exposed via Actuator. Import HTTP clients have bounded connect/read timeouts. Errors use HTTP problem details; external error details are not exposed to users. No automatic retries are configured yet; do not retry mutations blindly. Logs use Spring Boot's default console output.

## Trade-offs and follow-up
- No authentication, persisted audit trail, secrets management, production-grade observability, or real external integrations. Local demo only.
- CSV and AI previews are transient. A later durable import workflow could store original files, review decisions and provenance with access controls and retention policy.
- Rate listing is bounded to 200 rows and charge hydration uses a simple per-rate query. For production volumes add pagination and batch loading, then measure query plans. Search also needs bounded pagination before large datasets.
- The simulated carrier endpoint is static JSON served by Nginx. HTTP calls are real; the carrier is not. A dedicated stub and WireMock tests would make failure scenarios more explicit.
- Manual FX is intentional to preserve determinism without live dependencies. Later integrate a vetted provider with timestamped snapshots.
- Docker Compose is the primary workflow. Kubernetes manifests use ephemeral storage for the local demo, not production deployment.
