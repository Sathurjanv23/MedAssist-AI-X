# MedAssist AI X — Credential Exposure Remediation Procedure

This runbook defines the mandatory response when secret scanning (Gitleaks, GitHub Secret Scanning, or code review) detects a committed credential, token, private key, or PII/PHI artifact.

## Immediate Containment (First 15 Minutes)

1. **Assume compromise immediately.** Removing a secret in a subsequent commit does *not* remove it from Git history or forks.
2. **Revoke and rotate the credential at the source:**
   - **JWT_SECRET**: Generate a new 64+ byte random secret (`openssl rand -hex 48`), deploy to all backend instances, and invalidate existing refresh tokens.
   - **AWS IAM Keys**: Disable and delete the exposed access key in IAM; migrate to IAM roles where possible.
   - **MongoDB / Redis Credentials**: Rotate database user passwords and inspect Atlas/Redis access logs.
   - **SMTP / API Keys**: Revoke and reissue the key at the provider.
3. **Audit access logs** for any unauthorized API, database, or cloud access during the exposure window.

## Repository Remediation

1. Remove the secret from tracked files and replace with environment variable injection (`${VAR_NAME}`).
2. Verify `.gitignore` covers the file pattern so it cannot be re-staged.
3. Run secret scanning locally before pushing:
   ```bash
   gitleaks detect --config .gitleaks.toml --source .
   ```
4. If Git history scrubbing (`git filter-repo`) is required, obtain explicit maintainer authorization before rewriting history or force-pushing shared branches.
