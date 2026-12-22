#!/usr/bin/env bash
# Admin creates an agent, the agent creates a shipment, its history shows CREATED.
set -euo pipefail
cd "$(dirname "$0")/.."

API="${API:-http://localhost:8083/v1/api}"
AGENT_EMAIL="agent@trackflow.local"
AGENT_PASSWORD="agent-password"

read_env() { grep "^$1=" identity/.env | cut -d= -f2- | tr -d '\r'; }

post() { # path, token, json
  curl -sS -w '\n%{http_code}' -X POST "$API$1" \
    -H 'Content-Type: application/json' ${2:+-H "Authorization: Bearer $2"} -d "$3"
}

expect() { # step, response, accepted codes
  local code="${2##*$'\n'}"
  if [[ " $3 " != *" $code "* ]]; then
    echo "FAILED: $1 returned $code"; echo "${2%$'\n'*}"; exit 1
  fi
  echo "OK: $1 ($code)"
}

field() { jq -r ".$2" <<<"${1%$'\n'*}"; }

login() { post /auth/login "" "{\"email\":\"$1\",\"password\":\"$2\"}"; }

response=$(login "$(read_env ADMIN_EMAIL)" "$(read_env ADMIN_PASSWORD)")
expect "admin login" "$response" "200"
admin_token=$(field "$response" accessToken)

response=$(post /auth/register "$admin_token" "{
  \"firstName\":\"Sara\",\"lastName\":\"Agent\",\"idType\":\"CIN\",\"idNumber\":\"AG100001\",
  \"email\":\"$AGENT_EMAIL\",\"password\":\"$AGENT_PASSWORD\",\"phoneNumber\":\"+212600000001\"}")
expect "admin creates agent (409 = already created)" "$response" "201 409"

response=$(login "$AGENT_EMAIL" "$AGENT_PASSWORD")
expect "agent login" "$response" "200"
agent_token=$(field "$response" accessToken)

response=$(post /shipment/agent/add-shipment "$agent_token" "{
  \"originAddress\":\"Marrakech\",\"destinationAddress\":\"Casablanca\",
  \"pickupDate\":\"$(date -d tomorrow +%F)\",\"weightKg\":2.5,
  \"customerDTO\":{\"idType\":\"CIN\",\"idNumber\":\"CL200001\",\"firstName\":\"Omar\",
    \"lastName\":\"Client\",\"phone\":\"+212600000002\",\"email\":\"client@trackflow.local\"}}")
expect "agent creates shipment" "$response" "201"
tracking_number=$(field "$response" trackingNumber)

for _ in {1..15}; do
  history=$(curl -sS "$API/tracking/agent/shipment-historique/$tracking_number" \
    -H "Authorization: Bearer $agent_token")
  if grep -q '"newStatus":"CREATED"' <<<"$history"; then
    echo "OK: $tracking_number has CREATED in its history"; exit 0
  fi
  sleep 2
done
echo "FAILED: no history for $tracking_number after 30 seconds"; echo "$history"; exit 1
