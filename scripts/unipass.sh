#!/usr/bin/env bash
# UniPass dev helper: short commands for the server terminal (Ubuntu, WSL, Git Bash).
#
#   unipass start      the one command: complete .env (node scripts/init-env.mjs), build and run the whole backend
#                       (postgres, mailpit, server) with Docker Compose, seeded, and print the URLs when ready
#   unipass down       stop and remove the containers `unipass start` created
#   unipass            restart the server from scratch with the current .env on the host (no Docker for the API); runs
#                       in the foreground, Ctrl+C stops it
#   unipass stop       stop the host server of this checkout
#   unipass docs       start a temporary host server, regenerate docs/api, check it, stop the temporary server
#   unipass test [X]   run the Maven tests with the current .env (X = class names, comma separated); prints a short summary
#   unipass help
#
# The script loads .env into its own process only and never prints a value from .env.
# Install once:  ln -sf "<repo>/scripts/unipass.sh" ~/.local/bin/unipass
set -eo pipefail

SELF="$(readlink -f "${BASH_SOURCE[0]}")"
ROOT="$(cd "$(dirname "$SELF")/.." && pwd)"
SERVER_DIR="$ROOT/server"
TARGET_DIR="$SERVER_DIR/target"
LOG_FILE="$TARGET_DIR/unipass-server.log"
TEST_LOG="$TARGET_DIR/unipass-test.log"
RESULT_FILE="$TARGET_DIR/unipass-docs.result"

say() { printf '[unipass] %s\n' "$*"; }
die() { printf '[unipass] ERROR: %s\n' "$*" >&2; exit 1; }

usage() {
  sed -n '2,13p' "$SELF" | sed 's/^# \{0,1\}//'
}

# Loads .env into this process; stops early on the mistake that broke the tests before (a password cut short by the shell).
load_env() {
  [ -f "$ROOT/.env" ] || die ".env not found. Create it first: node scripts/init-env.mjs"
  set -a
  # shellcheck disable=SC1091
  . "$ROOT/.env"
  set +a
  # Git Bash converts exported /api/... values to Windows paths when launching Docker or Java.
  if [[ "$OSTYPE" == msys* && "${MSYS2_ENV_CONV_EXCL:-}" != "*" ]]; then
    export MSYS2_ENV_CONV_EXCL="${MSYS2_ENV_CONV_EXCL:+${MSYS2_ENV_CONV_EXCL};}API_BASE_PATH;NEXT_PUBLIC_API_BASE_PATH"
  fi
  [ "${#SEED_STAFF_PASSWORD}" -ge 8 ] \
    || die "SEED_STAFF_PASSWORD has only ${#SEED_STAFF_PASSWORD} characters after loading .env. Put the value in single quotes: SEED_STAFF_PASSWORD='...'"
}

# Starts PostgreSQL and Mailpit from docker-compose.yml and points POSTGRES_HOST and POSTGRES_PORT at them.
ensure_db() {
  command -v docker >/dev/null || die "docker is required for PostgreSQL"
  (cd "$ROOT" && docker compose up -d postgres mailpit >/dev/null 2>&1) || die "docker compose up postgres mailpit failed"
  say "waiting for PostgreSQL ..."
  local health=""
  for _ in $(seq 1 60); do
    health="$(cd "$ROOT" && docker compose ps postgres --format '{{.Health}}')"
    [ "$health" = "healthy" ] && break
    sleep 2
  done
  [ "$health" = "healthy" ] || die "PostgreSQL is not healthy; check: docker compose ps"
  export POSTGRES_HOST=localhost
  POSTGRES_PORT="$(cd "$ROOT" && docker compose port postgres 5432 | sed 's/.*://')"
  export POSTGRES_PORT
}

port_busy() { ss -ltn "( sport = :$1 )" 2>/dev/null | grep -q LISTEN; }

# First free port from the given one.
free_port() {
  local p
  for p in $(seq "$1" 8199); do
    if ! port_busy "$p"; then
      echo "$p"
      return 0
    fi
  done
  die "no free port between $1 and 8199"
}

# Stops the Java server started from this checkout (found by its class path), not other projects' servers.
stop_server() {
  local pids
  pids="$(pgrep -f "$SERVER_DIR/target/classes" | tr '\n' ' ' || true)"
  if [ -z "${pids// /}" ]; then
    say "no server of this checkout is running"
    return 0
  fi
  say "stopping server (pid ${pids% })"
  # shellcheck disable=SC2086
  kill $pids 2>/dev/null || true
  for _ in $(seq 1 20); do
    # shellcheck disable=SC2086
    kill -0 $pids 2>/dev/null || return 0
    sleep 1
  done
  # shellcheck disable=SC2086
  kill -9 $pids 2>/dev/null || true
}

# The one command: complete .env, then build and run the whole backend (postgres, mailpit, server) with Docker
# Compose, waiting for every service's own healthcheck. Port: UNIPASS_PORT, else SERVER_PORT of .env, else 8080; a
# busy port moves on to 8088 and up. Seed flags default to true in a freshly generated .env (scripts/init-env.mjs),
# so a first run seeds demo data; an existing .env keeps whatever it already has (init-env.mjs never overwrites).
cmd_start() {
  command -v node >/dev/null || die "Node.js is required for scripts/init-env.mjs"
  command -v docker >/dev/null || die "docker is required"
  say "completing .env (node scripts/init-env.mjs), nothing already set is changed ..."
  node "$ROOT/scripts/init-env.mjs" "$ROOT"
  load_env
  local want="${UNIPASS_PORT:-${SERVER_PORT:-8080}}" port
  if port_busy "$want"; then
    port="$(free_port 8088)"
    say "port $want is used by another program, using $port for the API"
  else
    port="$want"
  fi
  export SERVER_PORT="$port"
  say "building and starting postgres, mailpit, ai and server (docker compose) ..."
  (cd "$ROOT" && docker compose up -d --build --wait --wait-timeout 600 postgres mailpit ai server) \
    || die "docker compose did not reach healthy; check: docker compose logs server"
  say "ready:"
  say "  API      http://localhost:$port$( [ -n "${API_BASE_PATH:-}" ] && printf '%s' "$API_BASE_PATH" )"
  say "  Web      cd frontend && npm run dev  ->  http://localhost:3000"
  say "  Swagger  http://localhost:$port/swagger-ui.html"
  say "  Mailpit  http://localhost:8025  (every OTP mail lands here)"
  say "stop with: unipass down"
}

# Stops and removes the containers `unipass start` created. Named data (Postgres volume) is kept.
cmd_down() {
  command -v docker >/dev/null || die "docker is required"
  (cd "$ROOT" && docker compose down) || die "docker compose down failed"
}

# Restarts the server from scratch in the foreground. Port: UNIPASS_PORT, else SERVER_PORT of .env, else 8080; a busy port moves on to 8088 and up.
cmd_run() {
  load_env
  ensure_db
  stop_server
  local want="${UNIPASS_PORT:-${SERVER_PORT:-8080}}" port
  if port_busy "$want"; then
    port="$(free_port 8088)"
    say "port $want is used by another program, using $port"
  else
    port="$want"
  fi
  export SERVER_PORT="$port"
  say "starting on http://localhost:$port   Swagger: http://localhost:$port/swagger-ui.html   Ctrl+C stops"
  cd "$SERVER_DIR"
  exec sh ./mvnw -B spring-boot:run
}

# Ends the temporary server of `unipass docs`, Maven and Java together (the global variable survives until the EXIT trap runs).
DOCS_PID=""
stop_docs_server() {
  if [ -n "$DOCS_PID" ]; then
    kill -TERM -- "-$DOCS_PID" 2>/dev/null || true
  fi
}

# Regenerates docs/api from a temporary server and checks it; leaves other running servers alone. Result summary: server/target/unipass-docs.result.
cmd_docs() {
  load_env
  ensure_db
  mkdir -p "$TARGET_DIR"
  local port export_ok=fail check_ok=fail waited=0
  port="$(free_port "${UNIPASS_DOCS_PORT:-8090}")"
  say "building and starting a temporary server on port $port (log: server/target/unipass-server.log)"
  # The temporary server runs in its own session (setsid), so one signal to the group ends Maven and Java together.
  (cd "$SERVER_DIR" && exec env SERVER_PORT="$port" setsid sh ./mvnw -B -q spring-boot:run) >"$LOG_FILE" 2>&1 &
  DOCS_PID=$!
  trap stop_docs_server EXIT

  until curl -fsS -m 3 "http://localhost:$port/actuator/health/readiness" >/dev/null 2>&1; do
    kill -0 "$DOCS_PID" 2>/dev/null || { grep -v "generated security password" "$LOG_FILE" | tail -n 25 | cut -c1-220; die "the temporary server stopped before it was ready"; }
    [ "$waited" -lt 300 ] || die "the temporary server was not ready after 300 seconds; see server/target/unipass-server.log"
    sleep 3
    waited=$((waited + 3))
  done
  say "server ready after ${waited}s, exporting docs/api"

  node "$ROOT/scripts/export-openapi.mjs" "http://localhost:$port" && export_ok=ok
  node "$ROOT/scripts/export-openapi.mjs" --check "http://localhost:$port" && check_ok=ok
  {
    echo "time=$(date -Iseconds)"
    echo "port=$port"
    echo "export=$export_ok"
    echo "check=$check_ok"
    echo "--- git diff --stat -- docs/api"
    git -C "$ROOT" diff --stat -- docs/api
  } >"$RESULT_FILE"
  cat "$RESULT_FILE"
  [ "$export_ok" = ok ] && [ "$check_ok" = ok ]
}

# Runs the Maven tests (all, or the given classes) and prints a short summary instead of the full log. Full log: server/target/unipass-test.log.
cmd_test() {
  load_env
  ensure_db
  mkdir -p "$TARGET_DIR"
  cd "$SERVER_DIR"
  local rc=0
  if [ $# -gt 0 ]; then
    sh ./mvnw -B -Dtest="$1" test >"$TEST_LOG" 2>&1 || rc=$?
  else
    sh ./mvnw -B test >"$TEST_LOG" 2>&1 || rc=$?
  fi
  grep -E '^\[(INFO|ERROR|WARNING)\] (Tests run:|BUILD)|Caused by:' "$TEST_LOG" | cut -c1-200 | tail -n 30
  say "full log: server/target/unipass-test.log"
  return "$rc"
}

case "${1:-run}" in
  start) cmd_start ;;
  down) cmd_down ;;
  run | restart) cmd_run ;;
  stop) stop_server ;;
  docs) cmd_docs ;;
  test) shift; cmd_test "$@" ;;
  help | -h | --help) usage ;;
  *) usage; exit 2 ;;
esac
