#!/usr/bin/env bash
set -euo pipefail

TARGET="${1:-all}"
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

run_backend() {
  echo "==> Backend Checkstyle & Spotless"
  (cd "${REPO_ROOT}/medassist-backend" && mvn -B -ntp checkstyle:check spotless:check)
  echo "==> Backend Unit Tests"
  (cd "${REPO_ROOT}/medassist-backend" && mvn -B -ntp test)
}

run_frontend() {
  echo "==> Frontend Lint"
  (cd "${REPO_ROOT}/medassist-frontend" && npm run lint)
  echo "==> Frontend Typecheck"
  (cd "${REPO_ROOT}/medassist-frontend" && npm run typecheck)
  echo "==> Frontend Unit Tests"
  (cd "${REPO_ROOT}/medassist-frontend" && npm test)
  echo "==> Frontend Production Build"
  (cd "${REPO_ROOT}/medassist-frontend" && npm run build)
}

run_docker() {
  echo "==> Docker Compose Config Validation"
  (cd "${REPO_ROOT}/medassist-backend" && docker compose -f docker-compose.yml config --quiet)
}

case "${TARGET}" in
  all)
    run_backend
    run_frontend
    run_docker
    ;;
  backend)
    run_backend
    ;;
  frontend)
    run_frontend
    ;;
  docker)
    run_docker
    ;;
  *)
    echo "Usage: $0 [all|backend|frontend|docker]" >&2
    exit 1
    ;;
esac

echo "Validation succeeded for target: ${TARGET}"
