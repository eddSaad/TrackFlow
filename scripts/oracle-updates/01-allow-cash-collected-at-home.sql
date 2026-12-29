-- Hibernate created a check constraint with the first three cash types, and ddl-auto=update never changes it.
-- Drops only this constraint, so that payment can save COLLECTED_AT_HOME. Has no effect the second time.
WHENEVER SQLERROR EXIT FAILURE
SET SERVEROUTPUT ON
ALTER SESSION SET CONTAINER = FREEPDB1;
BEGIN
  FOR old_check IN (
    SELECT constraint_name FROM dba_constraints
    WHERE owner = 'PAYMENT' AND table_name = 'CASH_MOVEMENT' AND constraint_type = 'C'
      AND LOWER(search_condition_vc) LIKE '%type in (%'
      AND search_condition_vc LIKE '%SHIPMENT_PAID%'
      AND search_condition_vc NOT LIKE '%COLLECTED_AT_HOME%'
  ) LOOP
    EXECUTE IMMEDIATE 'ALTER TABLE payment.cash_movement DROP CONSTRAINT "' || old_check.constraint_name || '"';
    DBMS_OUTPUT.PUT_LINE('Dropped: ' || old_check.constraint_name);
  END LOOP;
END;
/
EXIT
