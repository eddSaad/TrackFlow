#!/usr/bin/env bash
# Admin creates an agent, the agent chooses his password with the code received in Mailpit,
# then he searches a customer, asks for a price, creates a shipment twice with the same requestId and cancels it.
# The tracking history must show each status.
set -euo pipefail
cd "$(dirname "$0")/.."

API="${API:-http://localhost:8083/v1/api}"
MAILPIT="${MAILPIT:-http://localhost:8025/api/v1}"
AGENCY_CODE="MAR-GUELIZ"
DESTINATION_CODE="CAS-MAARIF"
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

agency_id_of() { # agency code, response with a list of agencies
  jq -r --arg code "$1" '.[] | select(.code == $code) | .id' <<<"${2%$'\n'*}"
}

expect_equal() { # what, value, expected value
  [[ "$2" == "$3" ]] || { echo "FAILED: $1 is $2 instead of $3"; exit 1; }
  echo "OK: $1 is $3"
}

expect_history() { # status that must arrive in the history of the shipment
  local history
  for _ in {1..15}; do
    history=$(send GET "/tracking/agent/shipment-historique/$tracking_number" "$agent_token")
    if grep -q "\"newStatus\":\"$1\"" <<<"$history"; then
      echo "OK: $tracking_number has $1 in its history"
      return
    fi
    sleep 2
  done
  echo "FAILED: no $1 in the history of $tracking_number after 30 seconds"; echo "$history"; exit 1
}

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
agency_id=$(agency_id_of "$AGENCY_CODE" "$response")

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

response=$(send POST /customer/search "$agent_token" '{"idType":"CIN","idNumber":"cl200001"}')
expect "agent searches the customer (404 = first run)" "$response" "200 404"

response=$(send GET "/network/agencies?city=CAS" "$agent_token")
expect "agent reads the agencies of the destination" "$response" "200"
destination_id=$(agency_id_of "$DESTINATION_CODE" "$response")

parcel="\"destinationAgencyId\":\"$destination_id\",\"deliveryMode\":\"HOME\",\"weightKg\":12"
response=$(send POST /shipment/agent/quote "$agent_token" "{$parcel}")
expect "agent asks for a price" "$response" "200"
total=$(field "$response" price.total)

shipment="{\"requestId\":\"$(uuidgen)\",$parcel,\"streetAddress\":\"12 rue des Tests\",
  \"sender\":{\"idType\":\"CIN\",\"idNumber\":\"CL200001\",\"firstName\":\"Omar\",\"lastName\":\"Client\",
    \"phone\":\"+212600000002\",\"email\":\"client@trackflow.local\"},
  \"recipient\":{\"name\":\"Hind Recipient\",\"phone\":\"+212600000003\"}}"
response=$(send POST /shipment/agent "$agent_token" "$shipment")
expect "agent creates a shipment from $AGENCY_CODE to $DESTINATION_CODE" "$response" "201"
tracking_number=$(field "$response" trackingNumber)
expect_equal "price of the shipment" "$(field "$response" price.total)" "$total"

response=$(send POST /shipment/agent "$agent_token" "$shipment")
expect "agent sends the same request again" "$response" "200"
expect_equal "tracking number of the second answer" "$(field "$response" trackingNumber)" "$tracking_number"
expect_history RECEIVED_AT_AGENCY

response=$(send POST "/shipment/agent/$tracking_number/cancel" "$agent_token")
expect "agent cancels the shipment" "$response" "200"
expect_history CANCELED
