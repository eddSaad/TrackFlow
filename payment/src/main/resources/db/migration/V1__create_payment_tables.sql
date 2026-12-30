-- No check constraint on the enum columns: the Java enums already control the values, and a constraint would block each new one.

CREATE TABLE cash_movement (
    id              RAW(16)                     NOT NULL,
    tracking_number VARCHAR2(20 CHAR)           NOT NULL,
    type            VARCHAR2(20 CHAR)           NOT NULL,
    amount          NUMBER(10, 2)               NOT NULL,
    agency_id       RAW(16)                     NOT NULL,
    agent_id        RAW(16)                     NOT NULL,
    agent_name      VARCHAR2(201 CHAR)          NOT NULL,
    occurred_at     TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_cash_movement PRIMARY KEY (id)
);

CREATE INDEX ix_cash_movement_agency ON cash_movement (agency_id, occurred_at);
CREATE INDEX ix_cash_movement_agent ON cash_movement (agency_id, agent_id, occurred_at);
CREATE INDEX ix_cash_movement_occurred ON cash_movement (occurred_at);
