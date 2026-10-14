#!/bin/sh
set -eu
if [ -z "${POSTGRES_APP_PASSWORD:-}" ]; then
  echo "POSTGRES_APP_PASSWORD is required" >&2
  exit 1
fi
escaped=$(printf '%s' "$POSTGRES_APP_PASSWORD" | sed "s/'/''/g")
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<EOF
DO \$\$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'unipass_app') THEN
    CREATE ROLE unipass_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
  END IF;
END
\$\$;
ALTER ROLE unipass_app WITH NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '${escaped}';
EOF
