# MedAssist AI X — Frontend Architecture

Next.js 16 (App Router) + React 19 + Tailwind CSS 4 web application for MedAssist AI X.

## Folder Architecture & Feature Boundaries

```text
medassist-frontend/
├── public/                      # Static assets & PWA manifest
├── src/
│   ├── app/                     # Next.js App Router routes and layouts
│   │   ├── (auth)/              # Unauthenticated auth flows (login, register, recovery, verification)
│   │   ├── (dashboard)/         # Authenticated patient, doctor, and admin workspaces
│   │   ├── layout.jsx           # Root HTML layout & metadata
│   │   ├── page.jsx             # Landing page
│   │   └── providers.jsx        # QueryClient, ThemeProvider, and global providers
│   ├── components/
│   │   ├── common/              # Shared stateless UI primitives (barrel: index.jsx)
│   │   └── layout/              # Application shell components (Sidebar, TopNav; barrel: index.js)
│   ├── lib/                     # Pure domain helpers & API clients (barrel: index.js)
│   │   ├── api-client.js        # Axios instance with JWT interceptor and token helpers
│   │   ├── api.js               # Typed domain API wrappers
│   │   ├── reportImport.js      # Report lab measurement import & unit normalization
│   │   ├── trendChart.js        # Health trend series transformation & summary helpers
│   │   ├── units.js             # Metric/imperial unit conversion utilities
│   │   └── utils.js             # Formatting, BMI, risk badges, class merging
│   ├── store/                   # Client state stores (Zustand)
│   └── proxy.js                 # Auth route protection proxy
└── tests/                       # Node native test runner unit tests (*.test.mjs)
```

## Import Conventions & Dependency Direction

Imports follow a strict one-way dependency hierarchy:

```text
src/app/**  ──▶  src/components/**  ──▶  src/store/**  ──▶  src/lib/**
```

- Always use `@/` path aliases (`@/components/...`, `@/lib/...`, `@/store/...`) for cross-directory imports.
- `src/lib/*` modules must remain framework-agnostic (no imports from `src/app/*` or `src/components/*`).
- `src/store/*` modules must not import UI components or route modules.
- `src/components/*` modules must not import from `src/app/*`.

These invariants are enforced automatically by `tests/architecture-boundaries.test.mjs`.

## Local Commands

```bash
npm ci
npm run dev
npm run lint
npm test
npm run build
```
