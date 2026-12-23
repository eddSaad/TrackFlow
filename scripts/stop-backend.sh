#!/usr/bin/env bash
# Stops only the processes started by scripts/start-backend.sh, in reverse order.
set -euo pipefail
cd "$(dirname "$0")/.."

PIDS="logs/backend.pids"
TIMEOUT_SECONDS=30

# The jar is checked because Linux can give the PID of a dead process to another program
is_ours() { # pid, jar
  [[ -r "/proc/$1/cmdline" ]] && tr '\0' '\n' < "/proc/$1/cmdline" | grep -qxF -- "$2"
}

stop() { # service, pid, jar
  if ! is_ours "$2" "$3"; then
    echo "Already stopped: $1"
    return
  fi
  kill "$2"
  for (( i = 0; i < TIMEOUT_SECONDS; i++ )); do
    is_ours "$2" "$3" || { echo "Stopped: $1"; return; }
    sleep 1
  done
  kill -9 "$2"
  echo "Killed after $TIMEOUT_SECONDS seconds: $1"
}

if [[ ! -e "$PIDS" ]]; then
  echo "Nothing to stop"
  exit 0
fi
while read -r service pid jar; do
  stop "$service" "$pid" "$jar"
done < <(tac "$PIDS")
rm "$PIDS"
