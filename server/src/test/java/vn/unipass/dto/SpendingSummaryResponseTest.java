package vn.unipass.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse;

/** UNI-89 TEST.md U11: money in the statistics is an integer in VND and distance an integer in metres, never a float (CLAUDE.md, locked rules). */
class SpendingSummaryResponseTest {

    private static final List<Class<?>> FLOATS = List.of(float.class, double.class, Float.class, Double.class, java.math.BigDecimal.class);

    @Test
    @DisplayName("UNI-89 U11 no field of the spending response, nor of its parts, is a floating point number")
    void noFloatingPointField() {
        List<Class<?>> classes = List.of(SpendingSummaryResponse.class, SpendingSummaryResponse.Totals.class,
                SpendingSummaryResponse.Bucket.class, SpendingSummaryResponse.RouteLine.class);

        List<Class<?>> fieldTypes = classes.stream()
                .flatMap(type -> Arrays.stream(type.getDeclaredFields()))
                .filter(field -> !Modifier.isStatic(field.getModifiers()))
                .<Class<?>>map(Field::getType)
                .toList();

        assertThat(fieldTypes).isNotEmpty().doesNotContainAnyElementsOf(FLOATS);
    }
}
