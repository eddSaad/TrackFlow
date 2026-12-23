#!/usr/bin/env bash
# Starts the backend services one after the other, with small heaps for a laptop with little memory.
# Needs the containers of docker-compose.yaml. Stop with scripts/stop-backend.sh.
set -euo pipefail
cd "$(dirname "$0")/.."

LOGS="$PWD/logs"
PIDS="$LOGS/backend.pids"
EUREKA="http://localhost:8761/eureka/apps"
TIMEOUT_SECONDS=180
JAVA_OPTIONS=(-Xmx256m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1)

fail() { echo "FAILED: $1" >&2; exit 1; }

port_open() { (exec 3<>"/dev/tcp/localhost/$1") 2>/dev/null; }

find_jar() { find "$1/target" -maxdepth 1 -name '*-SNAPSHOT.jar' 2>/dev/null | head -n 1; }

build_if_needed() { # service
  local jar
  jar=$(find_jar "$1")
  if [[ -z "$jar" || -n $(find "$1/src/main" "$1/pom.xml" -newer "$jar" -print -quit) ]]; then
    echo "Building $1..."
    (cd "$1" && ./mvnw -q -B package -DskipTests) > "$LOGS/$1-build.log" 2>&1 \
      || fail "$1 does not build, see logs/$1-build.log"
    # Maven keeps the old date of a jar that did not change, which would cause a build at every start
    touch "$(find_jar "$1")"
  fi
}

is_up() { # service
  if [[ "$1" == discovery ]]; then
    curl -sf -m 3 -o /dev/null "$EUREKA"
  else
    curl -sf -m 3 "$EUREKA/$1" | grep -q '<status>UP</status>'
  fi
}

start() { # service, port, extra application arguments
  local service="$1" port="$2" started=$SECONDS jar pid
  shift 2
  port_open "$port" && fail "port $port of $service is already in use"
  jar="$PWD/$(find_jar "$service")"

  # Each service reads the .env file of its own folder
  cd "$service"
  setsid nohup java "${JAVA_OPTIONS[@]}" -jar "$jar" "$@" > "$LOGS/$service.log" 2>&1 < /dev/null &
  pid=$!
  cd ..
  echo "$service $pid $jar" >> "$PIDS"

  until is_up "$service"; do
    kill -0 "$pid" 2>/dev/null \
      || fail "$service stopped during its start, see logs/$service.log (scripts/stop-backend.sh stops the others)"
    (( SECONDS - started < TIMEOUT_SECONDS )) \
      || fail "$service is not UP after $TIMEOUT_SECONDS seconds, see logs/$service.log (scripts/stop-backend.sh stops everything)"
    sleep 1
  done
  echo "UP: $service (port $port, $((SECONDS - started)) s)"
}

mkdir -p "$LOGS"
[[ ! -e "$PIDS" ]] || fail "the backend was already started, run scripts/stop-backend.sh first"
for container in Oracle:1521 Kafka:9092 MongoDB:27017 Mailpit:1025; do
  port_open "${container#*:}" || fail "${container%:*} is not running, run: docker compose up -d"
done

for service in discovery identity network notification shipment tracking gateway; do
  build_if_needed "$service"
done

# Without its response cache, Eureka shows a new service at once instead of after 30 seconds
start discovery 8761 --eureka.server.use-read-only-response-cache=false
start identity 8081
start network 8086
start notification 8084
start shipment 8085
start tracking 8082
start gateway 8083
echo "Backend ready: http://localhost:8083"
