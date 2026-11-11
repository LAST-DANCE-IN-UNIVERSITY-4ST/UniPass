#!/bin/sh
# Stores container failures in tblSystemLog. ServiceName is Docker so the log viewer files them under Hạ tầng.

if [ -z "${POSTGRES_APP_PASSWORD:-}" ]; then
  echo "POSTGRES_APP_PASSWORD is empty; Docker events are not stored" >&2
  exit 1
fi

export PGPASSWORD="$POSTGRES_APP_PASSWORD"

until docker info >/dev/null 2>&1; do
  echo "waiting for the Docker socket" >&2
  sleep 3
done

insert_log() {
  level="$1"
  method="$2"
  message="$3"
  method=$(printf '%.100s' "$method" | sed "s/'/''/g")
  message=$(printf '%s' "$message" | tr '\r\n' '  ' | cut -c1-2000 | sed "s/'/''/g")
  case "$level" in
    INFO|WARN|ERROR) ;;
    *) level=ERROR ;;
  esac
  psql -h "${POSTGRES_HOST:-postgres}" -p "${POSTGRES_PORT:-5432}" \
    -U "${POSTGRES_APP_USER:-unipass_app}" -d "${POSTGRES_DB:-unipass}" \
    -v ON_ERROR_STOP=1 -q \
    -c "INSERT INTO tblSystemLog (ServiceName, MethodName, LogLevel, Message) VALUES ('Docker', '${method}', '${level}', '${message}');" \
    || echo "could not store a docker event" >&2
}

insert_log INFO start "Docker log collector is watching container die, oom, kill and unhealthy events"

docker ps -a --filter health=unhealthy --format '{{.Names}}' | while IFS= read -r name; do
  [ -n "$name" ] || continue
  insert_log ERROR health_status "Container ${name} is unhealthy"
done

docker events \
  --filter type=container \
  --filter event=die \
  --filter event=oom \
  --filter event=kill \
  --filter event=health_status \
  --format '{{.Actor.Attributes.name}}|{{.Action}}|{{index .Actor.Attributes "exitCode"}}' |
while IFS= read -r line; do
  name=$(printf '%s' "$line" | cut -d'|' -f1)
  action=$(printf '%s' "$line" | cut -d'|' -f2)
  exit_code=$(printf '%s' "$line" | cut -d'|' -f3)
  [ -n "$name" ] || continue
  case "$action" in
    *unhealthy*)
      insert_log ERROR health_status "Container ${name} became unhealthy"
      ;;
    *healthy*)
      continue
      ;;
    oom)
      insert_log ERROR oom "Container ${name} ran out of memory"
      ;;
    kill)
      insert_log ERROR kill "Container ${name} was killed"
      ;;
    die)
      if [ "$exit_code" = "0" ]; then
        insert_log WARN die "Container ${name} stopped (exit 0)"
      else
        insert_log ERROR die "Container ${name} stopped (exit ${exit_code:-unknown})"
      fi
      ;;
    *)
      insert_log WARN event "Container ${name}: ${action}"
      ;;
  esac
done
