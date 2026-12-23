#!/usr/bin/env bash
# Admin creates an agent, the agent chooses his password with the code received in Mailpit,
# then he creates a shipment and its history shows CREATED.
set -euo pipefail
cd "$(dirname "$0")/.."

API="${API:-http://localhost:8083/v1/api}"
MAILPIT="${MAILPIT:-http://localhost:8025/api/v1}"
AGENCY_CODE="MAR-GUELIZ"
AGENT_EMAIL="agent@trackflow.local"
AGENT_PASSWORD="agent-password"

read_env() { grep "^$1=" identity/.env | cut -d= -f2- | tr -d '\r'; }

send() { # method, path, token, json
  curl -sS -w '\n%{http_code}' -X "$1" "$API$2" \
    -H 'Content-Type: application/json' ${3:+-H "Authorization: Bearer $3"} ${4:+-d "$4"}
}

expect() { # step, response, accepted codes
  local code="${2##*$'\n'}"
  if [[ " $3 " != *" $code "* ]]; then
    echo "FAILED: $1 returned $code"; echo "${2%$'\n'*}"; exit 1
  fi
  echo "OK: $1 ($code)"
}

field() { jq -r ".$2" <<<"${1%$'\n'*}"; }

login() { send POST /auth/login "" "{\"email\":\"$1\",\"password\":\"$2\"}"; }

last_code_mail() { # id of the last password code email of the agent
  curl -sS -G "$MAILPIT/search" --data-urlencode "query=to:$AGENT_EMAIL subject:\"password code\"" \
    | jq -r '.messages[0].ID // empty'
}

choose_password() {
  local before mail code response
  before=$(last_code_mail)
  response=$(send POST /auth/password/code "" "{\"email\":\"$AGENT_EMAIL\"}")
  expect "agent asks for a password code" "$response" "204"
  for _ in {1..15}; do
    mail=$(last_code_mail)
    [[ "$mail" == "$before" ]] || break
    sleep 1
  done
  [[ "$mail" != "$before" ]] || { echo "FAILED: no password code in Mailpit (one per minute at most)"; exit 1; }
  code=$(curl -sS "$MAILPIT/message/$mail" | jq -r .Text | grep -oE '[0-9]{6}' | head -n 1)
  response=$(send POST /auth/password/reset "" \
    "{\"email\":\"$AGENT_EMAIL\",\"code\":\"$code\",\"newPassword\":\"$AGENT_PASSWORD\"}")
  expect "agent chooses his password" "$response" "204"
}

response=$(login "$(read_env ADMIN_EMAIL)" "$(read_env ADMIN_PASSWORD)")
expect "admin login" "$response" "200"
admin_token=$(field "$response" accessToken)

response=$(send GET "/network/admin/agencies?city=MAR&active=true" "$admin_token")
expect "admin reads the agencies" "$response" "200"
agency_id=$(jq -r --arg code "$AGENCY_CODE" '.[] | select(.code == $code) | .id' <<<"${response%$'\n'*}")

agent="\"firstName\":\"Sara\",\"lastName\":\"Agent\",\"phone\":\"+212600000001\",\"agencyId\":\"$agency_id\""
response=$(send POST /staff "$admin_token" \
  "{$agent,\"idType\":\"CIN\",\"idNumber\":\"AG100001\",\"email\":\"$AGENT_EMAIL\",\"role\":\"AGENT\"}")
expect "admin creates agent (409 = already created)" "$response" "201 409"

response=$(send GET "/staff?role=AGENT&size=100" "$admin_token")
expect "admin reads the agents" "$response" "200"
current=$(jq -c --arg email "$AGENT_EMAIL" '.content[] | select(.email == $email)' <<<"${response%$'\n'*}")
if [[ $(jq -r .agencyId <<<"$current") != "$agency_id" ]]; then
  response=$(send PUT "/staff/$(jq -r .id <<<"$current")" "$admin_token" "{$agent}")
  expect "admin assigns the agent to $AGENCY_CODE" "$response" "200"
fi

response=$(login "$AGENT_EMAIL" "$AGENT_PASSWORD")
if [[ "${response##*$'\n'}" == 401 ]]; then
  choose_password
  response=$(login "$AGENT_EMAIL" "$AGENT_PASSWORD")
fi
expect "agent login" "$response" "200"
agent_token=$(field "$response" accessToken)

response=$(send POST /shipment/agent/add-shipment "$agent_token" "{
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
