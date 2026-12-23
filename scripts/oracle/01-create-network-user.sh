#!/usr/bin/env bash
# Creates the NETWORK schema used by the network service, with only the rights it needs.
sqlplus -s / as sysdba <<SQL
WHENEVER SQLERROR EXIT FAILURE
ALTER SESSION SET CONTAINER = FREEPDB1;
CREATE USER network IDENTIFIED BY "${NETWORK_DB_PASSWORD}"
  DEFAULT TABLESPACE users QUOTA 200M ON users;
GRANT CREATE SESSION, CREATE TABLE TO network;
EXIT
SQL
