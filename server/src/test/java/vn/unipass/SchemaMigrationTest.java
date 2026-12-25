package vn.unipass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SchemaMigrationTest {

    private static final String TEST_DATABASE = "unipass_schema_test";
    // SYSTEM account seeded by V17 (docs/database/01-iam-rbac.md §3).
    private static final String SYSTEM_ID = "00000000-0000-7000-8000-000000000001";

    private static String adminUrl;
    private static String testUrl;
    private static String user;
    private static String password;
    private static UUID actorId;

    @BeforeAll
    static void migrateEmptyDatabase() throws SQLException {
        String host = env("POSTGRES_HOST", "localhost");
        String port = env("POSTGRES_PORT", "5432");
        user = env("POSTGRES_USER", "unipass");
        password = System.getenv("POSTGRES_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("POSTGRES_PASSWORD is required");
        }
        adminUrl = "jdbc:postgresql://" + host + ":" + port + "/postgres";
        testUrl = "jdbc:postgresql://" + host + ":" + port + "/" + TEST_DATABASE;
        actorId = UUID.randomUUID();

        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + TEST_DATABASE + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + TEST_DATABASE);
        }

        Flyway flyway = newFlyway();
        flyway.migrate();
        // UNI-23 TEST T1: every migration applied on an empty database (SPECS §1.1, §1.11); V19 added by UNI-30 (Q6),
        // V20 by UNI-64 (TEST T1, Q1), V21 by UNI-37 (tblAiModelRegistry), V22 route_operator (UNI-59),
        // V23–V25 by UNI-100, V26 clearing_process_sync (UNI-73), V27 to V47 by later tasks, V48 DeletedAt and audit columns last (UNI-90), V49 concession refund and V50 Vietnamese entitlement names (UNI-90), V51 AI model permissions (UNI-91 Q41), V52 journey dataset (UNI-91) and V52.1 UniPass Guard (UNI-97, renamed from V52 when merging develop), V53 passenger consent, V54 UniPass Guard by transport mode, V55 route mode FK, V56 drop the concession refund (UNI-90), V57 short balance notice, V58 evidence review status (UNI-97 Q128), V51 AI model permissions (UNI-91 Q41), V52 UniPass Guard (UNI-97), V53 passenger consent, V54 UniPass Guard by transport mode (UNI-97 Q53, Q68), V55 route mode FK, V56 drop the concession refund (UNI-90), V57 short balance notice (UNI-97), V58 evidence review status and note per file (UNI-97 SPECS §4.18 Q128), V59 free-ticket and Ring 1 subsidy tables (UNI-99; was V57 before the merge with the UNI-97 branch).
        // V60 and V61 grant dashboard access to finance staff and system administrators.
        // V62 adds operator managers. V63 limits them to the dashboard and fraud alerts.
        assertEquals("63", flyway.info().current().getVersion().getVersion());
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            insertActor(connection);
        }
    }

    @AfterAll
    static void dropTestDatabase() throws SQLException {
        if (adminUrl == null) {
            return;
        }
        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + TEST_DATABASE + " WITH (FORCE)");
        }
    }

    @Test
    @DisplayName("V48 UNI-90: every table has DeletedAt, and CreatedBy and UpdatedBy are the last two columns of a table that has them")
    void deletedAtOnEveryTableAndAuditColumnsLast() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement();
                java.sql.ResultSet tables = statement.executeQuery("SELECT tablename FROM pg_tables WHERE schemaname = 'public' "
                        + "AND tablename <> 'flyway_schema_history' ORDER BY tablename")) {
            List<String> names = new ArrayList<>();
            while (tables.next()) {
                names.add(tables.getString(1));
            }
            assertFalse(names.isEmpty());
            for (String table : names) {
                List<String> columns = new ArrayList<>();
                try (Statement inner = connection.createStatement();
                        java.sql.ResultSet rs = inner.executeQuery("SELECT column_name FROM information_schema.columns "
                                + "WHERE table_schema = 'public' AND table_name = '" + table + "' ORDER BY ordinal_position")) {
                    while (rs.next()) {
                        columns.add(rs.getString(1));
                    }
                }
                assertTrue(columns.contains("deletedat"), table + " has no DeletedAt");
                if (columns.contains("createdby")) {
                    int size = columns.size();
                    assertEquals("createdby", columns.get(size - 2), table + ": CreatedBy is not second to last");
                    assertEquals("updatedby", columns.get(size - 1), table + ": UpdatedBy is not last");
                    assertEquals("deletedat", columns.get(size - 3), table + ": DeletedAt is not just before CreatedBy");
                }
            }
        }
    }

    @Test
    @DisplayName("V56 UNI-90: the refund bill tables, the counter and the two refund columns of tblPassengerTicket are gone")
    void concessionRefundObjectsAreDropped() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement();
                java.sql.ResultSet rs = statement.executeQuery("SELECT "
                        + "(SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' "
                        + "AND table_name IN ('tblconcessionrefundreceipt', 'tblconcessionrefundline')) "
                        + "+ (SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'tblpassengerticket' "
                        + "AND column_name IN ('refundedvnd', 'refundeffectivefrom')) "
                        + "+ (SELECT count(*) FROM pg_class WHERE relkind = 'S' AND relname = 'seq_concessionrefundreceiptno') "
                        + "+ (SELECT count(*) FROM tblNotificationTemplate WHERE TemplateCode = 'TICKET_CONCESSION_REFUND')")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1));
        }
    }

    @Test
    @DisplayName("V48 UNI-90: the SYSTEM account row keeps its audit values and is not marked deleted")
    void systemAccountKeepsItsAuditValues() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement();
                java.sql.ResultSet rs = statement.executeQuery("SELECT CreatedBy, UpdatedBy, DeletedAt FROM tblUserAccount "
                        + "WHERE UserAccountId = '" + SYSTEM_ID + "'")) {
            assertTrue(rs.next());
            assertEquals(SYSTEM_ID, rs.getString(1));
            assertEquals(SYSTEM_ID, rs.getString(2));
            assertEquals(null, rs.getObject(3));
        }
    }

    @Test
    void raisingAnEarlierStopAboveTheNextStopIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            connection.setAutoCommit(false);
            long routeId = insertRoute(connection, "DIST_RAISE");
            long variantId = insertVariant(connection, routeId, (short) 1);
            long firstStopId = insertStop(connection, "DIST_RAISE_A");
            long secondStopId = insertStop(connection, "DIST_RAISE_B");
            insertVariantStop(connection, variantId, (short) 1, firstStopId, 0, false);
            insertVariantStop(connection, variantId, (short) 2, secondStopId, 100, true);
            connection.commit();

            SQLException failure = assertThrows(SQLException.class, () -> {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("UPDATE tblRouteVariantStop SET CumulativeDistanceM = 150 WHERE RouteVariantId = "
                            + variantId + " AND SeqNo = 1");
                }
            });
            assertTrue(failure.getMessage().contains("cumulative distance must not decrease"));
            connection.rollback();
        }
    }

    @Test
    void loweringALaterStopBelowThePreviousStopIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            connection.setAutoCommit(false);
            long routeId = insertRoute(connection, "DIST_LOWER");
            long variantId = insertVariant(connection, routeId, (short) 1);
            long firstStopId = insertStop(connection, "DIST_LOWER_A");
            long secondStopId = insertStop(connection, "DIST_LOWER_B");
            insertVariantStop(connection, variantId, (short) 1, firstStopId, 100, false);
            insertVariantStop(connection, variantId, (short) 2, secondStopId, 200, true);
            connection.commit();

            SQLException failure = assertThrows(SQLException.class, () -> {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("UPDATE tblRouteVariantStop SET CumulativeDistanceM = 50 WHERE RouteVariantId = "
                            + variantId + " AND SeqNo = 2");
                }
            });
            assertTrue(failure.getMessage().contains("cumulative distance must not decrease"));
            connection.rollback();
        }
    }

    @Test
    void applicationRoleCanReadTheLedgerAndCannotChangeIt() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute("SET ROLE unipass_app");
            assertFalse(privilege(statement, "TRUNCATE"));
            assertFalse(privilege(statement, "UPDATE"));
            assertFalse(privilege(statement, "DELETE"));
            assertTrue(privilege(statement, "SELECT"));
            assertTrue(privilege(statement, "INSERT"));
            assertFalse(superuser(statement));

            SQLException failure = assertThrows(SQLException.class,
                    () -> statement.execute("TRUNCATE TABLE tblLedgerEntry"));
            assertEquals("42501", failure.getSQLState());
        }
    }

    @Test
    @DisplayName("T1 V15–V17 create tblMfaFactor and the two session tables")
    void t1_loginTablesExist() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            assertTrue(tableExists(statement, "tblmfafactor"));
            assertTrue(tableExists(statement, "tblusersession"));
            assertTrue(tableExists(statement, "tblusersession_attributes"));
        }
    }

    private static final String SYSTEM = "'00000000-0000-7000-8000-000000000001'";

    private static String choiceInsert(String queryId, int candidateNo, String priority, int fare) {
        return "INSERT INTO tblJourneyChoiceRecord (DatasetId, QueryId, SearchedAt, Priority, HasPeriodTicket, WalletLow, CandidateNo, "
                + "InVehicleMin, WaitMin, WalkMin, Transfers, FareVnd, CreatedBy, UpdatedBy) VALUES ('real', '" + queryId + "', now(), '" + priority
                + "', false, false, " + candidateNo + ", 20, 5, 3, 0, " + fare + ", " + SYSTEM + ", " + SYSTEM + ")";
    }

    private static String versionInsert(String id, int no, String name, boolean active) {
        return "INSERT INTO tblJourneyModelVersion (VersionId, VersionNo, DisplayName, CardJson, ModelJson, TrainedAt, IsActive, CreatedBy, UpdatedBy) "
                + "VALUES ('" + id + "', " + no + ", '" + name + "', '{}', '{}', now(), " + active + ", " + SYSTEM + ", " + SYSTEM + ")";
    }

    @Test
    @DisplayName("T119 V52 UNI-91: the three journey tables exist and the dataset 'real' is seeded with source REAL")
    void journeyTablesExistAndRealDatasetIsSeeded() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            assertTrue(tableExists(statement, "tbljourneydataset"));
            assertTrue(tableExists(statement, "tbljourneychoicerecord"));
            assertTrue(tableExists(statement, "tbljourneymodelversion"));
            try (java.sql.ResultSet rs = statement.executeQuery("SELECT Source FROM tblJourneyDataset WHERE DatasetId = 'real'")) {
                assertTrue(rs.next());
                assertEquals("REAL", rs.getString(1));
            }
        }
    }

    @Test
    @DisplayName("V52 UNI-91: a candidate row needs a known priority, non-negative features and one row per (dataset, query, candidate)")
    void choiceRecordChecksHold() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute(choiceInsert("schema-q1", 1, "BALANCED", 5000));

            SQLException badPriority = assertThrows(SQLException.class, () -> statement.execute(choiceInsert("schema-q2", 1, "CHEAPEST", 5000)));
            SQLException negativeFare = assertThrows(SQLException.class, () -> statement.execute(choiceInsert("schema-q3", 1, "BALANCED", -1)));
            SQLException sameCandidate = assertThrows(SQLException.class, () -> statement.execute(choiceInsert("schema-q1", 1, "BALANCED", 6000)));

            assertEquals("23514", badPriority.getSQLState());
            assertEquals("23514", negativeFare.getSQLState());
            assertEquals("23505", sameCandidate.getSQLState());
            statement.execute("DELETE FROM tblJourneyChoiceRecord WHERE QueryId = 'schema-q1'");
        }
    }

    @Test
    @DisplayName("V52 UNI-91: a dataset source from the list, one active version, a version name unique ignoring case")
    void datasetAndVersionRulesHold() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            SQLException badSource = assertThrows(SQLException.class, () -> statement.execute(
                    "INSERT INTO tblJourneyDataset (DatasetId, DatasetName, Source, CreatedBy, UpdatedBy) VALUES ('ds-bad', 'Bad', 'GUESSED', "
                            + SYSTEM + ", " + SYSTEM + ")"));
            assertEquals("23514", badSource.getSQLState());

            statement.execute(versionInsert("v-schema-1", 9001, "Schema Version", true));
            SQLException secondActive = assertThrows(SQLException.class, () -> statement.execute(versionInsert("v-schema-2", 9002, "Other", true)));
            SQLException sameNameOtherCase = assertThrows(SQLException.class, () -> statement.execute(versionInsert("v-schema-3", 9003, "SCHEMA version", false)));
            assertEquals("23505", secondActive.getSQLState());
            assertEquals("23505", sameNameOtherCase.getSQLState());
            statement.execute("DELETE FROM tblJourneyModelVersion WHERE VersionId = 'v-schema-1'");
        }
    }

    @Test
    @DisplayName("T2 one email, one account across user types, case-insensitive (UP-IAM-26 v0.5, Q80)")
    void t2_emailIsUniqueAcrossTheSystem() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute(accountInsert(UUID.randomUUID(), "PASSENGER", "t2-ab@x.com"));

            SQLException samePassenger = assertThrows(SQLException.class,
                    () -> statement.execute(accountInsert(UUID.randomUUID(), "PASSENGER", "T2-Ab@X.com")));
            SQLException sameStaff = assertThrows(SQLException.class,
                    () -> statement.execute(accountInsert(UUID.randomUUID(), "STAFF", "t2-ab@x.com")));

            assertEquals("23505", samePassenger.getSQLState());
            assertEquals("23505", sameStaff.getSQLState());
        }
    }

    @Test
    @DisplayName("T3 tblMfaFactor checks: hash needs purpose and expiry, purpose from the list (01 §4.5)")
    void t3_mfaFactorChecksRejectInconsistentOtp() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            UUID owner = UUID.randomUUID();
            statement.execute(accountInsert(owner, "PASSENGER", "t3-" + owner + "@x.com"));

            SQLException noPurpose = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "now() + interval '3 minutes'", "null")));
            SQLException unknownPurpose = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "now() + interval '3 minutes'", "'FOO'")));
            SQLException noExpiry = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "null", "'LOGIN'")));

            assertEquals("23514", noPurpose.getSQLState());
            assertEquals("23514", unknownPurpose.getSQLState());
            assertEquals("23514", noExpiry.getSQLState());
        }
    }

    @Test
    @DisplayName("T4 one EMAIL_OTP factor per account (01 §4.5)")
    void t4_secondEmailFactorIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            UUID owner = UUID.randomUUID();
            statement.execute(accountInsert(owner, "PASSENGER", "t4-" + owner + "@x.com"));
            statement.execute(factorInsert(owner, "null", "null", "null"));

            SQLException second = assertThrows(SQLException.class,
                    () -> statement.execute(factorInsert(owner, "null", "null", "null")));

            assertEquals("23505", second.getSQLState());
        }
    }

    @Test
    @DisplayName("T5 tblPassenger accepts VerificationLevel EMAIL_OTP (03 §4.1, Q41)")
    void t5_passengerAcceptsEmailOtpLevel() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            int rows = statement.executeUpdate("INSERT INTO tblPassenger (PassengerId, FullName, VerificationLevel, Status, "
                    + "PreferredLanguage, CreatedBy, UpdatedBy) VALUES ('" + UUID.randomUUID() + "', 'T5', 'EMAIL_OTP', "
                    + "'ACTIVE', 'vi', '" + actorId + "', '" + actorId + "')");

            assertEquals(1, rows);
        }
    }

    @Test
    @DisplayName("UNI-23 T2 three multimodal products with coverage MULTIMODAL and validity 1, 7, 30 days (SPECS §1.7)")
    void uni23T2_threeMultimodalProducts() throws SQLException {
        assertEquals(List.of("MULTI_DAY|MULTIMODAL|1", "MULTI_WEEK|MULTIMODAL|7", "MULTI_MONTH|MULTIMODAL|30"),
                query("SELECT ProductCode, CoverageScope, ValidityDays FROM tblTicketProduct ORDER BY ValidityDays"));
    }

    @Test
    @DisplayName("UNI-23 T3 product columns follow 04 §4.4; only the month pass allows the priority price (SPECS §1.7)")
    void uni23T3_productColumns() throws SQLException {
        assertEquals(List.of(
                "MULTI_DAY|TIME_PASS|DAY|1|ON_FIRST_USE|false|true|false|PRORATA_DTI|true",
                "MULTI_WEEK|TIME_PASS|WEEK|1|ON_FIRST_USE|false|true|false|PRORATA_DTI|true",
                "MULTI_MONTH|TIME_PASS|MONTH|1|ON_FIRST_USE|false|true|true|PRORATA_DTI|true"),
                query("SELECT ProductCode, ProductGroup, DurationUnit, DurationValue, ActivationPolicy, RequiresScopeRoute, "
                        + "RequiresIdentifiedHolder, AllowsPriorityPrice, AllocationMethod, IsActive "
                        + "FROM tblTicketProduct ORDER BY ValidityDays"));
    }

    @Test
    @DisplayName("UNI-23 T4 four ticket prices: day 50,000, week 200,000, month 500,000 standard and 250,000 priority (SPECS §1.8)")
    void uni23T4_fourTicketPrices() throws SQLException {
        assertEquals(List.of("MULTI_DAY|STANDARD|50000", "MULTI_WEEK|STANDARD|200000", "MULTI_MONTH|PRIORITY|250000",
                "MULTI_MONTH|STANDARD|500000"),
                query("SELECT p.ProductCode, t.RiderClass, t.PriceVnd FROM tblTicketPrice t "
                        + "JOIN tblTicketProduct p ON p.TicketProductId = t.TicketProductId ORDER BY t.PriceVnd"));
    }

    @Test
    @DisplayName("UNI-23 T5 a priority price exists exactly for the product that allows it (04 §4.5)")
    void uni23T5_priorityPriceOnlyForTheMonthPass() throws SQLException {
        assertEquals(List.of("MULTI_DAY|false|0", "MULTI_WEEK|false|0", "MULTI_MONTH|true|1"),
                query("SELECT p.ProductCode, p.AllowsPriorityPrice, count(t.TicketPriceId) FILTER (WHERE t.RiderClass = 'PRIORITY') "
                        + "FROM tblTicketProduct p LEFT JOIN tblTicketPrice t ON t.TicketProductId = p.TicketProductId "
                        + "GROUP BY p.ProductCode, p.AllowsPriorityPrice, p.ValidityDays ORDER BY p.ValidityDays"));
    }

    @Test
    @DisplayName("UNI-23 T6 four fare rules: bus 3,000 + 450 per km, metro 8,000 + 850 per km (SPECS §1.5)")
    void uni23T6_fourFareRules() throws SQLException {
        assertEquals(List.of(
                "BUS_CASH_2025|BUS|CASH|3000|450",
                "BUS_ELECTRONIC_2025|BUS|ELECTRONIC|3000|450",
                "METRO_CASH_2025|METRO|CASH|8000|850",
                "METRO_ELECTRONIC_2025|METRO|ELECTRONIC|8000|850"),
                query("SELECT r.FareRuleCode, m.ModeCode, r.PaymentClass, r.BaseFareVnd, r.PerKmVnd FROM tblFareRule r "
                        + "JOIN tblTransportMode m ON m.ModeId = r.ModeId ORDER BY r.FareRuleCode"));
    }

    @Test
    @DisplayName("UNI-23 T7 distance basis and rounding per payment class (SPECS §1.6)")
    void uni23T7_distanceBasisAndRounding() throws SQLException {
        assertEquals(List.of(
                "BUS_CASH_2025|BOARD_TO_TERMINAL|CEIL|1000",
                "BUS_ELECTRONIC_2025|BOARD_TO_ALIGHT|NONE|1",
                "METRO_CASH_2025|BOARD_TO_ALIGHT|CEIL|1000",
                "METRO_ELECTRONIC_2025|BOARD_TO_ALIGHT|NONE|1"),
                query("SELECT FareRuleCode, DistanceBasis, RoundingMode, RoundingUnitVnd FROM tblFareRule ORDER BY FareRuleCode"));
    }

    @Test
    @DisplayName("UNI-23 T8 fare rules are ACTIVE and every rule and price is open-ended from 2025-06-27 (SPECS §1.5, §1.9)")
    void uni23T8_statusAndValidity() throws SQLException {
        assertEquals(List.of("ACTIVE|[2025-06-27,)"), query("SELECT DISTINCT Status, ValidDuring FROM tblFareRule"));
        assertEquals(List.of("[2025-06-27,)"), query("SELECT DISTINCT ValidDuring FROM tblTicketPrice"));
    }

    @Test
    @DisplayName("UNI-23 T9 two OFFICIAL legal documents, 3316 and 3553 (SPECS §1.3)")
    void uni23T9_twoLegalDocuments() throws SQLException {
        assertEquals(List.of(
                "3316/QĐ-UBND|2025-06-27|OFFICIAL|UBND Thành phố Hà Nội",
                "3553/QĐ-UBND|2025-06-30|OFFICIAL|UBND Thành phố Hà Nội"),
                query("SELECT DocumentNo, SignedDate, DocumentStatus, IssuingBody FROM tblLegalDocument ORDER BY SignedDate"));
        assertEquals(List.of("QD_VE_LIEN_THONG_2025"),
                query("SELECT DocumentCode FROM tblLegalDocument WHERE DocumentNo = '3316/QĐ-UBND'"));
    }

    @Test
    @DisplayName("UNI-23 T10 every fare rule and every price points to QĐ 3316, none to QĐ 3553 (SPECS §1.9, Q6)")
    void uni23T10_everythingPointsToDecision3316() throws SQLException {
        assertEquals(List.of("3316/QĐ-UBND"),
                query("SELECT d.DocumentNo FROM tblFareRule r JOIN tblLegalDocument d ON d.LegalDocumentId = r.LegalDocumentId "
                        + "UNION SELECT d.DocumentNo FROM tblTicketPrice t JOIN tblLegalDocument d ON d.LegalDocumentId = t.LegalDocumentId"));
    }

    @Test
    @DisplayName("UNI-23 T11 transport modes BUS = 1 and METRO = 2 (SPECS §1.4, Q3, Q8)")
    void uni23T11_transportModes() throws SQLException {
        assertEquals(List.of("1|BUS|Xe buýt", "2|METRO|Đường sắt đô thị"),
                query("SELECT ModeId, ModeCode, ModeName FROM tblTransportMode ORDER BY ModeId"));
    }

    @Test
    @DisplayName("UNI-23 T12 unknown mode or unknown legal document is rejected by a foreign key (SPECS §1.3, §1.4)")
    void uni23T12_foreignKeysRejectUnknownParents() throws SQLException {
        String unknownMode = fareRuleInsert("T12_MODE", "99", "(SELECT LegalDocumentId FROM tblLegalDocument LIMIT 1)");
        String unknownDocument = fareRuleInsert("T12_DOC", "1", "999999");
        String unknownPriceDocument = "INSERT INTO tblTicketPrice (TicketProductId, RiderClass, PriceVnd, ValidDuring, "
                + "LegalDocumentId, CreatedBy, UpdatedBy) VALUES ((SELECT TicketProductId FROM tblTicketProduct LIMIT 1), "
                + "'STANDARD', 1, daterange(date '2020-01-01', date '2020-02-01'), 999999, '" + SYSTEM_ID + "', '" + SYSTEM_ID + "')";

        assertEquals("23503", failureState(unknownMode));
        assertEquals("23503", failureState(unknownDocument));
        assertEquals("23503", failureState(unknownPriceDocument));
    }

    @Test
    @DisplayName("UNI-23 T13 a mode or a legal document that is still used cannot be deleted (04 §5, ON DELETE RESTRICT)")
    void uni23T13_usedParentsCannotBeDeleted() throws SQLException {
        assertEquals("23503", failureState("DELETE FROM tblTransportMode WHERE ModeCode = 'BUS'"));
        assertEquals("23503", failureState("DELETE FROM tblLegalDocument WHERE DocumentNo = '3316/QĐ-UBND'"));
    }

    @Test
    @DisplayName("UNI-23 T14 all 15 seeded rows are created and updated by SYSTEM (SPECS §1.10)")
    void uni23T14_seedRowsBelongToSystem() throws SQLException {
        String allRows = "SELECT CreatedBy, UpdatedBy FROM tblLegalDocument UNION ALL SELECT CreatedBy, UpdatedBy FROM tblTransportMode "
                + "UNION ALL SELECT CreatedBy, UpdatedBy FROM tblFareRule UNION ALL SELECT CreatedBy, UpdatedBy FROM tblTicketProduct "
                + "UNION ALL SELECT CreatedBy, UpdatedBy FROM tblTicketPrice";

        assertEquals(List.of("15"), query("SELECT count(*) FROM (" + allRows + ") x"));
        assertEquals(List.of("15"), query("SELECT count(*) FROM (" + allRows + ") x WHERE CreatedBy = '" + SYSTEM_ID
                + "' AND UpdatedBy = '" + SYSTEM_ID + "'"));
    }

    @Test
    @DisplayName("UNI-23 T15 each new foreign key has an index (unipass-backend)")
    void uni23T15_foreignKeysHaveIndexes() throws SQLException {
        assertEquals(List.of("ix_tblfarerule_legaldocument", "ix_tblfarerule_mode", "ix_tblticketprice_legaldocument"),
                query("SELECT indexname FROM pg_indexes WHERE indexname IN ('ix_tblfarerule_mode', "
                        + "'ix_tblfarerule_legaldocument', 'ix_tblticketprice_legaldocument') ORDER BY indexname"));
    }

    @Test
    @DisplayName("UNI-23 T16 a second migrate applies nothing and the seed keeps its row counts (task: migration runs clean)")
    void uni23T16_secondMigrateIsANoOp() throws SQLException {
        assertEquals(0, newFlyway().migrate().migrationsExecuted);
        assertEquals(List.of("2|2|4|3|4"),
                query("SELECT (SELECT count(*) FROM tblLegalDocument), (SELECT count(*) FROM tblTransportMode), "
                        + "(SELECT count(*) FROM tblFareRule), (SELECT count(*) FROM tblTicketProduct), "
                        + "(SELECT count(*) FROM tblTicketPrice)"));
    }

    @Test
    @DisplayName("UNI-97 T-FK1 a route with an unknown mode is rejected by FK_tblRoute_Mode (SPECS §4.14 Q93, 02 §5)")
    void uni97TFk1_routeWithUnknownModeIsRejected() throws SQLException {
        assertEquals("23503", failureState(routeInsert("FK1_UNKNOWN_MODE", "99")));
    }

    @Test
    @DisplayName("UNI-97 T-FK2 routes of mode 1 (BUS) and mode 2 (METRO) are accepted (SPECS §4.14 Q93)")
    void uni97TFk2_routesOfKnownModesAreAccepted() throws SQLException {
        assertEquals("NO_ERROR", failureState(routeInsert("FK2_BUS", "1")));
        assertEquals("NO_ERROR", failureState(routeInsert("FK2_METRO", "2")));
    }

    @Test
    @DisplayName("UNI-97 T-FK3 a mode used by a route cannot be deleted and the FK is ON DELETE RESTRICT (SPECS §4.14 Q93)")
    void uni97TFk3_usedModeCannotBeDeleted() throws SQLException {
        assertEquals("NO_ERROR", failureState(routeInsert("FK3_BUS", "1")));
        assertEquals("23503", failureState("DELETE FROM tblTransportMode WHERE ModeCode = 'BUS'"));
        assertEquals(List.of("tblroute|tbltransportmode|r"),
                query("SELECT conrelid::regclass || '|' || confrelid::regclass || '|' || confdeltype::text "
                        + "FROM pg_constraint WHERE conname = 'fk_tblroute_mode'"));
    }

    @Test
    @DisplayName("UNI-97 T-FK4 the FK column has index IX_tblRoute_Mode (SPECS §4.14 Q94)")
    void uni97TFk4_routeModeForeignKeyHasAnIndex() throws SQLException {
        assertEquals(List.of("ix_tblroute_mode"),
                query("SELECT indexname FROM pg_indexes WHERE indexname = 'ix_tblroute_mode'"));
    }

    @Test
    @DisplayName("UNI-23 T17 seed matches the locked figures in milli-VND: 8,595 and 18,625 metro, 3,450 bus (04 §4.2, UP-FARE-04)")
    void uni23T17_seedMatchesLockedFigures() throws SQLException {
        assertEquals(List.of("8595000|18625000"),
                query("SELECT BaseFareVnd * 1000 + 700 * PerKmVnd, BaseFareVnd * 1000 + 12500 * PerKmVnd "
                        + "FROM tblFareRule WHERE FareRuleCode = 'METRO_ELECTRONIC_2025'"));
        assertEquals(List.of("3450000"),
                query("SELECT BaseFareVnd * 1000 + 1000 * PerKmVnd FROM tblFareRule WHERE FareRuleCode = 'BUS_CASH_2025'"));
    }

    private static Flyway newFlyway() {
        return Flyway.configure()
                .dataSource(testUrl, user, password)
                .locations("classpath:db/migration")
                .cleanDisabled(true)
                .load();
    }

    private static List<String> query(String sql) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement();
                var results = statement.executeQuery(sql)) {
            int columns = results.getMetaData().getColumnCount();
            while (results.next()) {
                StringBuilder row = new StringBuilder();
                for (int column = 1; column <= columns; column++) {
                    row.append(column > 1 ? "|" : "").append(results.getObject(column));
                }
                rows.add(row.toString());
            }
        }
        return rows;
    }

    private static String failureState(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
            return "NO_ERROR";
        } catch (SQLException failure) {
            return failure.getSQLState();
        }
    }

    private static String routeInsert(String code, String modeId) {
        return "INSERT INTO tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                + "VALUES ('" + code + "', 'Schema test', " + modeId + ", 'BUS_CITY', true, DATE '2026-01-01', 'ACTIVE', '"
                + actorId + "', '" + actorId + "')";
    }

    private static String fareRuleInsert(String code, String modeId, String legalDocumentExpression) {
        return "INSERT INTO tblFareRule (FareRuleCode, ModeId, PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, RoundingMode, "
                + "RoundingUnitVnd, ValidDuring, LegalDocumentId, Status, CreatedBy, UpdatedBy) VALUES ('" + code + "', " + modeId
                + ", 'CASH', 1, 1, 'BOARD_TO_ALIGHT', 'NONE', 1, daterange(date '2020-01-01', date '2020-02-01'), "
                + legalDocumentExpression + ", 'DRAFT', '" + SYSTEM_ID + "', '" + SYSTEM_ID + "')";
    }

    private static boolean tableExists(Statement statement, String table) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = '" + table + "'")) {
            results.next();
            return results.getInt(1) == 1;
        }
    }

    private static String accountInsert(UUID id, String userType, String email) {
        return "INSERT INTO tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) VALUES ('"
                + id + "', '" + userType + "', '" + email + "', 'ACTIVE', '" + actorId + "', '" + actorId + "')";
    }

    private static String factorInsert(UUID owner, String hash, String expiresAt, String purpose) {
        return "INSERT INTO tblMfaFactor (MfaFactorId, UserAccountId, FactorType, OtpHash, OtpExpiresAt, OtpPurpose, "
                + "CreatedBy, UpdatedBy) VALUES ('" + UUID.randomUUID() + "', '" + owner + "', 'EMAIL_OTP', " + hash + ", "
                + expiresAt + ", " + purpose + ", '" + actorId + "', '" + actorId + "')";
    }

    private static boolean privilege(Statement statement, String privilege) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT has_table_privilege('unipass_app', 'tblledgerentry', '" + privilege + "')")) {
            results.next();
            return results.getBoolean(1);
        }
    }

    private static boolean superuser(Statement statement) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT rolsuper FROM pg_roles WHERE rolname = 'unipass_app'")) {
            results.next();
            return results.getBoolean(1);
        }
    }

    private static void insertActor(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("INSERT INTO tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) "
                    + "VALUES ('" + actorId + "', 'STAFF', 'schema-test-" + actorId + "', 'ACTIVE', '" + actorId + "', '"
                    + actorId + "')");
        }
    }

    private static long insertRoute(Connection connection, String code) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                                + "VALUES ('" + code + "', 'Schema test', 1, 'BUS_CITY', true, DATE '2026-01-01', 'ACTIVE', '"
                                + actorId + "', '" + actorId + "') RETURNING RouteId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static long insertVariant(Connection connection, long routeId, short Version) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblRouteVariant (RouteId, DirectionCode, Version, TotalDistanceM, ValidFrom, CreatedBy, UpdatedBy) "
                                + "VALUES (" + routeId + ", 'OUT', " + Version + ", 100, DATE '2026-01-01', '" + actorId
                                + "', '" + actorId + "') RETURNING RouteVariantId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static long insertStop(Connection connection, String code) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                                + "VALUES ('" + code + "', 'Schema test', 'BUS_STOP', 0, 0, 'OUTSIDE', 'ACTIVE', '"
                                + actorId + "', '" + actorId + "') RETURNING StopId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static void insertVariantStop(Connection connection, long variantId, short sequence, long stopId,
            int metres, boolean terminal) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(
                    "INSERT INTO tblRouteVariantStop (RouteVariantId, SeqNo, StopId, CumulativeDistanceM, IsTerminal, CreatedBy, UpdatedBy) "
                            + "VALUES (" + variantId + ", " + sequence + ", " + stopId + ", " + metres + ", " + terminal
                            + ", '" + actorId + "', '" + actorId + "')");
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
