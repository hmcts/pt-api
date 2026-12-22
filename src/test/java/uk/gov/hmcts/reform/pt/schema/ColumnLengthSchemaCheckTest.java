package uk.gov.hmcts.reform.pt.schema;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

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

    private static final Map<String, FieldLength> FIELD_LENGTHS = readLengthsFile();

    // Key is the case field's path from PTCase, value is its @CCD max, or null when it has none
    private static final Map<String, Integer> CCD_MAX_LENGTHS = CaseFieldLengthDetector.extract(PTCase.class);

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

    private static Stream<Arguments> entityColumns() throws ClassNotFoundException {
        return ColumnLengthDetector.extract(ENTITY_PACKAGE).stream()
            .map(info -> Arguments.of(info.table() + "." + info.column(), info));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entityColumns")
    @DisplayName("Match columns defined in entities have DB counterparts and check lengths")
    void entityLengthMatchesDatabaseColumn(String key, ColumnLengthDetector.ColumnInfo info) {
        assumeFalse(TEXT_COLUMNS.contains(key));

        Integer dbLength = DB_LENGTHS.get(key);

        assertThat(dbLength)
            .as("%s (entity %s) is not a column in the database", key, info.filename())
            .isNotNull();

        assertThat(info.length())
            .as("%s has no @Column in %s, so 255 is assumed, but the database column is %d",
                key, info.filename(), dbLength)
            .isNotNull();

        assertThat(info.length())
            .as("%s declares length %d in %s but the database column is %d",
                key, info.length(), info.filename(), dbLength)
            .isEqualTo(dbLength);
    }

    static Stream<Arguments> caseFields() {
        return CCD_MAX_LENGTHS.entrySet().stream()
            .filter(field -> !NOT_SAVED.contains(field.getKey()))
            .map(field -> Arguments.of(field.getKey(), field.getValue()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("caseFields")
    @DisplayName("Match case field @CCD max to field-lengths.json and the database column")
    void caseFieldMaxMatchesDatabaseColumn(String path, Integer max) {
        FieldLength entry = FIELD_LENGTHS.get(path);

        assertThat(entry)
            .as("%s is not in field-lengths.json", path)
            .isNotNull();

        assertThat(max)
            .as("%s has no @CCD max, field-lengths.json gives %d", path, entry.max())
            .isNotNull();

        assertThat(max)
            .as("%s has @CCD max %d but field-lengths.json gives %d", path, max, entry.max())
            .isEqualTo(entry.max());

        Integer dbLength = DB_LENGTHS.get(entry.column());

        assertThat(dbLength)
            .as("%s is saved to %s, which is not a column in the database", path, entry.column())
            .isNotNull();

        assertThat(dbLength)
            .as("%s has max %d in field-lengths.json but %s is %d",
                path, entry.max(), entry.column(), dbLength)
            .isEqualTo(entry.max());
    }

    static Stream<String> lengthsFileEntries() {
        return FIELD_LENGTHS.keySet().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lengthsFileEntries")
    @DisplayName("Every field-lengths.json entry is a saved String field on PTCase")
    void lengthsFileEntryIsASavedCaseField(String path) {
        assertThat(CCD_MAX_LENGTHS.containsKey(path) && !NOT_SAVED.contains(path))
            .as("%s is in field-lengths.json but is not a saved String field on PTCase", path)
            .isTrue();
    }

    private static Map<String, FieldLength> readLengthsFile() {
        try (InputStream lengthsFile = ColumnLengthSchemaCheckTest.class.getResourceAsStream(LENGTHS_FILE)) {
            Objects.requireNonNull(lengthsFile, LENGTHS_FILE + " is not on the test classpath");
            return new ObjectMapper().readValue(lengthsFile, new TypeReference<Map<String, FieldLength>>() {
            });
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + LENGTHS_FILE, e);
        }
    }
}
