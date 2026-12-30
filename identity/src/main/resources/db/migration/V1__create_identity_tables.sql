-- No check constraint on the enum columns: the Java enums already control the values, and a constraint would block each new one.

CREATE TABLE users (
    id           RAW(16)                     NOT NULL,
    first_name   VARCHAR2(100 CHAR)          NOT NULL,
    last_name    VARCHAR2(100 CHAR)          NOT NULL,
    id_type      VARCHAR2(255 CHAR)          NOT NULL,
    id_number    VARCHAR2(30 CHAR)           NOT NULL,
    email        VARCHAR2(255 CHAR)          NOT NULL,
    password     VARCHAR2(255 CHAR)          NOT NULL,
    phone_number VARCHAR2(16 CHAR)           NOT NULL,
    birthday     DATE,
    address      VARCHAR2(100 CHAR),
    role         VARCHAR2(255 CHAR)          NOT NULL,
    created_at   TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    enabled      BOOLEAN                     NOT NULL,
    activated    BOOLEAN DEFAULT TRUE        NOT NULL,
    agency_id    RAW(16),
    city_code    VARCHAR2(10 CHAR),
    driver_type  VARCHAR2(255 CHAR),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_id_document UNIQUE (id_type, id_number)
);

CREATE TABLE customers (
    id         RAW(16)            NOT NULL,
    id_type    VARCHAR2(255 CHAR) NOT NULL,
    id_number  VARCHAR2(30 CHAR)  NOT NULL,
    first_name VARCHAR2(100 CHAR) NOT NULL,
    last_name  VARCHAR2(100 CHAR) NOT NULL,
    phone      VARCHAR2(20 CHAR)  NOT NULL,
    email      VARCHAR2(255 CHAR),
    user_id    RAW(16),
    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT uk_customers_id_document UNIQUE (id_type, id_number),
    CONSTRAINT uk_customers_user UNIQUE (user_id),
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE password_codes (
    id          RAW(16)                     NOT NULL,
    user_id     RAW(16)                     NOT NULL,
    code_hash   VARCHAR2(100 CHAR)          NOT NULL,
    created_at  TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    expires_at  TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    wrong_tries NUMBER(10)                  NOT NULL,
    used        BOOLEAN                     NOT NULL,
    CONSTRAINT pk_password_codes PRIMARY KEY (id),
    CONSTRAINT fk_password_codes_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE registration_sessions (
    id                RAW(16)                     NOT NULL,
    customer_id       RAW(16)                     NOT NULL,
    status            VARCHAR2(255 CHAR)          NOT NULL,
    channel           VARCHAR2(255 CHAR),
    code_hash         VARCHAR2(100 CHAR),
    code_expires_at   TIMESTAMP(9) WITH TIME ZONE,
    expires_at        TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    created_at        TIMESTAMP(9) WITH TIME ZONE NOT NULL,
    last_code_sent_at TIMESTAMP(9) WITH TIME ZONE,
    codes_sent        NUMBER(10) DEFAULT 0        NOT NULL,
    wrong_contacts    NUMBER(10) DEFAULT 0        NOT NULL,
    wrong_codes       NUMBER(10) DEFAULT 0        NOT NULL,
    CONSTRAINT pk_registration_sessions PRIMARY KEY (id),
    CONSTRAINT fk_registration_sessions_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);
