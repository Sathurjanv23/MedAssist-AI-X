# MedAssist AI X — Repository & System Architecture

This document describes the verified repository structure, component boundaries, runtime topology, and integration contracts for **MedAssist AI X**.

> **Medical Disclaimer:** MedAssist AI X is an AI-assisted healthcare information platform. It does not replace professional medical diagnosis, clinical decision-making, prescriptions, or emergency care.

---

## 1. Repository Layout

```text
MedAssist-AI-X/
├── .github/
│   └── workflows/               # GitHub Actions CI pipelines (backend, frontend, docker-compose)
├── docs/
│   └── ARCHITECTURE.md          # System & repository architecture documentation
├── medassist-backend/           # Spring Boot 3 (Java 17, Maven) REST & WebSocket API
│   ├── docker/
│   │   ├── mongo-init.js        # MongoDB initialization script
│   │   ├── nginx/               # Reverse proxy configuration
│   │   └── ocr-service/         # Python Flask + Tesseract OCR microservice
│   ├── src/main/java/com/medassist/
│   │   ├── admin/               # Admin operations (ADMIN role)
│   │   ├── ai/                  # AI orchestration, Ollama client, safety guardrails
│   │   ├── audit/               # Audit trail logging & persistence
│   │   ├── auth/                # Authentication, registration, password reset, email verification
│   │   ├── common/              # Shared constants, exception handling, ApiResponse/ErrorResponse
│   │   ├── config/              # Spring configuration (Async, AWS, Password, Redis, Swagger, WebClient)
│   │   ├── doctor/              # Doctor directory and consultation APIs
│   │   ├── health/              # Health Twin, observations, trends, report-measurement import
│   │   ├── medicine/            # Medication tracking and reminder scheduler
│   │   ├── notification/        # Email and WebSocket notification delivery
│   │   ├── ocr/                 # OCR service client and models
│   │   ├── report/              # Medical report upload, storage, and analysis workflow
│   │   ├── security/            # Spring Security 6, JWT provider, auth filter, CORS
│   │   ├── storage/             # S3 / object storage abstraction
│   │   └── user/                # User profile & medical profile management
│   ├── src/main/resources/      # Base and profile-specific Spring configuration (dev, test, prod)
│   ├── src/test/java/           # JUnit 5 unit and Spring Boot tests
│   ├── Dockerfile               # Multi-stage backend container build
│   ├── docker-compose.yml       # Local multi-service stack orchestration
│   ├── .env.example             # Backend environment template (never commit .env)
│   └── pom.xml                  # Maven build and dependency manifest
├── medassist-frontend/          # Next.js 16 + React 19 + Tailwind CSS 4 web application
│   ├── public/                  # Static assets and PWA manifest
│   ├── src/
│   │   ├── app/                 # App Router routes: (auth), (dashboard), landing page, providers
│   │   ├── components/          # Reusable UI primitives and layout shells (Sidebar, TopNav)
│   │   ├── lib/                 # API client, domain utilities (units, trendChart, reportImport)
│   │   ├── store/               # Zustand client state stores
│   │   └── proxy.js             # Request proxy / auth route protection
│   ├── tests/                   # Node native test runner unit tests (*.test.mjs)
│   ├── Dockerfile               # Multi-stage Next.js production container build
│   ├── eslint.config.mjs        # ESLint 9 flat configuration
│   ├── jsconfig.json            # Path alias configuration (@/* -> ./src/*)
│   ├── next.config.js           # Next.js configuration and security headers
│   └── package.json             # Frontend scripts and dependencies
├── .gitignore                   # Root ignore rules
└── README.md                    # Project overview and quickstart
```

---

## 2. Component Boundaries

| Component | Path | Responsibility | Primary Dependencies |
| --- | --- | --- | --- |
| **Frontend Web App** | `medassist-frontend/` | Patient, Doctor, and Admin web UI; form validation; client caching; charts; auth cookie/token session handling | Next.js 16, React 19, TanStack Query, Zustand, Axios, Recharts, Tailwind CSS 4 |
| **Backend API** | `medassist-backend/` | Authoritative REST API (`/api/**`), JWT authentication, RBAC, MongoDB persistence, Redis caching, async OCR/AI orchestration, WebSocket notifications | Java 17, Spring Boot 3.3, Spring Security 6, MongoDB, Redis, JJWT, SpringDoc |
| **OCR Microservice** | `medassist-backend/docker/ocr-service/` | Optical character recognition for medical documents (PDF, PNG, JPEG) supporting English, Tamil, and Sinhala | Python 3.11, Flask, PyMuPDF, Tesseract OCR |
| **AI Inference Engine** | External / Docker (`ollama`) | Local LLM inference for health chat and structured medical report analysis behind backend `SafetyGuard` | Ollama (`llama3.2` default) |
| **Reverse Proxy** | `medassist-backend/docker/nginx/` | TLS termination, routing between frontend and backend API | Nginx 1.27 |

---

## 3. Data Flow & Trust Boundaries

```text
Browser (Next.js UI)
  │  HTTPS / REST (Bearer JWT) + WebSocket
  ▼
Nginx Reverse Proxy (optional in prod/docker)
  │
  ▼
Spring Boot Backend API (Authoritative Trust Boundary)
  ├── Spring Security 6 + JwtAuthenticationFilter (RBAC: USER, DOCTOR, ADMIN)
  ├── MongoDB (users, medical profiles, health observations, reports, medicines, audits)
  ├── Redis (cache & rate-limiting state)
  ├── AWS S3 / SES (report files & transactional emails)
  ├── OCR Service (internal network HTTP: /extract, /health)
  └── Ollama AI Service (internal network HTTP behind SafetyGuard)
```

### Boundary Rules
1. **Frontend never accesses databases, S3, OCR, or Ollama directly.** All data access flows through the Spring Boot backend API.
2. **Backend enforces authentication, ownership isolation, and role checks.** Every patient-scoped resource is bound to the authenticated principal's user ID.
3. **AI responses pass through `SafetyGuard`** before returning to callers to block harmful requests and attach non-diagnostic medical guidance disclaimers.
4. **Secrets and patient data must never be committed** to version control; all runtime secrets are injected via environment variables.
