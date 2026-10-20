package vn.unipass.clearing.adapter.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** Unit behavior U29 of .vibe/UNI-13/TEST.md (B47: only the two address indexes count, in any letter case). */
class UniqueViolationsTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "ux_tblmfafactor_verifieddestination, true",
        "UX_tblUserAccount_LoginIdentifier, true",
        "fk_x, false"
    })
    @DisplayName("U29 the constraint name decides, case-insensitively")
    void u29_constraintNameDecides(String constraint, boolean expected) {
        DataIntegrityViolationException failure = new DataIntegrityViolationException("could not execute statement",
                new ConstraintViolationException("duplicate key", new SQLException("duplicate key", "23505"), constraint));

        assertThat(UniqueViolations.isAddressTaken(failure)).isEqualTo(expected); // B47
    }

    @Test
    @DisplayName("U29 no Hibernate constraint violation in the cause chain: false")
    void u29_noHibernateCause() {
        assertThat(UniqueViolations.isAddressTaken(
                new DataIntegrityViolationException("x", new SQLException("x", "23505")))).isFalse();
    }
}
