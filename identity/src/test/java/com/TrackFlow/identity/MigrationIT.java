package com.TrackFlow.identity;

import com.TrackFlow.identity.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The migrations and the real configuration on a real Oracle. Run it with ./mvnw test -Dtest=MigrationIT */
@Testcontainers
class MigrationIT {

    @Container
    static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:slim")
            .withStartupTimeout(Duration.ofMinutes(4));

    private static final String PASSWORD = "migration";
    private static int schemas;

    private String user;
    private JdbcTemplate jdbc;

    /** One container for all the tests, and one new schema for each of them. */
    @BeforeEach
    void createSchema() {
        user = "migration_" + ++schemas;
        JdbcTemplate system = connect("system", ORACLE.getPassword());
        system.execute("CREATE USER " + user + " IDENTIFIED BY " + PASSWORD
                + " DEFAULT TABLESPACE users QUOTA UNLIMITED ON users");
        // The rights given by scripts/oracle, and nothing more
        system.execute("GRANT CREATE SESSION, CREATE TABLE TO " + user);
        jdbc = connect(user, PASSWORD);
    }

    @Test
    void emptySchema_getsAllTheTables() {
        start(Map.of());

        assertThat(history()).containsExactly("1 SQL", "2 SQL");
    }

    @Test
    void schemaWithATableOfAnotherService_getsAllTheTablesToo() {
        jdbc.execute("CREATE TABLE table_of_another_service (id NUMBER)");

        start(Map.of());

        assertThat(history()).containsExactly("0 BASELINE", "1 SQL", "2 SQL");
    }

    @Test
    void existingDatabase_keepsItsRows_andLosesItsEnumConstraints() {
        start(Map.of(), "--spring.flyway.enabled=false", "--spring.jpa.hibernate.ddl-auto=create");
        jdbc.execute("CREATE TABLE table_of_another_service (state VARCHAR2(10) CHECK (state in ('OPEN')))");
        insert("CIN");
        assertThatThrownBy(() -> insert("NEW_VALUE")).isInstanceOf(DataIntegrityViolationException.class);

        start(Map.of("SPRING_FLYWAY_BASELINEVERSION", "1"));

        assertThat(history()).containsExactly("1 BASELINE", "2 SQL");
        insert("NEW_VALUE");
        assertThat(jdbc.queryForList("SELECT id_type FROM customers", String.class))
                .containsExactlyInAnyOrder("CIN", "NEW_VALUE");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO table_of_another_service VALUES ('NEW_VALUE')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void secondStart_doesNothing() {
        start(Map.of());
        List<Map<String, Object>> firstHistory = fullHistory();

        start(Map.of());

        assertThat(fullHistory()).isEqualTo(firstHistory);
    }

    /** Runs Flyway then the validation of Hibernate, with the properties of the service, and fails if one of them fails. */
    private void start(Map<String, Object> environmentVariables, String... arguments) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().replace(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(
                        StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, environmentVariables));
        // As arguments, so that the database of a local .env is never used
        String[] database = {
                // The application.properties of the tests is for H2, and hides the real one
                "--spring.config.location=file:src/main/resources/",
                "--spring.datasource.url=" + ORACLE.getJdbcUrl(),
                "--spring.datasource.username=" + user,
                "--spring.datasource.password=" + PASSWORD
        };
        new SpringApplicationBuilder(DatabaseOnly.class)
                .web(WebApplicationType.NONE)
                .environment(environment)
                .profiles("dev")
                .run(Stream.concat(Stream.of(database), Stream.of(arguments)).toArray(String[]::new))
                .close();
    }

    private void insert(String idType) {
        jdbc.update("""
                INSERT INTO customers (id, id_type, id_number, first_name, last_name, phone)
                VALUES (SYS_GUID(), ?, 'AB1', 'Sara', 'Test', '+212600000001')
                """, idType);
    }

    private List<String> history() {
        return fullHistory().stream().map(line -> line.get("version") + " " + line.get("type")).toList();
    }

    private List<Map<String, Object>> fullHistory() {
        return jdbc.queryForList("SELECT * FROM \"flyway_schema_history_identity\" ORDER BY \"installed_rank\"");
    }

    private static JdbcTemplate connect(String username, String password) {
        return new JdbcTemplate(new DriverManagerDataSource(ORACLE.getJdbcUrl(), username, password));
    }

    /** Not a @Configuration, so that the other tests never find it. */
    @ImportAutoConfiguration({DataSourceAutoConfiguration.class, FlywayAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class})
    @EntityScan(basePackageClasses = User.class)
    static class DatabaseOnly {
    }
}
