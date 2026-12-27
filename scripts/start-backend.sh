#!/usr/bin/env bash
# Starts the backend services one after the other, with small heaps for a laptop with little memory.
# Usage: scripts/start-backend.sh [service...]
#   without argument: all the services
#   with a list, for example "identity network notification gateway": only these, and discovery
# Needs their containers of docker-compose.yaml. Stop with scripts/stop-backend.sh.
set -euo pipefail
cd "$(dirname "$0")/.."

LOGS="$PWD/logs"
PIDS="$LOGS/backend.pids"
EUREKA="http://localhost:8761/eureka/apps"
TIMEOUT_SECONDS=180
JAVA_OPTIONS=(-Xmx256m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1)

# In the order of their start
SERVICES=(discovery identity network notification shipment tracking payment gateway)
declare -A PORTS=([discovery]=8761 [identity]=8081 [network]=8086 [notification]=8084
                  [shipment]=8085 [tracking]=8082 [payment]=8087 [gateway]=8083)
declare -A CONTAINERS=([identity]="oracle" [network]="oracle" [notification]="mailpit kafka"
                       [shipment]="oracle kafka" [tracking]="kafka tracking-mongo"
                       [payment]="oracle kafka")
declare -A CONTAINER_PORTS=([oracle]=1521 [kafka]=9092 [tracking-mongo]=27017 [mailpit]=1025)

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

chosen=" ${*:-${SERVICES[*]}} "
[[ "$chosen" == *" discovery "* ]] || chosen=" discovery$chosen"
for service in $chosen; do
  [[ -v "PORTS[$service]" ]] || fail "unknown service $service, choose from: ${SERVICES[*]}"
done

mkdir -p "$LOGS"
[[ ! -e "$PIDS" ]] || fail "the backend was already started, run scripts/stop-backend.sh first"
for service in $chosen; do
  for container in ${CONTAINERS[$service]:-}; do
    port_open "${CONTAINER_PORTS[$container]}" \
      || fail "$service needs $container, run: docker compose up -d $container"
  done
done

for service in "${SERVICES[@]}"; do
  [[ "$chosen" != *" $service "* ]] || build_if_needed "$service"
done

for service in "${SERVICES[@]}"; do
  [[ "$chosen" == *" $service "* ]] || continue
  if [[ "$service" == discovery ]]; then
    # Without its response cache, Eureka shows a new service at once instead of after 30 seconds
    start discovery "${PORTS[discovery]}" --eureka.server.use-read-only-response-cache=false
  else
    start "$service" "${PORTS[$service]}"
  fi
done
echo "Backend ready:$chosen"
