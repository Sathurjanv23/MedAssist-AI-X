# Contributing to MedAssist AI X

Thank you for contributing to **MedAssist AI X**. Please follow these engineering, security, and privacy standards for every change.

## Branching & Commit Conventions

- Never push directly to `main` or `dev`. Create a dedicated feature, fix, refactor, build, test, ci, security, or docs branch.
- Use **Conventional Commits** (`feat(scope): ...`, `fix(scope): ...`, `refactor(scope): ...`, `security(scope): ...`, `test(scope): ...`, `ci(scope): ...`, `docs(scope): ...`).
- Keep pull requests focused, small, and independently reviewable.

## Healthcare Data & Security Rules

- **Never commit real patient data, PII, or credentials** (`.env`, private keys, tokens, real medical reports).
- Use strictly synthetic `@example.com` emails and synthetic medical values in all tests and fixtures.
- Do not weaken authentication, authorization, ownership isolation, or `SafetyGuard` protections.

## Pre-PR Local Verification

### Backend (`medassist-backend/`)
```bash
mvn -B -ntp checkstyle:check spotless:check
mvn -B -ntp test
```

### Frontend (`medassist-frontend/`)
```bash
npm run lint
npm run typecheck
npm test
npm run build
```

### Docker Compose (`medassist-backend/`)
```bash
docker compose -f docker-compose.yml config --quiet
```
