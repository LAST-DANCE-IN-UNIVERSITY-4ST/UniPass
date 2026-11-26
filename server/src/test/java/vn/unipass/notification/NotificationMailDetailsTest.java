package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.NotificationMailDetails;

/** UNI-98 TEST.md U10: the detail lines of a settlement or statement mail (SPECS B9, Q13; money written as 7.000đ, UNI-81 Q11 (3)). */
class NotificationMailDetailsTest {

    @Test
    @DisplayName("U10 only real values become lines: blank and null are skipped, money is written as 7.000đ")
    void u10_onlyRealValuesBecomeLines() {
        Map<String, Object> merged = NotificationMailDetails.create().text("Mã kỳ", "CLR-1").text("Ghi chú", "").text("Lý do", null).text("Lý do 2", "   ")
                .money("Trợ giá", 7_000).into(Map.of("code", "X"));

        @SuppressWarnings("unchecked")
        List<Map<String, String>> lines = (List<Map<String, String>>) merged.get(NotificationMailDetails.PAYLOAD_KEY);
        assertThat(lines).containsExactly(Map.of("label", "Mã kỳ", "value", "CLR-1"), Map.of("label", "Trợ giá", "value", "7.000đ"));
    }

    @Test
    @DisplayName("U10 the payload given is not changed and the key mailDetails is added next to its own keys")
    void u10_originalPayloadIsNotChanged() {
        Map<String, Object> original = new LinkedHashMap<>(Map.of("code", "SETTLEMENT_APPROVED"));

        Map<String, Object> merged = NotificationMailDetails.create().text("Mã kỳ", "CLR-1").into(original);

        assertThat(original).containsOnlyKeys("code");
        assertThat(merged).containsKeys("code", "mailDetails");
    }
}
