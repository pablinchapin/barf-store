#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# postgres-init.sh
# Runs once on first container start (docker-entrypoint-initdb.d).
# Creates one database per service from the POSTGRES_MULTIPLE_DATABASES env var.
#
# Usage in docker-compose.yml:
#   environment:
#     POSTGRES_MULTIPLE_DATABASES: customerdb, productdb, orderdb, ...
#   volumes:
#     - ./scripts/postgres-init.sh:/docker-entrypoint-initdb.d/init.sh:ro
# ─────────────────────────────────────────────────────────────────────────────
set -e

create_database() {
  local db=$1
  # Trim whitespace
  db=$(echo "$db" | tr -d ' ')
  echo "Creating database: $db"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE DATABASE "$db";
    GRANT ALL PRIVILEGES ON DATABASE "$db" TO "$POSTGRES_USER";
EOSQL
}

if [ -n "$POSTGRES_MULTIPLE_DATABASES" ]; then
  echo "Multiple databases requested: $POSTGRES_MULTIPLE_DATABASES"
  for db in $(echo "$POSTGRES_MULTIPLE_DATABASES" | tr ',' ' '); do
    create_database "$db"
  done
  echo "All databases created."
fi