# Backlog — suggested next increments

Prioritize a small, stable demo and meaningful business cases over a long technology checklist.

| Priority | Feature | Acceptance criteria |
|---|---|---|
| P0 | Verify build and demo on a real Docker-enabled machine | Maven verify, Compose build and smoke script pass; record actual results |
| P1 | External HTTP integration tests | Test valid response, timeout, malformed JSON, HTTP 500 and invalid domain payload with WireMock or MockRestServiceServer |
| P1 | Durable import review | Store import job, source hash, row-level errors, approval status and provenance; retries are idempotent |
| P1 | Customer-specific contract rates | Distinguish spot/contract rates and explicitly test precedence, date overlaps and customer isolation |
| P1 | Excel import | Parse a documented XLSX template with Apache POI; show cell errors, handle locale and unit differences; no silent inference |
| P2 | PDF extraction | Extract selectable text, route uncertain values to review, do not claim scanned PDFs work without OCR |
| P2 | Percentage surcharges | Explicit calculation basis, no circular charges; tests for ordering and rounding |
| P2 | Exchange-rate adapter | Timestamped provider rates, timeout/error path, immutable snapshots and manual fallback with provenance |
| P2 | Security | OIDC, roles for pricing and approval, API authorization, secrets management, audit log |
| P2 | Rate list scaling | Pagination, indexed search, batch charge loading and query measurements |
| P3 | UI improvements | Structured import edit form, quote history/export, loading/error states and browser tests |
| P3 | Resilience and telemetry | Correlation IDs, import metrics, traces and controlled retries; validate the Kubernetes demo |
