# Phase 02 — Backend Architecture Audit & Migration Dependency Graph

## 1. Audited Baseline (`main` @ `be1467b`)

| Component | Baseline Version | Target / Constraint |
| --- | --- | --- |
| Java Bytecode / Runtime | Java 17 (`pom.xml`, Docker, CI) | Java 21 LTS runtime in Docker/CI; Java 17 bytecode compatibility for local JDK 17 devs |
| Spring Boot | `3.3.4` | Upgrade to maintained Spring Boot `3.4.x` LTS-compatible line (aligns `httpclient5` to `5.4.x`) |
| Apache HttpClient | `5.3.x` (Spring Boot 3.3.4 managed) | `5.4.x` via Spring Boot `3.4.x` BOM (no unsafe manual overrides) |
| AWS SDK v2 BOM | `2.27.21` | `2.29.x` or `2.31+` after Spring Boot `3.4.x` `httpclient5` alignment |
| Testcontainers BOM | `2.0.5` | Aligned (`testcontainers-mongodb`, `testcontainers-junit-jupiter`) |
| Frontend Node.js | `20.19.0` (`node:20-alpine`, CI 20) | Node 22 LTS (`node:22-alpine`, CI 22, `@types/node` `^22`) — fixes `react-dropzone@20` `EBADENGINE` |
| Python OCR Service | Python `3.11.11`, Flask `3.1.3`, PyMuPDF `2.3`, Pillow `13.0.0`, Gunicorn `27.0.1` | Add synthetic PDF/PNG unit + Flask endpoint integration tests in CI |

## 2. Verified Package Boundaries

Enforced automatically by `com.medassist.architecture.BackendArchitectureBoundaryTest`:
- `*.controller.*` must not import `*.repository.*` directly.
- `com.medassist.common.*` must not import domain feature packages (`admin`, `ai`, `auth`, `doctor`, `health`, `medicine`, `report`, `user`).
- `*.repository.*` must not import `*.controller.*` or `*.service.*`.
- `*.dto.*` must not import `*.controller.*`, `*.service.*`, or `*.repository.*`.

## 3. Migration Dependency Graph

```mermaid
flowchart LR
    P02_001["P02-001 Architecture Audit"] --> P02_002["P02-002 Java 21 LTS Runtime"]
    P02_002 --> P02_003["P02-003 Maven Build Alignment"]
    P02_002 --> P02_004["P02-004 Backend Docker Runtime"]
    P02_002 --> P02_005["P02-005 Java CI Runtime"]
    P02_002 --> P02_006["P02-006 Spring Boot 3.4.x Upgrade"]
    P02_006 --> P02_007["P02-007 HTTP Client Alignment"]
    P02_007 --> P02_008["P02-008 AWS SDK Upgrade"]
    P02_008 --> P02_009["P02-009 S3 Reliability"]
    P02_008 --> P02_010["P02-010 SES Reliability"]

    P02_011["P02-011 Node 22 LTS Migration"] --> P02_012["P02-012 Node Tooling Hardening"]

    P02_013["P02-013..025 API Architecture & Contracts"] --> P02_039["P02-039 API Regression Tests"]
    P02_026["P02-026..031 Observability & Resilience"] --> P02_039
    P02_032["P02-032..036 MongoDB & Redis"] --> P02_039
    P02_037["P02-037..038 Python OCR Tests"] --> P02_040["P02-040 Integration Validation"]
    P02_039 --> P02_040
```
