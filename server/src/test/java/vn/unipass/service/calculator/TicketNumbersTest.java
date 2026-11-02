package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** UNI-30 TEST.md U3 and U4: the readable order and ticket numbers. No Spring, no database. */
class TicketNumbersTest {

    private static final YearMonth OCTOBER_2026 = YearMonth.of(2026, 10);

    @ParameterizedTest(name = "U3 counter {0} gives {1}")
    @CsvSource({"1, TO-202610-000001", "123, TO-202610-000123", "1234567, TO-202610-1234567"})
    @DisplayName("UNI-30 U3 an order number is TO-YYYYMM and a counter of at least 6 digits, never cut (06 §3)")
    void u3_orderNo(long sequence, String expected) {
        assertThat(TicketNumbers.orderNo(OCTOBER_2026, sequence)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "U4 counter {0} gives {1}")
    @CsvSource({"1, TK-202610-0000001", "12345678, TK-202610-12345678"})
    @DisplayName("UNI-30 U4 a ticket number is TK-YYYYMM and a counter of at least 7 digits, never cut (Q6)")
    void u4_ticketNo(long sequence, String expected) {
        assertThat(TicketNumbers.ticketNo(OCTOBER_2026, sequence)).isEqualTo(expected);
    }
}
