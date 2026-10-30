package vn.unipass.dto.request.ticket;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** UNI-30 TEST.md U6: the limits of an order request (Q5), checked with Jakarta Validation and no Spring. */
class CreateTicketOrderRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
    private static final UUID ACCOUNT = UUID.fromString("00000000-0000-7000-8000-000000000001");

    private static TicketOrderLineRequest line(String productCode, Integer quantity) {
        return TicketOrderLineRequest.builder().productCode(productCode).quantity(quantity).build();
    }

    private static CreateTicketOrderRequest request(TicketOrderLineRequest... lines) {
        return CreateTicketOrderRequest.builder().transitAccountId(ACCOUNT).lines(List.of(lines)).build();
    }

    @Test
    @DisplayName("UNI-30 U6a one line of one ticket, and three lines of three different products, are valid (Q5)")
    void u6a_withinLimits() {
        assertThat(VALIDATOR.validate(request(line("MULTI_DAY", 1)))).isEmpty();
        assertThat(VALIDATOR.validate(request(line("MULTI_DAY", 1), line("MULTI_WEEK", 1), line("MULTI_MONTH", 1)))).isEmpty();
    }

    @ParameterizedTest(name = "U6b {0}")
    @MethodSource("outsideLimits")
    @DisplayName("UNI-30 U6b more than one ticket per line, more than 3 lines, a repeated product, no line, quantity 0 or no product code is invalid (Q5)")
    void u6b_outsideLimits(String name, CreateTicketOrderRequest request) {
        assertThat(VALIDATOR.validate(request)).isNotEmpty();
    }

    static Stream<Arguments> outsideLimits() {
        return Stream.of(
                Arguments.of("quantity 2", request(line("MULTI_DAY", 2))),
                Arguments.of("four lines", request(line("MULTI_DAY", 1), line("MULTI_WEEK", 1), line("MULTI_MONTH", 1), line("OTHER", 1))),
                Arguments.of("one product twice", request(line("MULTI_DAY", 1), line("MULTI_DAY", 1))),
                Arguments.of("no lines", request()),
                Arguments.of("quantity 0", request(line("MULTI_DAY", 0))),
                Arguments.of("blank product code", request(line("  ", 1))));
    }
}
