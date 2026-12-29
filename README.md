# MedAssist AI X

### Your Personal AI Healthcare Operating System

MedAssist AI X is an AI-powered HealthTech platform designed to help individuals understand, organize, and manage their health information through AI-assisted analysis, medical report OCR, health tracking, medication management, conversational AI, and a personalized AI Health Twin.

> **Medical Disclaimer:** MedAssist AI X provides AI-assisted health information and educational insights. It does not replace doctors, emergency medical services, professional diagnosis, prescriptions, or clinical decision-making. Always consult qualified healthcare professionals for medical decisions.

---

## Core Features

- **AI Healthcare Assistant**: Context-aware conversational health Q&A with safety guardrails (`SafetyGuard`).
- **AI Health Twin**: Health score, longitudinal vital/body-metric trends, provenance tracking, and report measurement import.
- **Medical Report Intelligence & OCR**: Upload PDF/JPG/PNG/DOC/DOCX reports, extract text via the Python/Tesseract OCR microservice (English, Tamil, Sinhala), and run structured AI analysis.
- **Medicine Management**: Medication records, dosage, schedules, refill tracking, and reminder scheduling.
- **Health Timeline**: Chronological view of reports, medicines, observations, and insights.
- **Doctor & Admin Modules**: Role-based workflows for `USER`, `DOCTOR`, and `ADMIN`.
- **Security**: Stateless JWT authentication, refresh token rotation, BCrypt hashing, RBAC, audit logging, and API rate limiting.

---

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the complete architecture specification, component boundaries, and trust boundaries.

```text
                    ┌──────────────────────┐
                    │   Next.js Frontend   │
                    │  React 19 + Tailwind │
                    └──────────┬───────────┘
                               │ REST / WebSocket
                               ▼
                    ┌──────────────────────┐
                    │   Spring Boot API    │
                    │   Java 17 + Maven    │
                    └──────────┬───────────┘
                               │
          ┌────────────────────┼────────────────────┐
          ▼                    ▼                    ▼
   ┌─────────────┐      ┌─────────────┐      ┌─────────────┐
   │   MongoDB   │      │    Redis    │      │ AWS S3/SES  │
   └─────────────┘      └─────────────┘      └─────────────┘
                               │
                  ┌────────────┴────────────┐
                  ▼                         ▼
           ┌─────────────┐           ┌─────────────┐
           │ Ollama LLM  │           │ OCR Service │
           └─────────────┘           └─────────────┘
```

---

## Repository Structure

```text
MedAssist-AI-X/
├── .github/workflows/           # CI pipelines (backend, frontend, docker-compose)
├── docs/
│   └── ARCHITECTURE.md          # Verified repository & system architecture
├── medassist-backend/           # Spring Boot 3 API, Docker Compose, Nginx, OCR service
│   ├── docker/
│   │   ├── nginx/
│   │   └── ocr-service/
│   ├── src/
│   ├── .env.example
│   ├── Dockerfile
│   ├── docker-compose.yml
│   └── pom.xml
├── medassist-frontend/          # Next.js 16 web application
│   ├── public/
│   ├── src/
│   ├── tests/
│   ├── Dockerfile
│   └── package.json
├── .gitignore
└── README.md
```

---

## Technology Stack

- **Frontend**: Next.js 16, React 19, Tailwind CSS 4, Radix UI, Framer Motion, Zustand, TanStack Query, React Hook Form, Zod, Recharts, Lucide React
- **Backend**: Java 17, Spring Boot 3.3, Spring Security 6, Spring Data MongoDB, Spring Data Redis, WebSocket/STOMP, JJWT, MapStruct, Lombok, SpringDoc OpenAPI, Bucket4J
- **AI & OCR**: Ollama (`llama3.2`), Python 3.11 Flask + Tesseract OCR + PyMuPDF
- **Cloud & DevOps**: AWS S3/SES, Docker, Docker Compose, Nginx, GitHub Actions

---

## Environment Configuration

Never commit real credentials or `.env` files. Copy the template inside `medassist-backend/`:

```bash
cp medassist-backend/.env.example medassist-backend/.env
```

Required variables include `JWT_SECRET`, `MONGODB_URI`, `REDIS_HOST`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_S3_BUCKET`, `AI_SERVICE_URL`, and `OCR_SERVICE_URL`.

---

## Local Development

### Backend

Requirements: Java 17, Maven 3.9+, MongoDB (or embedded MongoDB in dev/test), Redis (optional in dev with `SPRING_CACHE_TYPE=simple`), Ollama.

```bash
cd medassist-backend
mvn spring-boot:run
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`

### Frontend

Requirements: Node.js 20+, npm.

```bash
cd medassist-frontend
npm ci
npm run dev
```

- App: `http://localhost:3000`

---

## Testing & Verification

### Backend
```bash
cd medassist-backend
mvn test
```

### Frontend
```bash
cd medassist-frontend
npm run lint
npm test
npm run build
```

---

## License

This project is currently intended for educational, research, and innovation purposes. Add an appropriate open-source or proprietary license before public production release.
