# MedAssist AI X — Developer Onboarding Guide

This guide provides reproducible local setup, verification, and troubleshooting steps for **MedAssist AI X** on Windows, macOS, and Linux.

## 1. Verified Prerequisites

| Tool | Required Version | Verification Command |
| --- | --- | --- |
| **JDK** | 17 (LTS) | `java -version` |
| **Apache Maven** | 3.9+ | `mvn -v` |
| **Node.js** | 20+ (LTS) | `node -v` |
| **npm** | 10+ | `npm -v` |
| **Docker & Compose** | Docker Engine + Compose v2 | `docker compose version` |
| **Git** | 2.40+ | `git --version` |

## 2. Environment Setup

Never commit `.env`, `.env.local`, credentials, or real patient files.

### Backend
```bash
cp medassist-backend/.env.example medassist-backend/.env
```
Set a local 64+ character `JWT_SECRET` (e.g., `openssl rand -hex 48`).

### Frontend
```bash
cp medassist-frontend/.env.example medassist-frontend/.env.local
```

## 3. Running Locally

### Option A: Full Stack with Docker Compose
```bash
cd medassist-backend
docker compose -f docker-compose.yml up --build
```
- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI (dev): `http://localhost:8080/swagger-ui.html`
- Actuator Health: `http://localhost:8080/actuator/health`

### Option B: Direct Local Services
**Backend** (requires local MongoDB or Docker MongoDB):
```bash
cd medassist-backend
mvn spring-boot:run
```

**Frontend:**
```bash
cd medassist-frontend
npm ci
npm run dev
```

## 4. Reproducible Validation Commands

### Backend
```bash
cd medassist-backend
mvn -B -ntp checkstyle:check spotless:check
mvn -B -ntp test
mvn -B -ntp verify
```

### Frontend
```bash
cd medassist-frontend
npm ci
npm run lint
npm run typecheck
npm test
npm run build
```

## 5. Troubleshooting

- **Windows encoding issues in Maven:** Ensure your terminal uses UTF-8; `pom.xml` pins `project.build.sourceEncoding=UTF-8`.
- **Embedded MongoDB in tests vs CI:** Local `mvn test` uses test-scoped embedded MongoDB (`application-test.properties`); CI connects to a MongoDB 7.0 service container by excluding `EmbeddedMongoAutoConfiguration`.
- **Port conflicts:** Default ports are `3000` (frontend), `8080` (backend), `27017` (MongoDB), `6379` (Redis), `5001` (OCR), `11434` (Ollama).
