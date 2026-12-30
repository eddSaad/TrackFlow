-- Hibernate created these constraints with the values of that day, so they refuse each new value of an enum.
-- Another service can use the same schema: only the tables of network are listed.
-- No column of network is an enum today: this only cleans a database that has such an old constraint.
BEGIN
    FOR old_check IN (
        SELECT table_name, constraint_name
        FROM user_constraints
        WHERE constraint_type = 'C'
          AND table_name IN ('REGION', 'CITY', 'WAREHOUSE', 'AGENCY')
          AND REGEXP_LIKE(search_condition_vc, '^\(*"?[a-z0-9_]+"? +in *\(''[^()]*''\)+$', 'i')
    ) LOOP
        EXECUTE IMMEDIATE 'ALTER TABLE ' || old_check.table_name
            || ' DROP CONSTRAINT "' || old_check.constraint_name || '"';
    END LOOP;
END;
/
