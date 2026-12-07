package uk.gov.hmcts.reform.pt.schema;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class ColumnLengthSchemaCheckTest {

    private static final String ENTITY_PACKAGE = "uk.gov.hmcts.reform.pt.entity";

    // Match the production major version
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    // Key is "table.column", value is the character_maximum_length in the database
    private static final Map<String, Integer> DB_LENGTHS = new HashMap<>();

    @BeforeAll
    static void migrateAndReadSchema() throws Exception {
        Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .locations("classpath:db/migration")
            .load()
            .migrate();

        String sql = """
            SELECT table_name, column_name, character_maximum_length
            FROM information_schema.columns
            WHERE table_schema = 'public'
              AND character_maximum_length IS NOT NULL
            """;

        try (Connection conn = DriverManager.getConnection(
            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                DB_LENGTHS.put(rs.getString("table_name") + "." + rs.getString("column_name"),
                               rs.getInt("character_maximum_length"));
            }
        }
    }

    @Test
    @DisplayName("Match columns defined in entities have DB counterparts and check lengths")
    void entityLengthsMatchDatabaseColumns() throws Exception {
        List<String> problems = new ArrayList<>();

        for (ColumnLengthDetector.ColumnInfo info : ColumnLengthDetector.extract(ENTITY_PACKAGE)) {
            String key = info.table() + "." + info.column();
            Integer dbLength = DB_LENGTHS.get(key);

            if (dbLength == null) {
                problems.add(key + " (entity " + info.filename() + ") is not a column in the database");
            } else if (info.length() > dbLength) {
                problems.add(key + " declares length " + info.length()
                                 + " in " + info.filename() + " but the database column is " + dbLength);
            }
        }

        assertThat(problems)
            .as("Entity @Column lengths that do not fit the database schema")
            .isEmpty();
    }
}
