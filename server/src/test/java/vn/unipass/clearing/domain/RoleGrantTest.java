package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.RoleScopeType;

/** Unit behavior U16 of .vibe/UNI-13/TEST.md (UP-IAM-09: ValidFrom ≤ now, ValidTo empty or after now). */
class RoleGrantTest {

    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");
    private static final RoleDefinition APPROVER = new RoleDefinition((short) 6, "CLEARING_APPROVER",
            RoleScopeType.GLOBAL, DataScope.ALL, Set.of("SETTLEMENT:APPROVE"));

    @ParameterizedTest(name = "{0}: effective = {3}")
    @CsvSource({
        "starts-now-open,           0,      ,      true",
        "starts-in-1s,              1,      ,      false",
        "ended-at-now,         -86400,     0,      false",
        "ends-in-1s,           -86400,     1,      true"
    })
    @DisplayName("U16 a grant counts only inside its validity window")
    void u16_grantCountsInsideWindow(String partition, long fromOffsetSeconds, Long toOffsetSeconds, boolean expected) {
        Instant validTo = toOffsetSeconds == null ? null : T0.plus(Duration.ofSeconds(toOffsetSeconds));
        RoleGrant grant = new RoleGrant(APPROVER, null, T0.plus(Duration.ofSeconds(fromOffsetSeconds)), validTo);

        assertThat(grant.isEffectiveAt(T0)).isEqualTo(expected); // UP-IAM-09
    }
}
