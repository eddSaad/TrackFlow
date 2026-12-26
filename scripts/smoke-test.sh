#!/usr/bin/env bash
# The admin creates the staff of Marrakech and Casablanca. Each one chooses his password with the code received in Mailpit.
# An agent creates a shipment twice with the same requestId, cancels it and gives it back with its refund.
# Then a second shipment goes from MAR-GUELIZ to CAS-MAARIF, until the recipient collects it.
# A third one is delivered at home in Casablanca, at the second try.
# Each creation pays the price of its quote. At the end, the cash of the day of MAR-GUELIZ has all these amounts.
# It can run several times a day, at any time: each round starts at a time that is still free.
set -euo pipefail
cd "$(dirname "$0")/.."

API="${API:-http://localhost:8083/v1/api}"
MAILPIT="${MAILPIT:-http://localhost:8025/api/v1}"
AGENCY_CODE="MAR-GUELIZ"
DESTINATION_CODE="CAS-MAARIF"
STAFF_PASSWORD="agent-password"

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

expect_wrong_amount() { # step, response, right amount
  expect "$1" "$2" "409"
  expect_equal "right amount in the answer" "$(centimes "$(field "$2" expectedAmount)")" "$(centimes "$3")"
}

# The amounts are compared in centimes, without decimals
centimes() { jq -n "$1 * 100 | round"; }

cash_of() { # date; the total of the agency, in centimes
  centimes "$(field "$(send GET "/payment/agent/day?date=$1" "$agent_token")" total)"
}

# In centimes. The script can run around midnight, so the cash of two days can count
cash_since_start() {
  local today total
  today=$(field "$(send GET /payment/agent/day "$agent_token")" date)
  total=$(cash_of "$start_day")
  [[ "$today" == "$start_day" ]] || total=$((total + $(cash_of "$today")))
  echo "$total"
}

expect_cash() { # step; the cash increased by expected_cash since the start
  local increase
  for _ in {1..15}; do
    increase=$(($(cash_since_start) - start_cash))
    if [[ "$increase" == "$expected_cash" ]]; then
      echo "OK: cash of $AGENCY_CODE after $1 is $increase centimes more than at the start"
      return
    fi
    sleep 2
  done
  echo "FAILED: cash of $AGENCY_CODE after $1 increased by $increase centimes instead of $expected_cash"; exit 1
}

quote() { # parcel in json; the result is in total
  local response
  response=$(send POST /shipment/agent/quote "$agent_token" "{$1}")
  expect "agent asks for a price" "$response" "200"
  total=$(field "$response" price.total)
}

expect_history() { # all the statuses of the shipment, in order
  local history statuses
  for _ in {1..15}; do
    history=$(send GET "/tracking/agent/shipment-historique/$tracking_number" "$agent_token")
    statuses=$(jq -r 'if type == "array" then map(.newStatus) | join(" ") else "" end' <<<"${history%$'\n'*}")
    if [[ "$statuses" == "$1" ]]; then
      echo "OK: history of $tracking_number is $1"
      return
    fi
    sleep 2
  done
  echo "FAILED: history of $tracking_number is $statuses instead of $1 after 30 seconds"; exit 1
}

login() { send POST /auth/login "" "{\"email\":\"$1\",\"password\":\"$2\"}"; }

last_code_mail() { # email
  curl -sS -G "$MAILPIT/search" --data-urlencode "query=to:$1 subject:\"password code\"" \
    | jq -r '.messages[0].ID // empty'
}

choose_password() { # email
  local before mail code response
  before=$(last_code_mail "$1")
  response=$(send POST /auth/password/code "" "{\"email\":\"$1\"}")
  expect "$1 asks for a password code" "$response" "204"
  # The first email after a start is slow
  for _ in {1..30}; do
    mail=$(last_code_mail "$1")
    [[ "$mail" == "$before" ]] || break
    sleep 1
  done
  [[ "$mail" != "$before" ]] || { echo "FAILED: no password code in Mailpit (one per minute at most)"; exit 1; }
  code=$(curl -sS "$MAILPIT/message/$mail" | jq -r .Text | grep -oE '[0-9]{6}' | head -n 1)
  response=$(send POST /auth/password/reset "" \
    "{\"email\":\"$1\",\"code\":\"$code\",\"newPassword\":\"$STAFF_PASSWORD\"}")
  expect "$1 chooses his password" "$response" "204"
}

log_in() { # email; the result is in token
  local response
  response=$(login "$1" "$STAFF_PASSWORD")
  if [[ "${response##*$'\n'}" == 401 ]]; then
    choose_password "$1"
    response=$(login "$1" "$STAFF_PASSWORD")
  fi
  expect "$1 login" "$response" "200"
  token=$(field "$response" accessToken)
}

# The employee is created, or gets his place of work again; then he logs in. The results are in staff_id and token
employ() { # role, email, ID number, first and last name, place of work in json
  local response data="\"firstName\":\"${4% *}\",\"lastName\":\"${4#* }\",\"phone\":\"+212600000001\",$5"
  response=$(send POST /staff "$admin_token" \
    "{$data,\"idType\":\"CIN\",\"idNumber\":\"$3\",\"email\":\"$2\",\"role\":\"$1\"}")
  expect "admin creates $2 (409 = already created)" "$response" "201 409"
  if [[ "${response##*$'\n'}" == 409 ]]; then
    response=$(send GET "/staff?role=$1&size=100" "$admin_token")
    staff_id=$(jq -r --arg email "$2" '.content[] | select(.email == $email) | .id' <<<"${response%$'\n'*}")
    response=$(send PUT "/staff/$staff_id" "$admin_token" "{$data}")
    expect "admin checks the place of work of $2" "$response" "200"
  fi
  staff_id=$(field "$response" id)
  log_in "$2"
}

confirm_all() { # dispatcher token, id of a transport; the parcels that nobody took are in the warehouse again
  local response numbers
  response=$(send GET /shipment/dispatch/arrivals "$1")
  numbers=$(jq -c --arg id "$2" '[.[] | select(.id == $id) | .parcels[].trackingNumber]' <<<"${response%$'\n'*}")
  response=$(send POST "/shipment/dispatch/arrivals/$2" "$1" "{\"trackingNumbers\":${numbers:-[]}}")
  expect "dispatcher confirms the parcels of the transport" "$response" "204"
}

finish_old_transports() { # token of the dispatcher where the driver arrives, driver; after a run that failed
  local response id
  response=$(send GET /shipment/dispatch/arrivals "$1")
  for id in $(jq -r --arg driver "$2" '.[] | select(.driver.id == $driver and .state == "ON_ROAD") | .id' \
      <<<"${response%$'\n'*}"); do
    confirm_all "$1" "$id"
  done
}

free_time() { # response with the rounds of today: the current time, or the next one without a round
  local minutes time
  minutes=$((10#$(date +%H) * 60 + 10#$(date +%M)))
  while :; do
    time=$(printf '%02d:%02d' $((minutes / 60 % 24)) $((minutes % 60)))
    jq -e --arg time "$time" 'all(.[]; .time != $time)' <<<"${1%$'\n'*}" > /dev/null && break
    minutes=$((minutes + 1))
  done
  echo "$time"
}

start_round() { # dispatcher token, van driver; the result is in round_id
  local response
  finish_old_transports "$1" "$2"
  response=$(send GET /shipment/dispatch/rounds "$1")
  expect "dispatcher reads the rounds of today" "$response" "200"
  response=$(send POST /shipment/dispatch/rounds "$1" "{\"time\":\"$(free_time "$response")\",\"driverId\":\"$2\"}")
  expect "dispatcher starts a round" "$response" "201"
  round_id=$(field "$response" id)
}

expect_status() { # expected status, step
  local response
  response=$(send GET "/shipment/agent/$tracking_number" "$agent_token")
  expect_equal "status after $2" "$(field "$response" status)" "$1"
}

create_parcel() { # delivery mode, street address; the results are in tracking_number and parcels
  local response parcel="\"destinationAgencyId\":\"$destination_id\",\"weightKg\":3,\"deliveryMode\":\"$1\""
  quote "$parcel"
  response=$(send POST /shipment/agent "$agent_token" \
    "{\"requestId\":\"$(uuidgen)\",$people,$parcel,\"cashReceived\":$total${2:+,\"streetAddress\":\"$2\"}}")
  expect "agent of Marrakech creates a shipment" "$response" "201"
  expected_cash=$((expected_cash + $(centimes "$total")))
  tracking_number=$(field "$response" trackingNumber)
  parcels="\"trackingNumbers\":[\"$tracking_number\"]"
}

bring_to_casablanca() { # from the agency of Marrakech to the warehouse of Casablanca
  local response trip_id
  start_round "$dispatcher_mar_token" "$van_mar"
  response=$(send POST /shipment/agent/desk/give "$agent_token" "{\"roundId\":\"$round_id\",$parcels}")
  expect "agent of Marrakech gives the parcel to the van driver" "$response" "204"
  response=$(send POST "/shipment/agent/$tracking_number/cancel" "$agent_token" "{\"refund\":$total}")
  expect "agent cannot cancel a parcel on the road" "$response" "409"
  confirm_all "$dispatcher_mar_token" "$round_id"
  expect_status AT_ORIGIN_WAREHOUSE "the first round"

  finish_old_transports "$dispatcher_cas_token" "$truck_mar"
  response=$(send POST /shipment/dispatch/trips "$dispatcher_mar_token" \
    "{\"destinationCityCode\":\"CAS\",\"driverId\":\"$truck_mar\",$parcels}")
  expect "dispatcher of Marrakech starts a trip" "$response" "201"
  trip_id=$(field "$response" id)
  expect_status IN_TRANSIT "the departure of the trip"
  confirm_all "$dispatcher_cas_token" "$trip_id"
  expect_status AT_DESTINATION_WAREHOUSE "the trip"
}

go_out_for_delivery() { # the motorbike driver of Casablanca takes the parcel
  local response
  response=$(send POST /shipment/dispatch/homes/give "$dispatcher_cas_token" "{\"driverId\":\"$moto_cas\",$parcels}")
  expect "dispatcher of Casablanca gives the parcel to the motorbike driver" "$response" "204"
  response=$(send POST /shipment/driver/deliveries/take "$moto_cas_token" "{$parcels}")
  expect "driver takes the parcel" "$response" "204"
  expect_status OUT_FOR_DELIVERY "the departure of the driver"
}

response=$(login "$(read_env ADMIN_EMAIL)" "$(read_env ADMIN_PASSWORD)")
expect "admin login" "$response" "200"
admin_token=$(field "$response" accessToken)

response=$(send GET "/network/admin/agencies?active=true" "$admin_token")
expect "admin reads the agencies" "$response" "200"
agency_id=$(agency_id_of "$AGENCY_CODE" "$response")
destination_id=$(agency_id_of "$DESTINATION_CODE" "$response")

employ AGENT agent@trackflow.local AG100001 "Sara Agent" "\"agencyId\":\"$agency_id\""
agent_token=$token
employ AGENT agent.cas@trackflow.local AG100002 "Nadia Agent" "\"agencyId\":\"$destination_id\""
agent_cas_token=$token
employ DISPATCHER dispatcher.mar@trackflow.local DI100001 "Driss Dispatcher" '"cityCode":"MAR"'
dispatcher_mar_token=$token
employ DISPATCHER dispatcher.cas@trackflow.local DI100002 "Karim Dispatcher" '"cityCode":"CAS"'
dispatcher_cas_token=$token
# A driver must have chosen his password before he can be sent on the road
employ DELIVERY_PERSON van.mar@trackflow.local DR100001 "Vera Van" '"cityCode":"MAR","driverType":"VAN"'
van_mar=$staff_id
employ DELIVERY_PERSON truck.mar@trackflow.local DR100002 "Tarik Truck" '"cityCode":"MAR","driverType":"INTERCITY"'
truck_mar=$staff_id
employ DELIVERY_PERSON van.cas@trackflow.local DR100003 "Victor Van" '"cityCode":"CAS","driverType":"VAN"'
van_cas=$staff_id
employ DELIVERY_PERSON moto.cas@trackflow.local DR100005 "Mounir Motorbike" '"cityCode":"CAS","driverType":"MOTORBIKE"'
moto_cas=$staff_id
moto_cas_token=$token

response=$(send GET /payment/agent/day "$agent_token")
expect "agent reads the cash of the day" "$response" "200"
start_day=$(field "$response" date)
start_cash=$(centimes "$(field "$response" total)")
expected_cash=0

echo "--- a shipment canceled at its agency"
response=$(send POST /customer/search "$agent_token" '{"idType":"CIN","idNumber":"cl200001"}')
expect "agent searches the customer (404 = first run)" "$response" "200 404"

parcel="\"destinationAgencyId\":\"$destination_id\",\"deliveryMode\":\"HOME\",\"weightKg\":12"
quote "$parcel"

people="\"sender\":{\"idType\":\"CIN\",\"idNumber\":\"CL200001\",\"firstName\":\"Omar\",\"lastName\":\"Client\",
    \"phone\":\"+212600000002\",\"email\":\"client@trackflow.local\"},
  \"recipient\":{\"name\":\"Hind Recipient\",\"phone\":\"+212600000003\"}"
shipment="\"requestId\":\"$(uuidgen)\",$parcel,\"streetAddress\":\"12 rue des Tests\",$people"
response=$(send POST /shipment/agent "$agent_token" "{$shipment,\"cashReceived\":1}")
expect_wrong_amount "agent sends a wrong amount" "$response" "$total"
shipment="{$shipment,\"cashReceived\":$total}"
response=$(send POST /shipment/agent "$agent_token" "$shipment")
expect "agent creates a shipment from $AGENCY_CODE to $DESTINATION_CODE" "$response" "201"
tracking_number=$(field "$response" trackingNumber)
expect_equal "price of the shipment" "$(field "$response" price.total)" "$total"

response=$(send POST /shipment/agent "$agent_token" "$shipment")
expect "agent sends the same request again" "$response" "200"
expect_equal "tracking number of the second answer" "$(field "$response" trackingNumber)" "$tracking_number"
expect_history RECEIVED_AT_AGENCY
expected_cash=$(centimes "$total")
expect_cash "the creation"

response=$(send GET "/shipment/agent/$tracking_number" "$agent_token")
refund=$(field "$response" cancelRefund)
expect_equal "refund at the agency, in centimes" "$(centimes "$refund")" "$(centimes "$total")"
response=$(send POST "/shipment/agent/$tracking_number/cancel" "$agent_token" '{"refund":1}')
expect_wrong_amount "agent sends a wrong refund" "$response" "$refund"
response=$(send POST "/shipment/agent/$tracking_number/cancel" "$agent_token" "{\"refund\":$refund}")
expect "agent cancels the shipment" "$response" "200"
expect_equal "settlement" "$(field "$response" settlement.type)" REFUND
expect_history "RECEIVED_AT_AGENCY CANCELED"
response=$(send POST "/shipment/agent/$tracking_number/give-back" "$agent_token" "{\"amount\":$refund}")
expect "agent gives the parcel and the refund back" "$response" "200"
expected_cash=0
expect_cash "the refund"

echo "--- a shipment from $AGENCY_CODE to $DESTINATION_CODE, until its recipient"
create_parcel AGENCY

response=$(send GET "/staff/drivers?type=VAN" "$dispatcher_mar_token")
expect "dispatcher of Marrakech reads his van drivers" "$response" "200"
expect_equal "driver in the list" "$(jq --arg id "$van_mar" 'any(.[]; .id == $id)' <<<"${response%$'\n'*}")" true

bring_to_casablanca

start_round "$dispatcher_cas_token" "$van_cas"
response=$(send POST /shipment/agent/desk/receive "$agent_cas_token" "{$parcels}")
expect "agent of Casablanca receives the parcel" "$response" "204"
confirm_all "$dispatcher_cas_token" "$round_id"
expect_status READY_TO_COLLECT "the second round"

response=$(send POST "/shipment/agent/$tracking_number/calls" "$agent_cas_token" '{"result":"ANSWERED"}')
expect "agent of Casablanca calls the recipient" "$response" "201"
response=$(send POST "/shipment/agent/$tracking_number/hand-over" "$agent_cas_token")
expect "agent of Casablanca hands over the parcel" "$response" "200"
expect_history "RECEIVED_AT_AGENCY AT_ORIGIN_WAREHOUSE IN_TRANSIT AT_DESTINATION_WAREHOUSE READY_TO_COLLECT DELIVERED"

echo "--- a home delivery from $AGENCY_CODE to Casablanca, delivered at the second try"
create_parcel HOME "12 rue des Tests"
bring_to_casablanca

go_out_for_delivery
response=$(send POST "/shipment/driver/deliveries/$tracking_number/failed" "$moto_cas_token" '{"reason":"ABSENT"}')
expect "driver does not find the recipient" "$response" "200"
expect_equal "next step of the parcel" "$(field "$response" next)" TRY_AGAIN
response=$(send POST /shipment/dispatch/homes/returns "$dispatcher_cas_token" "{\"driverId\":\"$moto_cas\",$parcels}")
expect "dispatcher of Casablanca confirms the return" "$response" "204"
expect_status AT_DESTINATION_WAREHOUSE "the first try"

go_out_for_delivery
response=$(send POST "/shipment/driver/deliveries/$tracking_number/delivered" "$moto_cas_token" \
  '{"receivedBy":"RECIPIENT"}')
expect "driver delivers the parcel" "$response" "204"
expect_history "RECEIVED_AT_AGENCY AT_ORIGIN_WAREHOUSE IN_TRANSIT AT_DESTINATION_WAREHOUSE OUT_FOR_DELIVERY \
DELIVERY_FAILED AT_DESTINATION_WAREHOUSE OUT_FOR_DELIVERY DELIVERED"
response=$(send GET "/tracking/agent/shipment-historique/$tracking_number" "$agent_token")
expect_equal "failure reason in the tracking" \
  "$(jq -r 'map(.failureReason // empty) | join(" ")' <<<"${response%$'\n'*}")" ABSENT
response=$(send GET "/shipment/agent/$tracking_number" "$agent_token")
expect_equal "results of the tries" "$(jq -r '.tries | map(.result) | join(" ")' <<<"${response%$'\n'*}")" \
  "FAILED DELIVERED"
expect_cash "all the shipments"
