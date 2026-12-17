package vn.unipass.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.UserType;

/** Debug lines keep member names and hide secrets. */
class DebugFieldFormatTest {

    @Test
    @DisplayName("an insert lists each column name with its value, and a password column is hidden")
    void insertColumnsAndSecret() {
        String line = DebugFieldFormat.sqlLine(
                "insert into tblTapEvent (BusinessDate, DeviceId, FullName) values (?, ?, ?)",
                new Object[] {"2026-11-10", 7, "Nguyễn An"},
                15L);

        assertThat(line).contains("INSERT tblTapEvent");
        assertThat(line).contains("BusinessDate=2026-11-10");
        assertThat(line).contains("DeviceId=7");
        assertThat(line).contains("FullName=Nguyễn An");
        assertThat(line).contains("kết quả=15");

        String hidden = DebugFieldFormat.sqlLine(
                "update tblUserAccount set PasswordHash = ? where UserAccountId = ?",
                new Object[] {"$2a$hash", "user-1"},
                "số dòng=1");
        assertThat(hidden).contains("PasswordHash=<đã ẩn>");
        assertThat(hidden).doesNotContain("$2a$hash");
        assertThat(hidden).contains("UserAccountId=user-1");
        assertThat(DebugFieldFormat.value("tapInId", 21L)).isEqualTo("21");
        assertThat(DebugFieldFormat.value("userType", UserType.STAFF)).isEqualTo("STAFF");
        assertThat(DebugFieldFormat.value("row", new RowWithStatus())).contains("status=ACTIVE");
        assertThat(DebugFieldFormat.value("tapIn", 4L)).isEqualTo("4");
        assertThat(DebugFieldFormat.value("fullName", "Nguyễn An")).isEqualTo("Nguyễn An");
        assertThat(DebugFieldFormat.value("tokenLast4", "8391")).isEqualTo("8391");
        assertThat(DebugFieldFormat.value("passwordChangedAt", "2026-11-10")).isEqualTo("2026-11-10");
        assertThat(DebugFieldFormat.value("mustChangePassword", false)).isEqualTo("false");
        assertThat(DebugFieldFormat.value("pinSetAt", "2026-11-10")).isEqualTo("2026-11-10");
        assertThat(DebugFieldFormat.value("pinHash", "abc")).isEqualTo("<đã ẩn>");
        assertThat(DebugFieldFormat.value("currentPin", "123456")).isEqualTo("<đã ẩn>");
        assertThat(DebugFieldFormat.value("tokenHash", "abc")).isEqualTo("<đã ẩn>");
        assertThat(DebugFieldFormat.value("otpHash", "abc")).isEqualTo("<đã ẩn>");
        assertThat(DebugFieldFormat.value("row", new SampleRow("Nguyễn An", "hash"))).contains("fullName=Nguyễn An");
        assertThat(DebugFieldFormat.value("row", new SampleRow("Nguyễn An", "hash"))).contains("passwordHash=<đã ẩn>");
    }

    /** A DTO with private fields and no toString, same shape as a dashboard row. */
    private static final class SampleRow {
        @SuppressWarnings("unused")
        private final String fullName;
        @SuppressWarnings("unused")
        private final String passwordHash;

        private SampleRow(String fullName, String passwordHash) {
            this.fullName = fullName;
            this.passwordHash = passwordHash;
        }
    }

    private enum RowStatus { ACTIVE }

    /** A row whose field is an enum, the same shape as userType on an account. */
    private static final class RowWithStatus {
        @SuppressWarnings("unused")
        private final RowStatus status = RowStatus.ACTIVE;
    }

    @Test
    @DisplayName("a balance update names the amount column even when the SQL adds to the old value")
    void balanceUpdateNamesTheColumn() {
        String line = DebugFieldFormat.sqlLine(
                "update tblAccountBalance set BalanceVnd = BalanceVnd + ?, UpdatedAt = ? where TransitAccountId = ?",
                new Object[] {50000L, "2026-11-10T10:00:00+07:00", "account-1"},
                java.util.List.of(150000L));

        assertThat(line).contains("UPDATE tblAccountBalance");
        assertThat(line).contains("BalanceVnd=50000");
        assertThat(line).contains("TransitAccountId=account-1");
        assertThat(line).contains("150000");
    }
}
