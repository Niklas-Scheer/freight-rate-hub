# Agent instructions — FreightRate Hub

## Goal
Keep this a comprehensible, professional Java portfolio project for freight forwarding. Favor small, reviewable changes and demonstrable business value over speculative abstractions. Use English for source code, tests, commits and repository documentation.

## Before editing
1. Read `README.md`, `docs/business-rules.md` and `docs/architecture.md`.
2. Inspect the relevant service and tests; do not invent missing requirements.
3. State the intended change and choose the smallest sufficient solution. Ask about ambiguous freight semantics instead of guessing.

## Architecture constraints
- `rate-service` owns rates, pricing and quotation snapshots. `import-service` owns parsing and external calls. Keep the importer stateless until persistence is explicitly required.
- API controllers validate and delegate; application services coordinate use cases; domain logic must remain independent of Spring and I/O; repositories own SQL.
- `contracts` contains only wire types and shared boundary validation, not persistence or service internals. Do not share a database across services.
- The frontend never calculates authoritative prices or bypasses server validation. Use textContent for untrusted data; avoid unsafe HTML injection.
- Do not add frameworks, dependencies or new microservices without explaining the need.

## Domain invariants
- Use BigDecimal for all monetary amounts and FX; never double/float. EUR per source currency is the FX direction. Round each charge line to two decimals using HALF_UP, then sum; markup is applied to cost.
- PER_CONTAINER = container quantity, PER_TEU = quantity times equipment TEU, PER_SHIPMENT = once. Base ocean freight is per container.
- Rates match origin/destination/equipment and inclusive validity at departure, and must be active. A missing FX rate is an error, never a default of 1.
- Rates are immutable except retirement. Corrections use a new version reference. Quotations are immutable snapshots. Keep import idempotency and conflicts intact.
- Never trust AI extraction or external payloads. Validate candidates, surface uncertainties, and require explicit human review before persistence. Do not invent missing data.

## Quality and checks
- Add or update tests for business rules, invalid input and failure paths. Prefer pure domain tests; use Testcontainers for PostgreSQL and HTTP fakes for integrations.
- Run `mvn verify` from the root; run `node --check frontend/app.js` when modifying JS; for end-to-end changes run Compose and `./scripts/smoke-test.py` on a Docker-enabled system.
- If a check cannot run, report that explicitly. Never claim passing tests that were not executed. Do not weaken existing assertions to make a test pass.
- Use new Flyway migrations for schema changes; never edit a migration already applied in another environment. Avoid broad refactors unrelated to the requested task.
- Keep OpenAPI, samples and README current. Update an ADR when changing service boundaries or important design decisions.
- Keep secrets out of Git and prompts. Do not use proprietary source code or actual carrier/customer data. No external actions or pushes without the user's instruction.

## Completion report
Summarize what changed, key trade-offs, tests actually executed, any failures or limitations, and suggested next steps. Keep the diff easy for a human to review.
