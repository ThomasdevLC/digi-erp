package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Properties;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.postgresql.PostgreSQLContainer;

class FlywayMigrationIntegrationTest {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(TestcontainersConfiguration.POSTGRES_IMAGE);

    private DriverManagerDataSource dataSource;
    private JdbcTemplate jdbcTemplate;

    @BeforeAll
    static void startPostgres() {
        POSTGRES.start();
    }

    @AfterAll
    static void stopPostgres() {
        POSTGRES.stop();
    }

    @BeforeEach
    void emptyDatabase() {
        dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP SCHEMA public CASCADE");
        jdbcTemplate.execute("CREATE SCHEMA public");
    }

    @Test
    void createsTheSchemaAndTheSystemRolesOnAnEmptyDatabase() throws Exception {
        migrate();

        assertThat(appliedMigrations()).containsExactly("1:SQL", "2:SQL");
        assertThat(roleLabels()).containsExactly("ADMIN", "OP_COLIS", "OP_STOCK");
        assertThat(count("users")).isZero();
    }

    @Test
    void keepsTheDataOfADatabaseCreatedBeforeFlyway() throws Exception {
        runScripts("db/legacy-schema.sql", "db/legacy-data.sql");

        migrate();

        assertThat(appliedMigrations()).containsExactly("1:BASELINE", "2:SQL");
        assertThat(roleLabels()).containsExactly("ADMIN", "OP_COLIS", "AUDITEUR", "OP_STOCK");
        assertThat(jdbcTemplate.queryForList("SELECT email || ':' || password FROM users ORDER BY id", String.class))
                .containsExactly("alice@example.com:hash-alice", "bob@example.com:hash-bob");
        assertThat(jdbcTemplate.queryForList(
                        "SELECT user_id || ':' || role_id FROM user_roles ORDER BY user_id, role_id", String.class))
                .containsExactly("1:1", "2:2", "2:3");
    }

    @Test
    void firstMigrationMatchesTheSchemaGeneratedByHibernate() throws Exception {
        runScripts("db/legacy-schema.sql");
        List<String> legacySchema = describeSchema();
        emptyDatabase();

        migrate();

        assertThat(legacySchema).isNotEmpty();
        assertThat(describeSchema()).containsExactlyElementsOf(legacySchema);
    }

    private void migrate() throws Exception {
        Properties applicationProperties =
                PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"));
        FluentConfiguration configuration = Flyway.configure()
                .dataSource(dataSource)
                .baselineOnMigrate(
                        Boolean.parseBoolean(applicationProperties.getProperty("spring.flyway.baseline-on-migrate")))
                .baselineVersion(applicationProperties.getProperty("spring.flyway.baseline-version"));
        configuration.load().migrate();
    }

    private void runScripts(String... paths) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        for (String path : paths) {
            populator.addScript(new ClassPathResource(path));
        }
        populator.execute(dataSource);
    }

    private List<String> appliedMigrations() {
        return jdbcTemplate.queryForList(
                "SELECT version || ':' || type FROM flyway_schema_history WHERE success ORDER BY installed_rank",
                String.class);
    }

    private List<String> roleLabels() {
        return jdbcTemplate.queryForList("SELECT role_label FROM roles ORDER BY id", String.class);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private List<String> describeSchema() {
        return jdbcTemplate.queryForList("""
                SELECT description FROM (
                    SELECT concat_ws(' ', 'column', table_name, column_name, data_type, character_maximum_length,
                                     is_nullable, column_default, identity_generation) AS description
                    FROM information_schema.columns
                    WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'
                    UNION ALL
                    SELECT concat_ws(' ', 'constraint', conrelid::regclass, conname, pg_get_constraintdef(oid))
                    FROM pg_constraint
                    WHERE connamespace = 'public'::regnamespace
                      AND conrelid IS DISTINCT FROM to_regclass('public.flyway_schema_history')
                    UNION ALL
                    SELECT concat_ws(' ', 'index', indexdef)
                    FROM pg_indexes
                    WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'
                ) AS schema_description
                ORDER BY description
                """, String.class);
    }
}
