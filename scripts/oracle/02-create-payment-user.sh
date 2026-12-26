#!/usr/bin/env bash
# Creates the PAYMENT schema used by the payment service, with only the rights it needs.
sqlplus -s / as sysdba <<SQL
WHENEVER SQLERROR EXIT FAILURE
ALTER SESSION SET CONTAINER = FREEPDB1;
CREATE USER payment IDENTIFIED BY "${PAYMENT_DB_PASSWORD}"
  DEFAULT TABLESPACE users QUOTA 200M ON users;
GRANT CREATE SESSION, CREATE TABLE TO payment;
EXIT
SQL
