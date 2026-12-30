# ADR-0002: MongoDB Document Persistence and Redis Caching

- **Status:** Accepted
- **Date:** 2026-12-30

## Context
Medical reports, OCR extractions, heterogeneous lab measurements, health twin observations, and AI chat histories have semi-structured, evolving schemas. Frequent dashboard reads also benefit from low-latency caching.

## Decision
- Use **MongoDB 7.0** (Spring Data MongoDB) as the primary operational store with explicit indexes on `user_id` and timestamps.
- Use **Redis 7.2** for production caching (`user`, `health`, `ai_response`, `health_score`, `report` TTLs) while defaulting to Spring `simple` in-memory cache in `dev` and `test` profiles so local tests require zero external Redis instances.

## Alternatives Considered
- **PostgreSQL with JSONB:** Viable alternative with stronger relational constraints, but MongoDB aligned directly with existing Spring Data MongoDB repositories and nested document models.

## Consequences
- **Positive:** Flexible document evolution for lab panels and OCR output; simple test isolation with embedded/containerized MongoDB.
- **Tradeoffs:** Cross-collection referential integrity and ownership scoping must be enforced explicitly in backend service layers.
