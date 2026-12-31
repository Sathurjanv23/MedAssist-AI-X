# Cross-Platform Validation Scripts

Standardized local validation entrypoints for Windows, macOS, and Linux.

## Windows (PowerShell 5.1+ / 7+)

```powershell
.\scripts\validate.ps1 -Target all
.\scripts\validate.ps1 -Target backend
.\scripts\validate.ps1 -Target frontend
.\scripts\validate.ps1 -Target docker
```

## macOS / Linux (Bash)

```bash
bash scripts/validate.sh all
bash scripts/validate.sh backend
bash scripts/validate.sh frontend
bash scripts/validate.sh docker
```
