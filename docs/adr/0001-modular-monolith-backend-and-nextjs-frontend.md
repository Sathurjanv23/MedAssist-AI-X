# ADR-0001: Modular Monolith Backend (Spring Boot 3) and Next.js 16 Frontend

- **Status:** Accepted
- **Date:** 2026-12-30

## Context
MedAssist AI X spans authentication, user/medical profiles, health twin analytics, medical report ingestion, OCR, AI chat, medication reminders, doctor consultations, and administration. The platform must remain maintainable by a small team while keeping strict ownership and security boundaries.

## Decision
- Organize `medassist-backend` as a **modular monolith** in Java 17 / Spring Boot 3.3 with domain packages (`auth`, `user`, `health`, `report`, `ai`, `medicine`, `doctor`, `admin`, `audit`, `notification`, `ocr`, `storage`) enforcing `Controller -> Service -> Repository` boundaries.
- Keep OCR extraction (`medassist-backend/docker/ocr-service/`) as a separate Python/Tesseract microservice due to native Python/PyMuPDF/Tesseract dependencies.
- Build `medassist-frontend` as a dedicated Next.js 16 (App Router) + React 19 web application communicating exclusively via REST/WebSocket APIs.

## Alternatives Considered
- **Full microservices per domain:** Rejected due to operational overhead, distributed transaction complexity, and small-team maintenance cost.
- **Server-rendered Java templates (Thymeleaf):** Rejected because interactive health charts, real-time AI chat, and responsive dashboards benefit from React 19 + TanStack Query.

## Consequences
- **Positive:** Single backend deployment unit, strong type safety, shared security filter chain, straightforward local testing.
- **Tradeoffs:** Package boundaries must be actively guarded via automated tests (`BackendPackageBoundaryTest`) to prevent unintended cross-module coupling.
