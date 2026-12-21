package uk.gov.hmcts.reform.pt.schema;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class ColumnLengthSchemaCheckTest {

    private static final String ENTITY_PACKAGE = "uk.gov.hmcts.reform.pt.entity";

    private static final String LENGTHS_FILE = "/field-lengths.json";

    // Case fields that are never saved to a column, so have no length to match
    private static final Set<String> NOT_SAVED = Set.of(
        "casePaymentHistoryViewer",
        "documentIdToDelete",
        "formattedCaseName",
        "formattedPropertyAddress",
        "landlordDetails.landlord.pcqId",
        "landlordDetails.representative.pcqId",
        "tenantDetails.pcqId"
    );

    // Match the production major version
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    // Key is "table.column", value is the character_maximum_length in the database
    private static final Map<String, Integer> DB_LENGTHS = new HashMap<>();

    // "table.column" of every text column, which has no maximum length
    private static final Set<String> TEXT_COLUMNS = new HashSet<>();

    record FieldLength(int max, String column) {
    }

    @BeforeAll
    static void migrateAndReadSchema() throws Exception {
        Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .locations("classpath:db/migration")
            .load()
            .migrate();

        String sql = """
            SELECT table_name, column_name, data_type, character_maximum_length
            FROM information_schema.columns
            WHERE table_schema = 'public'
              AND (character_maximum_length IS NOT NULL OR data_type = 'text')
            """;

        try (Connection conn = DriverManager.getConnection(
            postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                String key = rs.getString("table_name") + "." + rs.getString("column_name");

                if ("text".equals(rs.getString("data_type"))) {
                    TEXT_COLUMNS.add(key);
                } else {
                    DB_LENGTHS.put(key, rs.getInt("character_maximum_length"));
                }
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

            if (TEXT_COLUMNS.contains(key)) {
                continue;
            }

            if (dbLength == null) {
                problems.add(key + " (entity " + info.filename() + ") is not a column in the database");
            } else if (info.length() == null) {
                problems.add(key + " has no @Column in " + info.filename()
                                 + ", so 255 is assumed, but the database column is " + dbLength);
            } else if (!info.length().equals(dbLength)) {
                problems.add(key + " declares length " + info.length()
                                 + " in " + info.filename() + " but the database column is " + dbLength);
            }
        }

        assertThat(problems)
            .as("Entity @Column lengths that do not match the database schema")
            .isEmpty();
    }

    @Test
    @DisplayName("Match case field @CCD max to field-lengths.json and the database column")
    void caseFieldMaxLengthsMatchDatabaseColumns() throws IOException {
        Map<String, FieldLength> lengthsFile = readLengthsFile();
        Map<String, Integer> ccdMaxLengths = CaseFieldLengthDetector.extract(PTCase.class);
        List<String> problems = new ArrayList<>();

        for (Map.Entry<String, Integer> field : ccdMaxLengths.entrySet()) {
            String path = field.getKey();
            Integer max = field.getValue();
            FieldLength entry = lengthsFile.get(path);

            if (NOT_SAVED.contains(path)) {
                continue;
            }

            if (entry == null) {
                problems.add(path + " is not in field-lengths.json");
                continue;
            }

            if (max == null) {
                problems.add(path + " has no @CCD max, field-lengths.json gives " + entry.max());
            } else if (max != entry.max()) {
                problems.add(path + " has @CCD max " + max + " but field-lengths.json gives " + entry.max());
            }

            Integer dbLength = DB_LENGTHS.get(entry.column());
            if (dbLength == null) {
                problems.add(path + " is saved to " + entry.column() + ", which is not a column in the database");
            } else if (dbLength != entry.max()) {
                problems.add(path + " has max " + entry.max() + " in field-lengths.json but "
                                 + entry.column() + " is " + dbLength);
            }
        }

        for (String path : lengthsFile.keySet()) {
            if (!ccdMaxLengths.containsKey(path) || NOT_SAVED.contains(path)) {
                problems.add(path + " is in field-lengths.json but is not a saved String field on PTCase");
            }
        }

        assertThat(problems)
            .as("Case fields whose max does not match field-lengths.json or the database schema")
            .isEmpty();
    }

    private static Map<String, FieldLength> readLengthsFile() throws IOException {
        try (InputStream lengthsFile = ColumnLengthSchemaCheckTest.class.getResourceAsStream(LENGTHS_FILE)) {
            assertThat(lengthsFile).as(LENGTHS_FILE + " on the test classpath").isNotNull();
            return new ObjectMapper().readValue(lengthsFile, new TypeReference<Map<String, FieldLength>>() {
            });
        }
    }
}
