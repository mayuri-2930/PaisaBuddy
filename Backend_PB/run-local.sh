#!/usr/bin/env bash

set -euo pipefail

if [[ -z "${JWT_SECRET:-}" ]]; then
  echo "JWT_SECRET is required. Set a stable base64-encoded secret containing at least 32 random bytes."
  echo "For local development, generate one with: openssl rand -base64 32"
  exit 1
fi

PORT="${1:-${SERVER_PORT:-8081}}"
PROJECT_ROOT="$(cd "$(dirname "$0")" && pwd)"
EXISTING_PID="$(lsof -tiTCP:"${PORT}" -sTCP:LISTEN || true)"

if [[ -n "${EXISTING_PID}" ]]; then
  EXISTING_CMD="$(ps -p "${EXISTING_PID}" -o command= || true)"

  if [[ "${EXISTING_CMD}" == *"${PROJECT_ROOT}/target/classes"* ]] || [[ "${EXISTING_CMD}" == *"com.paisabuddy.backend.PaisabuddyApplication"* ]]; then
    echo "Stopping existing PaisaBuddy backend on port ${PORT} (PID ${EXISTING_PID})..."
    kill "${EXISTING_PID}"

    for _ in {1..10}; do
      if ! kill -0 "${EXISTING_PID}" 2>/dev/null; then
        break
      fi
      sleep 1
    done

    if kill -0 "${EXISTING_PID}" 2>/dev/null; then
      echo "The previous backend process is still running. Stop PID ${EXISTING_PID} manually and try again."
      exit 1
    fi
  else
    echo "Port ${PORT} is already in use by a different process:"
    echo "${EXISTING_CMD}"
    echo "Stop that process first or run with a different port, for example:"
    echo "  SERVER_PORT=8082 ./run-local.sh"
    exit 1
  fi
fi

DATABASE_FILE="${PROJECT_ROOT}/data/paisabuddy.mv.db"
if [[ -f "${DATABASE_FILE}" ]]; then
  BACKUP_DIR="${PROJECT_ROOT}/backups"
  BACKUP_FILE="${BACKUP_DIR}/paisabuddy-before-start-$(date +%Y%m%d-%H%M%S).mv.db"
  mkdir -p "${BACKUP_DIR}"
  cp "${DATABASE_FILE}" "${BACKUP_FILE}"
  if ! cmp -s "${DATABASE_FILE}" "${BACKUP_FILE}"; then
    echo "H2 backup verification failed; backend startup was stopped before migration."
    exit 1
  fi
  echo "Verified H2 pre-start backup: ${BACKUP_FILE}"
  shasum -a 256 "${BACKUP_FILE}"
fi

echo "Starting PaisaBuddy backend on port ${PORT}..."
exec env DEBUG=false SERVER_PORT="${PORT}" ./mvnw spring-boot:run
