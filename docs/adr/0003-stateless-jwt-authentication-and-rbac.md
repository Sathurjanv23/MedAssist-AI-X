# ADR-0003: Stateless JWT Authentication (HS512) and Role-Based Access Control

- **Status:** Accepted
- **Date:** 2026-12-30

## Context
The Next.js frontend and Spring Boot backend run as separate origins/containers and must enforce role-scoped access across `USER`, `DOCTOR`, and `ADMIN` personas without sticky server sessions.

## Decision
- Use stateless JWT access tokens (short-lived) and refresh tokens (rotated via `/api/auth/refresh`) signed with HMAC-SHA512 (`HS512`, requiring >= 64-byte secrets in production).
- Enforce endpoint-level and method-level RBAC via Spring Security 6 (`SecurityConfig` + `@PreAuthorize`) and per-user ownership checks in services.

## Alternatives Considered
- **Server-side HTTP sessions:** Rejected to keep backend instances stateless and horizontally scalable.

## Consequences
- **Positive:** Stateless scaling, clear separation of public/authenticated/role-restricted endpoints.
- **Tradeoffs:** Access token revocation relies on short expiration windows and refresh token revocation/rotation; `JWT_SECRET` strength must be strictly validated at startup.
