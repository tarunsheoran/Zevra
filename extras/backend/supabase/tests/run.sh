#!/usr/bin/env bash
# Tests the migration and access rules on a throwaway local database.
# Uses your normal psql connection settings (PGHOST, PGUSER and so on).
set -euo pipefail
cd "$(dirname "$0")"
db="zevra_test_$$"
createdb "$db"; trap 'dropdb "$db"' EXIT
psql -q -v ON_ERROR_STOP=1 -d "$db" -f local_shim.sql
for f in ../migrations/*.sql; do psql -q -v ON_ERROR_STOP=1 -d "$db" -f "$f"; done
psql -q -v ON_ERROR_STOP=1 -d "$db" -f access_test.sql
