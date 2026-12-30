-- No check constraint on the enum columns: the Java enums already control the values, and a constraint would block each new one.

CREATE TABLE shipment (
    tracking_number           VARCHAR2(20 CHAR)           NOT NULL,
    request_id                RAW(16)                     NOT NULL,
    status                    VARCHAR2(30 CHAR)           NOT NULL,
    version                   NUMBER(19)                  NOT NULL,
    created_at                TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    updated_at                TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    customer_id               RAW(16)                     NOT NULL,
    sender_name               VARCHAR2(201 CHAR)          NOT NULL,
    sender_phone              VARCHAR2(20 CHAR)           NOT NULL,
    sender_email              VARCHAR2(255 CHAR),
    recipient_name            VARCHAR2(200 CHAR)          NOT NULL,
    recipient_phone           VARCHAR2(16 CHAR)           NOT NULL,
    recipient_email           VARCHAR2(255 CHAR),
    origin_agency_id          RAW(16)                     NOT NULL,
    origin_agency_name        VARCHAR2(100 CHAR)          NOT NULL,
    origin_city_code          VARCHAR2(10 CHAR)           NOT NULL,
    destination_agency_id     RAW(16)                     NOT NULL,
    destination_agency_name   VARCHAR2(100 CHAR)          NOT NULL,
    destination_city_code     VARCHAR2(10 CHAR)           NOT NULL,
    location_type             VARCHAR2(10 CHAR)           NOT NULL,
    location_city_code        VARCHAR2(10 CHAR)           NOT NULL,
    location_agency_id        RAW(16),
    delivery_mode             VARCHAR2(10 CHAR)           NOT NULL,
    street_address            VARCHAR2(255 CHAR),
    address_to_correct        BOOLEAN                     NOT NULL,
    address_corrected_at      TIMESTAMP(9) WITH TIME ZONE,
    address_corrected_by_id   RAW(16),
    address_corrected_by_name VARCHAR2(201 CHAR),
    failed_tries              NUMBER(10)                  NOT NULL,
    goes_to_agency            BOOLEAN                     NOT NULL,
    last_failure_reason       VARCHAR2(20 CHAR),
    weight_kg                 NUMBER(5, 2)                NOT NULL,
    distance_km               NUMBER(10)                  NOT NULL,
    expected_delivery_date    DATE                        NOT NULL,
    price_base                NUMBER(10, 2)               NOT NULL,
    price_distance            NUMBER(10, 2)               NOT NULL,
    price_extra_weight        NUMBER(10, 2)               NOT NULL,
    price_home_delivery       NUMBER(10, 2)               NOT NULL,
    price_home_collection     NUMBER(10, 2),
    price_total               NUMBER(10, 2)               NOT NULL,
    refund_amount             NUMBER(10, 2),
    created_by_id             RAW(16)                     NOT NULL,
    last_day_to_collect       DATE,
    given_back_at             TIMESTAMP(9) WITH TIME ZONE,
    given_back_by_id          RAW(16),
    given_back_by_name        VARCHAR2(201 CHAR),
    CONSTRAINT pk_shipment PRIMARY KEY (tracking_number),
    CONSTRAINT uk_shipment_request_id UNIQUE (request_id)
);

CREATE INDEX ix_shipment_location_city ON shipment (location_city_code, location_type, status);
CREATE INDEX ix_shipment_location_agency ON shipment (location_agency_id, status);
CREATE INDEX ix_shipment_customer ON shipment (customer_id, created_at);
CREATE INDEX ix_shipment_created ON shipment (created_at);

CREATE TABLE shipment_status_history (
    id              RAW(16)                     NOT NULL,
    shipment_id     VARCHAR2(20 CHAR)           NOT NULL,
    from_status     VARCHAR2(30 CHAR),
    to_status       VARCHAR2(30 CHAR)           NOT NULL,
    place_type      VARCHAR2(10 CHAR)           NOT NULL,
    place           VARCHAR2(100 CHAR),
    city_code       VARCHAR2(10 CHAR)           NOT NULL,
    changed_by_id   RAW(16)                     NOT NULL,
    changed_by_name VARCHAR2(201 CHAR)          NOT NULL,
    changed_at      TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    failure_reason  VARCHAR2(20 CHAR),
    CONSTRAINT pk_shipment_status_history PRIMARY KEY (id),
    CONSTRAINT fk_status_history_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (tracking_number)
);

CREATE INDEX ix_status_history_shipment ON shipment_status_history (shipment_id, changed_at);
CREATE INDEX ix_status_history_status ON shipment_status_history (to_status, changed_at);

CREATE TABLE recipient_call (
    id          RAW(16)                     NOT NULL,
    shipment_id VARCHAR2(20 CHAR)           NOT NULL,
    result      VARCHAR2(15 CHAR)           NOT NULL,
    note        VARCHAR2(200 CHAR),
    agent_id    RAW(16)                     NOT NULL,
    agent_name  VARCHAR2(201 CHAR)          NOT NULL,
    called_at   TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_recipient_call PRIMARY KEY (id),
    CONSTRAINT fk_recipient_call_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (tracking_number)
);

CREATE INDEX ix_recipient_call_shipment ON recipient_call (shipment_id, called_at);

CREATE TABLE delivery_try (
    id                       RAW(16)                     NOT NULL,
    shipment_id              VARCHAR2(20 CHAR)           NOT NULL,
    open_tracking_number     VARCHAR2(20 CHAR),
    city_code                VARCHAR2(10 CHAR)           NOT NULL,
    driver_id                RAW(16)                     NOT NULL,
    driver_name              VARCHAR2(201 CHAR)          NOT NULL,
    given_at                 TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    given_by_id              RAW(16)                     NOT NULL,
    given_by_name            VARCHAR2(201 CHAR)          NOT NULL,
    taken_at                 TIMESTAMP(9) WITH TIME ZONE,
    finished_at              TIMESTAMP(9) WITH TIME ZONE,
    result                   VARCHAR2(10 CHAR),
    failure_reason           VARCHAR2(20 CHAR),
    received_by              VARCHAR2(10 CHAR),
    received_by_name         VARCHAR2(200 CHAR),
    returned_at              TIMESTAMP(9) WITH TIME ZONE,
    return_confirmed_by_id   RAW(16),
    return_confirmed_by_name VARCHAR2(201 CHAR),
    CONSTRAINT pk_delivery_try PRIMARY KEY (id),
    CONSTRAINT uk_delivery_try_open UNIQUE (open_tracking_number),
    CONSTRAINT fk_delivery_try_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (tracking_number)
);

CREATE INDEX ix_delivery_try_city ON delivery_try (city_code, open_tracking_number);
CREATE INDEX ix_delivery_try_driver ON delivery_try (driver_id, open_tracking_number);
CREATE INDEX ix_delivery_try_shipment ON delivery_try (shipment_id, given_at);
CREATE INDEX ix_delivery_try_finished ON delivery_try (finished_at);

CREATE TABLE transport (
    id                    RAW(16)                     NOT NULL,
    type                  VARCHAR2(10 CHAR)           NOT NULL,
    start_city_code       VARCHAR2(10 CHAR)           NOT NULL,
    destination_city_code VARCHAR2(10 CHAR),
    scheduled_at          TIMESTAMP(9),
    round_key             VARCHAR2(40 CHAR),
    driver_id             RAW(16)                     NOT NULL,
    driver_name           VARCHAR2(201 CHAR)          NOT NULL,
    driver_on_road_id     RAW(16),
    departure             TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    returned_at           TIMESTAMP(9) WITH TIME ZONE,
    created_by_id         RAW(16)                     NOT NULL,
    CONSTRAINT pk_transport PRIMARY KEY (id),
    CONSTRAINT uk_transport_round UNIQUE (round_key),
    CONSTRAINT uk_transport_driver UNIQUE (driver_on_road_id)
);

CREATE INDEX ix_transport_start ON transport (start_city_code, departure);
CREATE INDEX ix_transport_destination ON transport (destination_city_code, departure);

CREATE TABLE transport_line (
    id                RAW(16)                     NOT NULL,
    version           NUMBER(19)                  NOT NULL,
    transport_id      RAW(16)                     NOT NULL,
    shipment_id       VARCHAR2(20 CHAR)           NOT NULL,
    direction         VARCHAR2(15 CHAR)           NOT NULL,
    agency_id         RAW(16),
    agency_name       VARCHAR2(255 CHAR),
    city_code         VARCHAR2(255 CHAR),
    loaded_at         TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    confirmed_at      TIMESTAMP(9) WITH TIME ZONE,
    confirmed_by_id   RAW(16),
    confirmed_by_name VARCHAR2(201 CHAR),
    missing_since     TIMESTAMP(9) WITH TIME ZONE,
    CONSTRAINT pk_transport_line PRIMARY KEY (id),
    CONSTRAINT fk_transport_line_transport FOREIGN KEY (transport_id) REFERENCES transport (id),
    CONSTRAINT fk_transport_line_shipment FOREIGN KEY (shipment_id) REFERENCES shipment (tracking_number)
);

CREATE INDEX ix_transport_line_transport ON transport_line (transport_id);
CREATE INDEX ix_transport_line_shipment ON transport_line (shipment_id);
CREATE INDEX ix_transport_line_agency ON transport_line (agency_id, confirmed_at);

CREATE TABLE collection_request (
    id                      RAW(16)                     NOT NULL,
    request_id              RAW(16)                     NOT NULL,
    version                 NUMBER(19)                  NOT NULL,
    created_at              TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    recorded_by_id          RAW(16)                     NOT NULL,
    recorded_by_name        VARCHAR2(201 CHAR)          NOT NULL,
    origin_agency_id        RAW(16)                     NOT NULL,
    origin_agency_name      VARCHAR2(100 CHAR)          NOT NULL,
    origin_city_code        VARCHAR2(10 CHAR)           NOT NULL,
    customer_id             RAW(16)                     NOT NULL,
    sender_name             VARCHAR2(201 CHAR)          NOT NULL,
    sender_phone            VARCHAR2(20 CHAR)           NOT NULL,
    sender_email            VARCHAR2(255 CHAR),
    sender_id_type          VARCHAR2(10 CHAR)           NOT NULL,
    sender_id_number        VARCHAR2(30 CHAR)           NOT NULL,
    collection_address      VARCHAR2(255 CHAR)          NOT NULL,
    recipient_name          VARCHAR2(200 CHAR)          NOT NULL,
    recipient_phone         VARCHAR2(16 CHAR)           NOT NULL,
    recipient_email         VARCHAR2(255 CHAR),
    destination_agency_id   RAW(16)                     NOT NULL,
    destination_agency_name VARCHAR2(100 CHAR)          NOT NULL,
    destination_city_code   VARCHAR2(10 CHAR)           NOT NULL,
    delivery_mode           VARCHAR2(10 CHAR)           NOT NULL,
    street_address          VARCHAR2(255 CHAR),
    visit_day               DATE                        NOT NULL,
    half_day                VARCHAR2(10 CHAR)           NOT NULL,
    more_than_20_kg         BOOLEAN                     NOT NULL,
    driver_id               RAW(16),
    driver_name             VARCHAR2(201 CHAR),
    driver_type             VARCHAR2(10 CHAR),
    missed_visits           NUMBER(10)                  NOT NULL,
    state                   VARCHAR2(15 CHAR)           NOT NULL,
    closing_reason          VARCHAR2(20 CHAR),
    finished_at             TIMESTAMP(9) WITH TIME ZONE,
    tracking_number         VARCHAR2(20 CHAR),
    received_at             TIMESTAMP(9) WITH TIME ZONE,
    received_by_id          RAW(16),
    received_by_name        VARCHAR2(201 CHAR),
    CONSTRAINT pk_collection_request PRIMARY KEY (id),
    CONSTRAINT uk_collection_request_id UNIQUE (request_id),
    CONSTRAINT uk_collection_shipment UNIQUE (tracking_number),
    CONSTRAINT fk_collection_shipment FOREIGN KEY (tracking_number) REFERENCES shipment (tracking_number)
);

CREATE INDEX ix_collection_agency ON collection_request (origin_agency_id, state);
CREATE INDEX ix_collection_city ON collection_request (origin_city_code, state);
CREATE INDEX ix_collection_driver ON collection_request (driver_id, state);

CREATE TABLE outbox_events (
    id             RAW(16)            NOT NULL,
    aggregate_type VARCHAR2(255 CHAR),
    aggregate_id   VARCHAR2(255 CHAR),
    event_type     VARCHAR2(255 CHAR),
    payload        CLOB,
    published      BOOLEAN            NOT NULL,
    created_at     TIMESTAMP(9),
    CONSTRAINT pk_outbox_events PRIMARY KEY (id)
);
