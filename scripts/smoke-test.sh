#!/usr/bin/env bash
# The admin creates the staff of Marrakech and Casablanca. Each one chooses his password with the code received in Mailpit.
# An agent creates a shipment twice with the same requestId, cancels it and gives it back with its refund.
# A parcel is collected at home in Marrakech, until its driver brings it to the warehouse with its cash.
# Then a second shipment goes from MAR-GUELIZ to CAS-MAARIF, until the recipient collects it.
# A third one is delivered at home in Casablanca, at the second try.
# A fourth one is refused at home, comes back to MAR-GUELIZ and is given back with its return fee.
# After each step, Mailpit has exactly the expected emails. The customer reads his shipments, and the public page works.
# Each creation pays the price of its quote. At the end, the cash of the day of MAR-GUELIZ has all these amounts.
# The statistics of the admin have increased by the exact numbers of this run.
# It can run several times a day, at any time: each round starts at a time that is still free.
set -euo pipefail
cd "$(dirname "$0")/.."

API="${API:-http://localhost:8083/v1/api}"
MAILPIT="${MAILPIT:-http://localhost:8025/api/v1}"
AGENCY_CODE="MAR-GUELIZ"
DESTINATION_CODE="CAS-MAARIF"
PASSWORD="agent-password"
SENDER_EMAIL="client@trackflow.local"
RECIPIENT_EMAIL="recipient@trackflow.local"

# The emails of each shipment, in order: one line "address subject" for each
declare -A expected_emails
declare -A SUBJECTS=(
  [IN_TRANSIT]="Un colis est en route pour vous | طرد في الطريق إليك"
  [OUT_FOR_DELIVERY]="Votre colis arrive aujourd’hui | طردك يصل اليوم"
  [READY_TO_COLLECT]="Votre colis est prêt à retirer | طردك جاهز للاستلام"
  [DELIVERED]="Votre colis est livré | تم تسليم طردك"
  [RETURNING]="Votre colis revient vers vous | طردك في طريق العودة إليك"
  [RETURNED]="Votre colis vous attend à l’agence | طردك ينتظرك في الوكالة"
  [CANCELED]="Votre envoi est annulé | تم إلغاء شحنتك")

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

read_statistics() { # service, last day; from the day of the start. The result is in statistics
  statistics=$(send GET "/$1/admin/statistics?from=$start_day&to=$2" "$admin_token")
  expect "admin reads the statistics of $1" "$statistics" "200"
}

increase_of() { # jq list of numbers, statistics at the start, statistics now
  jq -nc --argjson start "${2%$'\n'*}" --argjson now "${3%$'\n'*}" \
    "[[\$start, \$now] | map($1) | transpose[] | .[1] - .[0]]"
}

# In centimes: received, given back and total, for all the agencies then for the origin agency
CASH_NUMBERS="[., ((.agencies[] | select(.agencyId == \"AGENCY\")) // {}) | .received, .givenBack, .total | . // 0 | . * 100 | round]"

expect_cash_statistics() { # last day; payment reads the cash events a little later
  local increase expected total=$((received - given_back))
  expected="[$received,$given_back,$total,$received,$given_back,$total]"
  for _ in {1..15}; do
    read_statistics payment "$1"
    increase=$(increase_of "${CASH_NUMBERS/AGENCY/$agency_id}" "$start_cash_statistics" "$statistics")
    [[ "$increase" != "$expected" ]] || break
    sleep 2
  done
  expect_equal "increase of the cash in the statistics" "$increase" "$expected"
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

last_mail() { # email, words of the subject
  curl -sS -G "$MAILPIT/search" --data-urlencode "query=to:$1 subject:\"$2\"" \
    | jq -r '.messages[0].ID // empty'
}

read_code() { # email, words of the subject, last mail before the request; the result is in code
  local mail
  # The first email after a start is slow
  for _ in {1..30}; do
    mail=$(last_mail "$1" "$2")
    [[ "$mail" == "$3" ]] || break
    sleep 1
  done
  [[ "$mail" != "$3" ]] || { echo "FAILED: no code in Mailpit (one per minute at most)"; exit 1; }
  code=$(curl -sS "$MAILPIT/message/$mail" | jq -r .Text | grep -oE '[0-9]{6}' | head -n 1)
}

choose_password() { # email
  local before code response
  before=$(last_mail "$1" "password code")
  response=$(send POST /auth/password/code "" "{\"email\":\"$1\"}")
  expect "$1 asks for a password code" "$response" "204"
  read_code "$1" "password code" "$before"
  response=$(send POST /auth/password/reset "" \
    "{\"email\":\"$1\",\"code\":\"$code\",\"newPassword\":\"$PASSWORD\"}")
  expect "$1 chooses his password" "$response" "204"
}

log_in() { # email; the result is in token
  local response
  response=$(login "$1" "$PASSWORD")
  if [[ "${response##*$'\n'}" == 401 ]]; then
    choose_password "$1"
    response=$(login "$1" "$PASSWORD")
  fi
  expect "$1 login" "$response" "200"
  token=$(field "$response" accessToken)
}

activate_customer() { # registration id
  local before code response
  before=$(last_mail "$SENDER_EMAIL" "code de vérification")
  response=$(send POST /auth/registration/verify-contact "" \
    "{\"registrationId\":\"$1\",\"channel\":\"EMAIL\",\"value\":\"$SENDER_EMAIL\"}")
  expect "customer confirms his email" "$response" "204"
  read_code "$SENDER_EMAIL" "code de vérification" "$before"
  response=$(send POST /auth/registration/verify-code "" "{\"registrationId\":\"$1\",\"code\":\"$code\"}")
  expect "customer sends his code" "$response" "204"
  response=$(send POST /auth/registration/complete "" \
    "{\"registrationId\":\"$1\",\"password\":\"$PASSWORD\",\"email\":\"$SENDER_EMAIL\"}")
  expect "customer activates his account" "$response" "201"
}

log_in_customer() { # the customer exists since the first shipment; the result is in customer_token
  local response
  response=$(login "$SENDER_EMAIL" "$PASSWORD")
  if [[ "${response##*$'\n'}" == 401 ]]; then
    response=$(send POST /auth/registration/start "" '{"idType":"CIN","idNumber":"CL200001"}')
    expect "customer starts the activation" "$response" "200"
    if [[ "$(field "$response" customerFound)" == true ]]; then
      activate_customer "$(field "$response" registrationId)"
    fi
  fi
  # The account can exist with another password
  log_in "$SENDER_EMAIL"
  customer_token=$token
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

emails_of() { # tracking number
  curl -sS -G "$MAILPIT/search" --data-urlencode "query=\"$1\"" --data-urlencode "limit=50" \
    | jq -r '.messages | sort_by(.Created) | .[] | "\(.To | map(.Address) | join(",")) \(.Subject)"'
}

# An email is not sent when the parcel already has another status: wait for it before the next step
expect_email() { # address, status; the shipment has this new email, and no other
  local emails
  expected_emails[$tracking_number]+="${expected_emails[$tracking_number]:+$'\n'}$1 ${SUBJECTS[$2]}"
  for _ in {1..30}; do
    emails=$(emails_of "$tracking_number")
    if [[ "$emails" == "${expected_emails[$tracking_number]}" ]]; then
      echo "OK: email $2 of $tracking_number to $1, and no other"
      return
    fi
    sleep 1
  done
  echo "FAILED: emails of $tracking_number are:"; echo "$emails"
  echo "instead of:"; echo "${expected_emails[$tracking_number]}"; exit 1
}

expect_public() { # expected status; the page without login shows 5 fields
  local response
  # Small letters and spaces are accepted
  response=$(send GET "/shipment/public/%20${tracking_number,,}%20" "")
  expect "public page of $tracking_number" "$response" "200"
  expect_equal "public status" "$(field "$response" status)" "$1"
  expect_equal "public fields" "$(jq -r 'keys | join(" ")' <<<"${response%$'\n'*}")" \
    "destinationCityCode expectedDeliveryDate originCityCode status trackingNumber"
}

customer_list() { # group; the result is in list
  list=$(send GET "/shipment/client?group=$1&size=50" "$customer_token")
  expect "customer reads the group $1" "$list" "200"
}

expect_in_list() { # what, jq condition on the list, with the tracking number in $number
  expect_equal "$1" "$(jq --arg number "$tracking_number" "$2" <<<"${list%$'\n'*}")" true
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
  received=$((received + $(centimes "$total")))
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
  expect_email "$RECIPIENT_EMAIL" IN_TRANSIT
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
  expect_email "$RECIPIENT_EMAIL" OUT_FOR_DELIVERY
}

come_back_to_marrakech() { # from the warehouse of Casablanca to the agency of Marrakech
  local response trip_id
  finish_old_transports "$dispatcher_mar_token" "$truck_cas"
  response=$(send POST /shipment/dispatch/trips "$dispatcher_cas_token" \
    "{\"destinationCityCode\":\"MAR\",\"driverId\":\"$truck_cas\",$parcels}")
  expect "dispatcher of Casablanca starts a trip" "$response" "201"
  trip_id=$(field "$response" id)
  confirm_all "$dispatcher_mar_token" "$trip_id"
  expect_status RETURNING "the trip back"

  start_round "$dispatcher_mar_token" "$van_mar"
  response=$(send POST /shipment/agent/desk/receive "$agent_token" "{$parcels}")
  expect "agent of Marrakech receives the parcel" "$response" "204"
  confirm_all "$dispatcher_mar_token" "$round_id"
  expect_status RETURNED "the round"
}

# The first call after a start can be too slow for the gateway
for _ in {1..10}; do
  response=$(login "$(read_env ADMIN_EMAIL)" "$(read_env ADMIN_PASSWORD)")
  [[ "${response##*$'\n'}" == 503 ]] || break
  sleep 3
done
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
van_mar_token=$token
employ DELIVERY_PERSON truck.mar@trackflow.local DR100002 "Tarik Truck" '"cityCode":"MAR","driverType":"INTERCITY"'
truck_mar=$staff_id
employ DELIVERY_PERSON van.cas@trackflow.local DR100003 "Victor Van" '"cityCode":"CAS","driverType":"VAN"'
van_cas=$staff_id
employ DELIVERY_PERSON truck.cas@trackflow.local DR100006 "Tahar Truck" '"cityCode":"CAS","driverType":"INTERCITY"'
truck_cas=$staff_id
employ DELIVERY_PERSON moto.cas@trackflow.local DR100005 "Mounir Motorbike" '"cityCode":"CAS","driverType":"MOTORBIKE"'
moto_cas=$staff_id
moto_cas_token=$token

response=$(send GET /payment/agent/day "$agent_token")
expect "agent reads the cash of the day" "$response" "200"
start_day=$(field "$response" date)
start_cash=$(centimes "$(field "$response" total)")
expected_cash=0
# In centimes, also with the cash collected at home
received=0
given_back=0

read_statistics shipment "$start_day"
start_parcel_statistics=$statistics
read_statistics payment "$start_day"
start_cash_statistics=$statistics
for service in shipment payment; do
  expect "statistics of $service for an agent" \
    "$(send GET "/$service/admin/statistics?from=$start_day&to=$start_day" "$agent_token")" "403"
done

echo "--- a shipment canceled at its agency"
response=$(send POST /customer/search "$agent_token" '{"idType":"CIN","idNumber":"cl200001"}')
expect "agent searches the customer (404 = first run)" "$response" "200 404"

parcel="\"destinationAgencyId\":\"$destination_id\",\"deliveryMode\":\"HOME\",\"weightKg\":12"
quote "$parcel"

people="\"sender\":{\"idType\":\"CIN\",\"idNumber\":\"CL200001\",\"firstName\":\"Omar\",\"lastName\":\"Client\",
    \"phone\":\"+212600000002\",\"email\":\"$SENDER_EMAIL\"},
  \"recipient\":{\"name\":\"Hind Recipient\",\"phone\":\"+212600000003\",\"email\":\"$RECIPIENT_EMAIL\"}"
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
received=$expected_cash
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
expect_email "$SENDER_EMAIL" CANCELED
expect_public CANCELED

log_in_customer
customer_list RETURNED_OR_CANCELED
expect_in_list "canceled parcel to take back" 'any(.toTakeBack[]; .trackingNumber == $number and .settlement.type == "REFUND")'
response=$(send POST "/shipment/agent/$tracking_number/give-back" "$agent_token" "{\"amount\":$refund}")
expect "agent gives the parcel and the refund back" "$response" "200"
expected_cash=0
given_back=$(centimes "$refund")
expect_cash "the refund"
customer_list ALL
expect_in_list "canceled parcel given back" '.shipments[0].trackingNumber == $number and .shipments[0].givenBack
  and all(.toTakeBack[]; .trackingNumber != $number)'

echo "--- a parcel collected at home in Marrakech, until the warehouse"
# Tomorrow is never over, at any time. There is no visit on Sunday
visit_day=$(TZ=Africa/Casablanca date -d tomorrow +%F)
[[ "$(date -d "$visit_day" +%u)" != 7 ]] || visit_day=$(date -d "$visit_day + 1 day" +%F)
collection="{\"requestId\":\"$(uuidgen)\",$people,\"collectionAddress\":\"5 rue du Client\",
  \"destinationAgencyId\":\"$destination_id\",\"deliveryMode\":\"AGENCY\",
  \"visitDay\":\"$visit_day\",\"halfDay\":\"MORNING\",\"moreThan20Kg\":false}"
response=$(send POST /shipment/agent/collections "$agent_token" "$collection")
expect "agent records a collection for $visit_day" "$response" "201"
collection_id=$(field "$response" id)
response=$(send POST /shipment/agent/collections "$agent_token" "$collection")
expect "agent sends the same collection again" "$response" "200"
expect_equal "id of the second answer" "$(field "$response" id)" "$collection_id"

response=$(send POST /shipment/dispatch/collections/give "$dispatcher_mar_token" \
  "{\"driverId\":\"$van_mar\",\"collectionIds\":[\"$collection_id\"]}")
expect "dispatcher gives the visit to the van driver" "$response" "204"
response=$(send GET /shipment/driver/collections "$van_mar_token")
expect "driver reads his visits" "$response" "200"
expect_equal "visit with the ID number" "$(jq --arg id "$collection_id" \
  'any(.planned[]; .id == $id and .idNumber == "CL200001")' <<<"${response%$'\n'*}")" true
response=$(send GET /shipment/dispatch/collections "$dispatcher_mar_token")
expect_equal "ID numbers for the dispatcher" "$(jq '[.. | objects | select(has("idNumber"))] | length' \
  <<<"${response%$'\n'*}")" 0

quote "\"destinationAgencyId\":\"$destination_id\",\"deliveryMode\":\"AGENCY\",\"weightKg\":3,\"collectedAtHome\":true"
response=$(send POST "/shipment/driver/collections/$collection_id/quote" "$van_mar_token" '{"weightKg":3}')
expect "driver asks for the price" "$response" "200"
expect_equal "price at the door, in centimes" "$(centimes "$(field "$response" price.total)")" "$(centimes "$total")"
response=$(send POST "/shipment/driver/collections/$collection_id/collect" "$van_mar_token" \
  '{"idChecked":true,"weightKg":3,"cashReceived":1}')
expect_wrong_amount "driver sends a wrong amount" "$response" "$total"
collected="{\"idChecked\":true,\"weightKg\":3,\"cashReceived\":$total}"
response=$(send POST "/shipment/driver/collections/$collection_id/collect" "$van_mar_token" "$collected")
expect "driver collects the parcel" "$response" "200"
received=$((received + $(centimes "$total")))
tracking_number=$(field "$response" trackingNumber)
expected_emails[$tracking_number]=""
response=$(send POST "/shipment/driver/collections/$collection_id/collect" "$van_mar_token" "$collected")
expect "driver taps twice" "$response" "200"
expect_equal "tracking number of the second tap" "$(field "$response" trackingNumber)" "$tracking_number"
expect_status CREATED "the collection"

response=$(send POST /shipment/dispatch/collections/receive "$dispatcher_mar_token" \
  "{\"driverId\":\"$van_mar\",\"trackingNumbers\":[\"$tracking_number\"],\"cashReceived\":1}")
expect_wrong_amount "dispatcher counts a wrong amount" "$response" "$total"
response=$(send POST /shipment/dispatch/collections/receive "$dispatcher_mar_token" \
  "{\"driverId\":\"$van_mar\",\"trackingNumbers\":[\"$tracking_number\"],\"cashReceived\":$total}")
expect "dispatcher receives the parcel and the cash" "$response" "204"
expect_status AT_ORIGIN_WAREHOUSE "the confirmation"
expect_history "CREATED AT_ORIGIN_WAREHOUSE"
# Checked again after the next shipments: payment has then surely read the cash event of this parcel
expect_cash "the collection at home, which is not in the cash of the agency"

echo "--- a shipment from $AGENCY_CODE to $DESTINATION_CODE, until its recipient"
create_parcel AGENCY
expect_public RECEIVED_AT_AGENCY
customer_list ON_THE_WAY
expect_in_list "new parcel on the way" '.shipments[0].trackingNumber == $number'

response=$(send GET "/staff/drivers?type=VAN" "$dispatcher_mar_token")
expect "dispatcher of Marrakech reads his van drivers" "$response" "200"
expect_equal "driver in the list" "$(jq --arg id "$van_mar" 'any(.[]; .id == $id)' <<<"${response%$'\n'*}")" true

bring_to_casablanca

start_round "$dispatcher_cas_token" "$van_cas"
response=$(send POST /shipment/agent/desk/receive "$agent_cas_token" "{$parcels}")
expect "agent of Casablanca receives the parcel" "$response" "204"
confirm_all "$dispatcher_cas_token" "$round_id"
expect_status READY_TO_COLLECT "the second round"
expect_email "$RECIPIENT_EMAIL" READY_TO_COLLECT

response=$(send POST "/shipment/agent/$tracking_number/calls" "$agent_cas_token" '{"result":"ANSWERED"}')
expect "agent of Casablanca calls the recipient" "$response" "201"
response=$(send POST "/shipment/agent/$tracking_number/hand-over" "$agent_cas_token")
expect "agent of Casablanca hands over the parcel" "$response" "200"
expect_history "RECEIVED_AT_AGENCY AT_ORIGIN_WAREHOUSE IN_TRANSIT AT_DESTINATION_WAREHOUSE READY_TO_COLLECT DELIVERED"
expect_email "$SENDER_EMAIL" DELIVERED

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
expect_email "$SENDER_EMAIL" DELIVERED
response=$(send GET "/tracking/agent/shipment-historique/$tracking_number" "$agent_token")
expect_equal "failure reason in the tracking" \
  "$(jq -r 'map(.failureReason // empty) | join(" ")' <<<"${response%$'\n'*}")" ABSENT
response=$(send GET "/shipment/agent/$tracking_number" "$agent_token")
expect_equal "results of the tries" "$(jq -r '.tries | map(.result) | join(" ")' <<<"${response%$'\n'*}")" \
  "FAILED DELIVERED"
customer_list DELIVERED
expect_in_list "delivered parcel" '.shipments[0].trackingNumber == $number'

echo "--- a home delivery refused in Casablanca, that comes back to $AGENCY_CODE"
create_parcel HOME "12 rue des Tests"
bring_to_casablanca
go_out_for_delivery
response=$(send POST "/shipment/driver/deliveries/$tracking_number/failed" "$moto_cas_token" '{"reason":"REFUSED"}')
expect "recipient refuses the parcel" "$response" "200"
response=$(send POST /shipment/dispatch/homes/returns "$dispatcher_cas_token" "{\"driverId\":\"$moto_cas\",$parcels}")
expect "dispatcher of Casablanca confirms the return" "$response" "204"
expect_status RETURNING "the refusal"
expect_email "$SENDER_EMAIL" RETURNING
come_back_to_marrakech
expect_email "$SENDER_EMAIL" RETURNED

customer_list RETURNED_OR_CANCELED
expect_in_list "returned parcel to take back" \
  'any(.toTakeBack[]; .trackingNumber == $number and .settlement.type == "RETURN_FEE")'
response=$(send GET "/shipment/client/$tracking_number" "$customer_token")
expect "customer reads his shipment" "$response" "200"
return_fee=$(field "$response" settlement.amount)
response=$(send GET "/tracking/customer/shipment-historique/$tracking_number" "$customer_token")
expect "customer reads the history of his shipment" "$response" "200"
expect_equal "agencies in the history" "$(jq 'map(select(.placeType == "AGENCY")) | length == 2 and all(.[]; .place != null)' \
  <<<"${response%$'\n'*}")" true
expect_equal "employees in the history" "$(jq 'any(.[]; has("changedByName"))' <<<"${response%$'\n'*}")" false
response=$(send POST "/shipment/agent/$tracking_number/give-back" "$agent_token" "{\"amount\":$return_fee}")
expect "agent gives the parcel back for the return fee" "$response" "200"
expected_cash=$((expected_cash + $(centimes "$return_fee")))
received=$((received + $(centimes "$return_fee")))
expect_cash "all the shipments"

echo "--- the statistics of the admin"
# Read after the last change, so the run is complete even when midnight passed
last_day=$(field "$(send GET /payment/agent/day "$agent_token")" date)
read_statistics shipment "$last_day"
expect_equal "increase of the new parcels, deliveries, home tries and home deliveries" \
  "$(increase_of '[.total | .newParcels, .delivered, .homeTries, .homeDeliveries]' \
    "$start_parcel_statistics" "$statistics")" "[5,2,3,1]"
expect_equal "increase of the new parcels of Marrakech, then of the deliveries, home tries and home deliveries of Casablanca" \
  "$(increase_of '[((.cities[] | select(.cityCode == "MAR")) // {} | .newParcels // 0),
      ((.cities[] | select(.cityCode == "CAS")) // {} | .delivered // 0, .homeTries // 0, .homeDeliveries // 0)]' \
    "$start_parcel_statistics" "$statistics")" "[5,2,3,1]"
expect_equal "increase of the new parcels of the days" \
  "$(increase_of '[.days | map(.newParcels) | add]' "$start_parcel_statistics" "$statistics")" "[5]"
expect_cash_statistics "$last_day"

echo "--- without login"
response=$(send GET /network/cities "")
expect "public cities" "$response" "200"
response=$(send GET /shipment/public/TF-20260101-00000000 "")
expect "public page of an unknown number" "$response" "404"
for path in /network/regions /shipment/client "/shipment/internal/$tracking_number/email"; do
  expect "$path without login" "$(send GET "$path" "")" "401"
done
expect "internal data for a customer" \
  "$(send GET "/shipment/internal/$tracking_number/email" "$customer_token")" "403"

# A late email would only be visible now
for tracking_number in "${!expected_emails[@]}"; do
  expect_equal "emails of $tracking_number at the end" "$(emails_of "$tracking_number")" "${expected_emails[$tracking_number]}"
done
