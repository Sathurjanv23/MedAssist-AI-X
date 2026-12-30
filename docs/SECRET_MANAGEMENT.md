# MedAssist AI X — Secret Management Policy

## Core Rules

1. **Never commit secrets or patient data** (`.env`, `.env.local`, private keys, certificates, API tokens, or real medical reports/uploads) to version control.
2. **Never expose server secrets via `NEXT_PUBLIC_*`** environment variables; all `NEXT_PUBLIC_*` variables are compiled into client-side JavaScript bundles.
3. **Use synthetic data only** in local development fixtures, unit tests, integration tests, and E2E tests.

## Secret Classification & Injection

| Secret | Scope | Local Dev | Production |
| --- | --- | --- | --- |
| `JWT_SECRET` | Backend only | `.env` (64+ random bytes) | Cloud Secrets Manager / Vault |
| `MONGODB_URI` | Backend only | Local MongoDB / Docker | Managed Atlas URI via Secrets Manager |
| `REDIS_PASSWORD` | Backend only | Optional local | Managed Redis AUTH token via Secrets Manager |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | Backend only | LocalStack / MinIO | IAM Role (IRSA / ECS Task Role preferred over static keys) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Backend only | Local SMTP sink (`localhost:1025`) | SES / SMTP secret via Secrets Manager |

## Generating a Strong JWT Secret

```bash
openssl rand -hex 48
```

## Incident Response (Exposed Credential)

If a credential is ever committed or leaked:
1. **Revoke and rotate** the exposed secret immediately at the issuing provider (AWS IAM, MongoDB Atlas, SMTP, JWT signing key).
2. Remove the secret from tracked files and update `.gitignore` / scanning rules.
3. Audit access logs for unauthorized usage during the exposure window.
4. Purge from Git history only with coordinated team review and force-push authorization.
