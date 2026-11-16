package vn.unipass.fare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.enums.RiderClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.TicketPriceService;

/** UNI-25 TEST.md T1 to T16: the price of a time pass by product, rider class and day (srs-04 UP-FARE-05, srs-06 UP-SALE-03). */
class TicketPriceScenarioTest extends FareScenarioSupport {

    // Passenger P1 is confirmed by the fake Entitlement only on D0; passenger P2 never is.
    private static final UUID P1 = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final UUID P2 = UUID.fromString("00000000-0000-4000-8000-0000000000a2");
    private static final LocalDate NEXT_DAY = LocalDate.of(2026, 10, 28);
    // Marks the prices a test adds, so the reset can remove them.
    private static final long FIXTURE_PRICE = 999999L;

    @TestConfiguration
    static class FakeEntitlementConfig {

        // The stand-in for module Đo (03-giao-dien-module.md §3): confirms P1 on D0 only. @Primary because the real
        // EntitlementServiceImpl is a bean now, and the scenario needs a rider that is confirmed on D0 only.
        @Bean
        @org.springframework.context.annotation.Primary
        EntitlementService fakeEntitlementService() {
            return (passengerId, onDate) -> P1.equals(passengerId) && D0.equals(onDate);
        }
    }

    @Autowired
    private TicketPriceService ticketPriceService;

    // Puts the seeded prices and products back, so tests do not depend on each other.
    @BeforeEach
    void resetTicketPrices() {
        admin().update("delete from tblTicketPrice where PriceVnd = " + FIXTURE_PRICE);
        admin().update("update tblTicketPrice set ValidDuring = daterange(date '2025-06-27', null)");
        admin().update("update tblTicketProduct set IsActive = true");
    }

    private int ticketPriceId(String productCode, String riderClass) {
        return admin().queryForObject("select p.TicketPriceId from tblTicketPrice p join tblTicketProduct t "
                + "on t.TicketProductId = p.TicketProductId where t.ProductCode = ? and p.RiderClass = ?",
                Integer.class, productCode, riderClass);
    }

    // Ends the monthly STANDARD price on the day and adds a price of 999999 from that day (a price change, srs-04 UP-FARE-06).
    private void changeMonthlyStandardPriceFrom(LocalDate from) {
        admin().update("update tblTicketPrice set ValidDuring = daterange(date '2025-06-27', ?::date) "
                + "where RiderClass = 'STANDARD' and TicketProductId = "
                + "(select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH')", from.toString());
        admin().update("insert into tblTicketPrice (TicketProductId, RiderClass, PriceVnd, ValidDuring, LegalDocumentId, CreatedBy, UpdatedBy) "
                + "select t.TicketProductId, 'STANDARD', " + FIXTURE_PRICE + ", daterange(?::date, null), d.LegalDocumentId, ?::uuid, ?::uuid "
                + "from tblTicketProduct t cross join tblLegalDocument d "
                + "where t.ProductCode = 'MULTI_MONTH' and d.DocumentCode = 'QD_VE_LIEN_THONG_2025'",
                from.toString(), SYSTEM_ID.toString(), SYSTEM_ID.toString());
    }

    private static void assertError(ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(AppException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("UNI-25 T1 monthly pass, PRIORITY requested, confirmed passenger: 250,000 VND and the id of the PRIORITY price (UP-SALE-03)")
    void t1_monthlyPriorityPrice() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, RiderClass.PRIORITY, D0);

        assertThat(quote.getPriceVnd()).isEqualTo(250000L);
        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.PRIORITY);
        assertThat(quote.getTicketPriceId()).isEqualTo(ticketPriceId("MULTI_MONTH", "PRIORITY"));
    }

    @Test
    @DisplayName("UNI-25 T2 monthly pass, STANDARD requested by a confirmed passenger: 500,000 VND (Q1 c)")
    void t2_monthlyStandardRequested() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, RiderClass.STANDARD, D0);

        assertThat(quote.getPriceVnd()).isEqualTo(500000L);
        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.STANDARD);
    }

    @Test
    @DisplayName("UNI-25 T3 the standard monthly price is twice the priority price (UP-SALE-03, 50 percent)")
    void t3_priorityIsHalfOfStandard() {
        long priority = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, RiderClass.PRIORITY, D0).getPriceVnd();
        long standard = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, RiderClass.STANDARD, D0).getPriceVnd();

        assertThat(standard).isEqualTo(2 * priority);
    }

    @Test
    @DisplayName("UNI-25 T4 empty class, confirmed passenger: PRIORITY 250,000 VND (Q1 c)")
    void t4_autoPicksPriority() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, null, D0);

        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.PRIORITY);
        assertThat(quote.getPriceVnd()).isEqualTo(250000L);
    }

    @Test
    @DisplayName("UNI-25 T5 empty class, passenger not confirmed: STANDARD 500,000 VND (06 §6 mục 1)")
    void t5_autoFallsBackToStandard() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", P2, null, D0);

        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.STANDARD);
        assertThat(quote.getPriceVnd()).isEqualTo(500000L);
    }

    @Test
    @DisplayName("UNI-25 T6 empty class, no passenger: STANDARD 500,000 VND (D1)")
    void t6_noPassengerIsStandard() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", null, null, D0);

        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.STANDARD);
        assertThat(quote.getPriceVnd()).isEqualTo(500000L);
    }

    @Test
    @DisplayName("UNI-25 T19 PRIORITY requested with no passenger: PRIORITY_PRICE_NOT_ALLOWED (D1)")
    void t19_priorityRefusedWithoutPassenger() {
        assertError(() -> ticketPriceService.getTimePassPrice("MULTI_MONTH", null, RiderClass.PRIORITY, D0),
                ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }

    @Test
    @DisplayName("UNI-25 T7 PRIORITY requested by a passenger who is not confirmed: PRIORITY_PRICE_NOT_ALLOWED (Q1 c, Q6)")
    void t7_priorityRefusedWithoutEntitlement() {
        assertError(() -> ticketPriceService.getTimePassPrice("MULTI_MONTH", P2, RiderClass.PRIORITY, D0),
                ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }

    @ParameterizedTest(name = "UNI-25 T8 {0}: PRIORITY refused, the product has no priority price (04 §4.4)")
    @ValueSource(strings = {"MULTI_DAY", "MULTI_WEEK"})
    @DisplayName("UNI-25 T8 day and week passes refuse PRIORITY")
    void t8_priorityRefusedForDayAndWeek(String productCode) {
        assertError(() -> ticketPriceService.getTimePassPrice(productCode, P1, RiderClass.PRIORITY, D0),
                ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }

    @ParameterizedTest(name = "UNI-25 T9 {0}: empty class gives STANDARD {1} VND")
    @CsvSource({"MULTI_DAY,50000", "MULTI_WEEK,200000"})
    @DisplayName("UNI-25 T9 day and week passes give STANDARD even for a confirmed passenger")
    void t9_dayAndWeekAreStandard(String productCode, long expectedPrice) {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice(productCode, P1, null, D0);

        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.STANDARD);
        assertThat(quote.getPriceVnd()).isEqualTo(expectedPrice);
    }

    @ParameterizedTest(name = "UNI-25 T10 {0}: STANDARD {1} VND")
    @CsvSource({"MULTI_DAY,50000", "MULTI_WEEK,200000", "MULTI_MONTH,500000"})
    @DisplayName("UNI-25 T10 standard prices of the three products")
    void t10_standardPrices(String productCode, long expectedPrice) {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice(productCode, null, RiderClass.STANDARD, D0);

        assertThat(quote.getPriceVnd()).isEqualTo(expectedPrice);
    }

    @Test
    @DisplayName("UNI-25 T11 confirmed passenger but no PRIORITY price on the day: TICKET_PRICE_NOT_FOUND, no fall back to 500,000 (Q2 a)")
    void t11_missingPriorityPriceIsAnError() {
        admin().update("update tblTicketPrice set ValidDuring = daterange(date '2025-06-27', date '2026-10-01') "
                + "where RiderClass = 'PRIORITY' and TicketProductId = "
                + "(select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH')");

        assertError(() -> ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, null, D0), ErrorCode.TICKET_PRICE_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-25 T12 a day before every price: TICKET_PRICE_NOT_FOUND (Q6)")
    void t12_noPriceBeforeTheFirstDay() {
        assertError(() -> ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, null, LocalDate.of(2025, 6, 26)),
                ErrorCode.TICKET_PRICE_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-25 T13a an unknown product code: TICKET_PRODUCT_NOT_FOUND (Q6)")
    void t13a_unknownProduct() {
        assertError(() -> ticketPriceService.getTimePassPrice("NO_SUCH_PRODUCT", P1, null, D0), ErrorCode.TICKET_PRODUCT_NOT_FOUND);
    }

    @ParameterizedTest(name = "UNI-25 T20 product code [{0}]: TICKET_PRODUCT_NOT_FOUND")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    @DisplayName("UNI-25 T20 a missing or blank product code is TICKET_PRODUCT_NOT_FOUND")
    void t20_blankProductCode(String productCode) {
        assertError(() -> ticketPriceService.getTimePassPrice(productCode, P1, null, D0), ErrorCode.TICKET_PRODUCT_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-25 T13b an inactive product: TICKET_PRODUCT_NOT_FOUND (Q6, Q7)")
    void t13b_inactiveProduct() {
        admin().update("update tblTicketProduct set IsActive = false where ProductCode = 'MULTI_WEEK'");

        assertError(() -> ticketPriceService.getTimePassPrice("MULTI_WEEK", null, RiderClass.STANDARD, D0), ErrorCode.TICKET_PRODUCT_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-25 T14 after a price change the day before keeps 500,000 and the day after takes the new price (UP-FARE-05)")
    void t14_priceChangeByDay() {
        changeMonthlyStandardPriceFrom(LocalDate.of(2026, 12, 1));

        TicketPriceQuote before = ticketPriceService.getTimePassPrice("MULTI_MONTH", null, RiderClass.STANDARD, LocalDate.of(2026, 11, 30));
        TicketPriceQuote after = ticketPriceService.getTimePassPrice("MULTI_MONTH", null, RiderClass.STANDARD, LocalDate.of(2026, 12, 1));

        assertThat(before.getPriceVnd()).isEqualTo(500000L);
        assertThat(after.getPriceVnd()).isEqualTo(FIXTURE_PRICE);
    }

    @Test
    @DisplayName("UNI-25 T15 without a day the Vietnam date is used, 28/10 at 00:30 Vietnam time (Q7)")
    void t15_defaultDayIsVietnamDay() {
        changeMonthlyStandardPriceFrom(NEXT_DAY);
        clock.set(Instant.parse("2026-10-27T17:30:00Z"));

        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", null, RiderClass.STANDARD, null);

        assertThat(quote.getPriceVnd()).isEqualTo(FIXTURE_PRICE);
        assertThat(quote.getOnDate()).isEqualTo(NEXT_DAY);
    }

    @Test
    @DisplayName("UNI-25 T16 the day asked is the day Entitlement is asked: PRIORITY on D0, STANDARD the next day (Q3)")
    void t16_entitlementIsAskedForTheRequestedDay() {
        TicketPriceQuote onDay = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, null, D0);
        TicketPriceQuote nextDay = ticketPriceService.getTimePassPrice("MULTI_MONTH", P1, null, NEXT_DAY);

        assertThat(onDay.getRiderClass()).isEqualTo(RiderClass.PRIORITY);
        assertThat(onDay.getPriceVnd()).isEqualTo(250000L);
        assertThat(nextDay.getRiderClass()).isEqualTo(RiderClass.STANDARD);
        assertThat(nextDay.getPriceVnd()).isEqualTo(500000L);
    }
}
