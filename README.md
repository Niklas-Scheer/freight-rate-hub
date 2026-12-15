# FreightRate Hub

A Java-based portfolio project for ocean freight rate management, carrier comparison and quotation calculation. Built around a practical freight forwarding workflow, with an explicit human review step for imported rates.

> Independent demonstration project. All carriers, prices, exchange rates and offer documents are synthetic. Not affiliated with or based on any employer's proprietary system.

## Quick start

Requirements: Docker Engine and Docker Compose v2. No local Maven, Node.js or LLM is required for the default demo.

```bash
docker compose up --build -d
./scripts/smoke-test.py
```

Open **http://localhost:8080**. Initial builds download Maven dependencies and container images. The smoke script waits for both services and verifies the default demonstration workflow.

| Application | Address |
|---|---|
| Web interface | http://localhost:8080 |
| Rate API / Swagger | http://localhost:8081/swagger-ui/index.html |
| Import API / Swagger | http://localhost:8082/swagger-ui/index.html |
| Rate health | http://localhost:8081/actuator/health |
| Import health | http://localhost:8082/actuator/health |

Stop with `docker compose down`. To reset the local synthetic database, use `docker compose down -v` (**deletes all locally stored rates and quotations**).

### Five-minute demonstration

1. Open **Rate comparison**. Choose DEHAM → CNSHA, 40' HC, departure 2027-01-12, three containers and EUR per USD = 0.92. The default data contains three matching active rates and one expired rate that must not appear.
2. Compare rates, open a cost breakdown and save a quotation. Copy its ID. Markup means an addition to purchase cost, not a margin on revenue.
3. Open **Rate import**. Download `samples/carrier-rates.csv` and upload it. Two rows are valid; one has reversed validity dates. Verify and approve a valid candidate. Reimporting unchanged data returns the same rate ID; changed data with the same reference produces HTTP 409.
4. Fetch carrier rates. The import service makes a real HTTP request to a simulated carrier endpoint, validates the response and displays a preview. Approve only after checking the data.
5. Retire a rate in **Rate management**. A new quotation can no longer use it; an existing saved quotation remains unchanged and retrievable by ID.

## Architecture

```mermaid
flowchart LR
    Browser --> Frontend[Web UI / Nginx]
    Frontend --> Rate[Rate Service / Java]
    Frontend --> Import[Import Service / Java]
    Rate --> Postgres[(PostgreSQL)]
    Import --> Carrier[Simulated carrier HTTP API]
    Import -. optional .-> Ollama[Local Ollama]
    Prometheus --> Rate
    Prometheus --> Import
    Grafana --> Prometheus
```

- **Rate service** owns the persistent rate register, deterministic pricing and immutable quotation snapshots. Packages separate API, application, domain and persistence concerns.
- **Import service** is stateless and isolates parsing and external/LLM calls. It returns candidates; the browser explicitly submits approved candidates to the rate service, where validation is repeated. The two services do not share database state.
- **Contracts** contains a small, shared wire contract and common validation rules; no shared persistence or service implementation. Services are independently deployable, although contract changes currently require coordinated builds.
- **Frontend** uses standard HTML, CSS and JavaScript. No build tooling is needed. The business logic stays on the server. Nginx routes same-origin API requests.

See [architecture and trade-offs](docs/architecture.md), [business rules](docs/business-rules.md) and [the ADR](docs/adr/0001-service-boundaries.md).

## Technology

Java 21 · Spring Boot 3.5 · Maven · Spring JDBC · PostgreSQL 16 · Flyway · Bean Validation · OpenAPI · JUnit 5 · Mockito · Testcontainers · Docker Compose · Kubernetes manifests · GitHub Actions · Micrometer / Prometheus / Grafana · optional Ollama.

## Repository structure

```text
freight-rate-hub/
├── contracts/                  # Shared request types and validation
├── services/
│   ├── rate-service/           # Domain, use cases, HTTP, persistence
│   └── import-service/         # CSV, carrier API and LLM adapters
├── frontend/                   # Static UI, reverse proxy, carrier fixture
├── infrastructure/
│   ├── kubernetes/             # Local cluster manifests
│   └── monitoring/             # Metrics and dashboard
├── samples/                    # Synthetic CSV and offer text
├── scripts/                    # Smoke test and standalone pricing check
├── docs/                       # Business rules, architecture, backlog
├── .github/workflows/          # Automated build/test and smoke workflow
├── AGENTS.md                   # Codex repository instructions
├── compose.yaml
└── pom.xml
```

## Development

With Java 21 and Maven 3.9 installed:

```bash
mvn verify
```

Unit tests run without a database. The PostgreSQL integration tests use Testcontainers and are skipped if Docker is unavailable. GitHub Actions runs tests on a Docker-enabled runner, then builds the Compose stack and runs the HTTP smoke test. These are configured checks, not a claim that CI has already passed. See [initial verification status](docs/verification.md) for what was actually checked.

To run the backend from IntelliJ, open the root Maven project, start `docker compose -f compose.yaml -f compose.local.yaml up -d postgres` to publish a local database port. Use the default environment variables from the service `application.yml` files. Start `RateApplication` and `ImportApplication`. For the full UI use the standard Compose setup; do not run the local backend and the Compose backend on the same ports at the same time.

A small dependency-free pricing check can also run with Java 21 alone:

```bash
./scripts/check-pricing.sh
```

## Optional AI import (Ollama)

The default application is fully usable without an LLM. AI-assisted extraction is intentionally opt-in and does not create database records automatically. It accepts offer text, not PDF/XLSX files, and returns JSON rate candidates for review.

Example with a host Ollama installation:

```bash
ollama pull qwen2.5:3b
# Ensure the container can reach Ollama via the Docker host gateway.
# Linux: Ollama normally binds only to localhost; use a reachable bind address
# and firewall it from external networks. Never expose an unauthenticated Ollama server publicly.
cp .env.example .env
# Set AI_ENABLED=true in .env; adjust OLLAMA_URL and OLLAMA_MODEL if needed.
docker compose up -d --force-recreate import-service
```

Your model must support Ollama's `/api/chat` JSON output. You can use a different local model by changing `OLLAMA_MODEL`. Do not send customer or employer data. Model outputs can be incomplete or incorrect even when they pass structural validation. Verify every field and all omitted charges against the original offer; do not assume semantic correctness. See `samples/rate-offer.txt`.

## Observability

```bash
docker compose --profile monitoring up -d
```

Prometheus: http://localhost:9090. Grafana: http://localhost:3000 (local demo credentials `admin` / `demo-only`). Open the provisioned **FreightRate Hub · Service health** dashboard for availability, HTTP request volume, errors and latency. Service logs are available via `docker compose logs -f rate-service import-service`.

## Local Kubernetes demo

See [Kubernetes instructions](infrastructure/kubernetes/README.md). Local manifests include deployments, services, health probes, and resource requests/limits. They are demonstration configurations, not production infrastructure.

## API overview

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/rates` | Latest 200 rate records |
| POST | `/api/rates` | Create or idempotently reuse a rate |
| POST | `/api/rates/{id}/retire` | Deactivate a rate |
| POST | `/api/quotes/compare` | Compare matching rates with an explicit FX snapshot |
| POST | `/api/quotes` | Save an immutable quotation |
| GET | `/api/quotes/{id}` | Retrieve a saved quotation |
| POST | `/api/imports/csv` | Preview a UTF-8 CSV upload |
| GET | `/api/imports/carrier` | Preview carrier API response |
| POST | `/api/imports/ai` | Preview optional local LLM extraction |

```bash
curl -s http://localhost:8080/api/quotes/compare \
  -H 'Content-Type: application/json' \
  -d '{"origin":"DEHAM","destination":"CNSHA","equipment":"HIGH_CUBE_40","departure":"2027-01-12","containers":3,"markupPercent":10,"eurRates":{"USD":0.92,"GBP":1.17}}'
```

## Current scope and limitations

This MVP supports port-to-port FCL ocean freight with fixed surcharges (container, TEU, shipment), EUR quotations, manual exchange rates, CSV import, a simulated carrier API and optional text-based LLM extraction. It does not yet include live rates, real carrier credentials, customer contracts, spreadsheet/PDF parsing, percentage surcharges, user accounts or an audit log of import approval. Preview state is not persisted. The local demo uses fixed database credentials, exposes APIs without authentication, and is bound to localhost in Compose. Do not deploy publicly or use it for business quotations without additional security, domain validation, auditability and operational work.

The project is intentionally small. See [the backlog](docs/backlog.md) for high-value next steps and [AI-assisted development notes](docs/ai-development-workflow.md) for how to continue with Codex without sacrificing quality.
