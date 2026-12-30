CREATE TABLE region (
    id      RAW(16)            NOT NULL,
    code    VARCHAR2(10 CHAR)  NOT NULL,
    name_fr VARCHAR2(100 CHAR) NOT NULL,
    name_ar VARCHAR2(100 CHAR) NOT NULL,
    CONSTRAINT pk_region PRIMARY KEY (id),
    CONSTRAINT uk_region_code UNIQUE (code)
);

CREATE TABLE city (
    id        RAW(16)            NOT NULL,
    code      VARCHAR2(10 CHAR)  NOT NULL,
    name_fr   VARCHAR2(100 CHAR) NOT NULL,
    name_ar   VARCHAR2(100 CHAR) NOT NULL,
    region_id RAW(16)            NOT NULL,
    latitude  BINARY_DOUBLE      NOT NULL,
    longitude BINARY_DOUBLE      NOT NULL,
    CONSTRAINT pk_city PRIMARY KEY (id),
    CONSTRAINT uk_city_code UNIQUE (code),
    CONSTRAINT fk_city_region FOREIGN KEY (region_id) REFERENCES region (id)
);

CREATE TABLE warehouse (
    id      RAW(16) NOT NULL,
    city_id RAW(16) NOT NULL,
    CONSTRAINT pk_warehouse PRIMARY KEY (id),
    CONSTRAINT uk_warehouse_city UNIQUE (city_id),
    CONSTRAINT fk_warehouse_city FOREIGN KEY (city_id) REFERENCES city (id)
);

CREATE TABLE agency (
    id      RAW(16)            NOT NULL,
    code    VARCHAR2(30 CHAR)  NOT NULL,
    name    VARCHAR2(100 CHAR) NOT NULL,
    city_id RAW(16)            NOT NULL,
    address VARCHAR2(255 CHAR) NOT NULL,
    phone   VARCHAR2(20 CHAR)  NOT NULL,
    active  BOOLEAN            NOT NULL,
    version NUMBER(19)         NOT NULL,
    CONSTRAINT pk_agency PRIMARY KEY (id),
    CONSTRAINT uk_agency_code UNIQUE (code),
    CONSTRAINT uk_agency_city_name UNIQUE (city_id, name),
    CONSTRAINT fk_agency_city FOREIGN KEY (city_id) REFERENCES city (id)
);
