# ADR 0001 — Separate rate calculation from ingestion

Status: Accepted for MVP.

## Context
Operational rate search and quotation creation require reliable, deterministic behavior. External imports and LLM extraction can be slow, unavailable or invalid.

## Decision
Use a rate service owning the database and an independent stateless import service. Share only wire contracts. The frontend submits explicitly approved drafts to the rate API. Do not introduce a broker, service discovery framework or distributed transactions until a durable ingestion workflow warrants them.

## Consequences
The services can run and fail independently; rate calculations need no LLM. Integration boundaries are visible and testable. The shared contract requires coordinated changes. Browser-side coordination is simple but does not provide persisted import jobs or trustworthy approval audit evidence. A modular monolith would be a valid alternative for a real small team; the two-service layout is chosen here to demonstrate relevant distributed-system boundaries without excessive infrastructure.
