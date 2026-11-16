package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-30 TEST.md T5, T6, T17, T18: the ticket order service called directly, as the controller would after its input checks.
 * The service takes any quantity of 1 or more; the limit of one ticket per line belongs to the request (Q5).
 */
class TicketOrderScenarioTest extends TicketSalesScenarioSupport {

    private static final PayTicketOrderRequest WALLET = PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(PIN).build();

    private static TicketOrderLineRequest line(String productCode, int quantity) {
        return TicketOrderLineRequest.builder().productCode(productCode).quantity(quantity).build();
    }

    private static CreateTicketOrderRequest request(UUID transitAccountId, TicketOrderLineRequest... lines) {
        return CreateTicketOrderRequest.builder().transitAccountId(transitAccountId).lines(List.of(lines)).build();
    }

    private TicketOrderResponse place(Wallet w, TicketOrderLineRequest... lines) throws Exception {
        return asRider(w, () -> orders.createOrder(request(w.transitAccountId(), lines), clientKey())).body();
    }

    private PayTicketOrderResponse pay(Wallet w, UUID orderId) throws Exception {
        return asRider(w, () -> orders.payOrder(orderId, WALLET, clientKey())).body();
    }

    // One simultaneous attempt to pay: the payment id on success, the error code when the service refuses.
    private Object payOrErrorCode(Wallet w, UUID orderId) throws Exception {
        try {
            return pay(w, orderId).getPayment().getPaymentId();
        } catch (AppException e) {
            return e.getErrorCode();
        }
    }

    @Test
    @DisplayName("UNI-30 T5 an order of a day pass and a week pass has two lines, 250,000 VND, and issues one ticket for each (1.1, 1.6)")
    void t5_twoLinesTwoTickets() throws Exception {
        Wallet w = rider(false, 600_000);

        TicketOrderResponse placed = place(w, line("MULTI_DAY", 1), line("MULTI_WEEK", 1));
        PayTicketOrderResponse paid = pay(w, placed.getTicketOrderId());

        assertThat(placed.getLines()).extracting("lineNo", "productCode", "unitPriceVnd").containsExactly(
                org.assertj.core.groups.Tuple.tuple(1, "MULTI_DAY", DAY_PASS), org.assertj.core.groups.Tuple.tuple(2, "MULTI_WEEK", WEEK_PASS));
        assertThat(placed.getSubtotalVnd()).isEqualTo(DAY_PASS + WEEK_PASS);
        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(paid.getTickets()).extracting(PassengerTicketResponse::getProductCode, PassengerTicketResponse::getPricePaidVnd)
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple("MULTI_DAY", DAY_PASS),
                        org.assertj.core.groups.Tuple.tuple("MULTI_WEEK", WEEK_PASS));
        assertThat(ticketRows(placed.getTicketOrderId())).extracting(row -> row.get("ticketorderlineid")).doesNotHaveDuplicates().hasSize(2);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(350_000L);
    }

    @Test
    @DisplayName("UNI-30 T6 a line of 3 day passes costs 150,000 VND and issues 3 different tickets for one debit (1.6, 1.7, Q5)")
    void t6_threeTicketsForOneLine() throws Exception {
        Wallet w = rider(false, 600_000);

        TicketOrderResponse placed = place(w, line("MULTI_DAY", 3));
        PayTicketOrderResponse paid = pay(w, placed.getTicketOrderId());

        assertThat(placed.getLines().get(0).getLineAmountVnd()).isEqualTo(3 * DAY_PASS);
        assertThat(paid.getTickets()).hasSize(3);
        assertThat(paid.getTickets()).extracting(PassengerTicketResponse::getPassengerTicketId).doesNotHaveDuplicates();
        assertThat(paid.getTickets()).extracting(PassengerTicketResponse::getTicketNo).doesNotHaveDuplicates();
        assertThat(paid.getTickets()).extracting(PassengerTicketResponse::getPricePaidVnd).containsOnly(DAY_PASS);
        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(admin().queryForObject("select AmountVnd from tblLedgerEntry where TransitAccountId = ? and EntryType = 'TICKET_PURCHASE'",
                Long.class, w.transitAccountId())).isEqualTo(3 * DAY_PASS);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(450_000L);
        assertThat(orderRow(placed.getTicketOrderId())).containsEntry("status", "ISSUED");
    }

    @Test
    @DisplayName("UNI-30 T17 four orders placed at once get four different order numbers, and paying them gives four different ticket numbers (Q6)")
    void t17_numbersAreUnique() throws Exception {
        Wallet w = rider(false, 600_000);
        List<TicketOrderResponse> placed = inParallel(4, () -> place(w, line("MULTI_DAY", 1)));
        List<UUID> orderIds = placed.stream().map(TicketOrderResponse::getTicketOrderId).toList();
        AtomicInteger next = new AtomicInteger();

        List<PayTicketOrderResponse> paid = inParallel(4, () -> pay(w, orderIds.get(next.getAndIncrement())));

        assertThat(placed).extracting(TicketOrderResponse::getOrderNo).doesNotContainNull().doesNotHaveDuplicates().hasSize(4);
        List<String> ticketNos = new ArrayList<>();
        paid.forEach(result -> result.getTickets().forEach(ticket -> ticketNos.add(ticket.getTicketNo())));
        assertThat(ticketNos).doesNotHaveDuplicates().hasSize(4);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(600_000L - 4 * DAY_PASS);
    }

    @Test
    @DisplayName("UNI-30 T18 four simultaneous payments with different keys for one order: one wins, the rest are refused, one debit (UP-SALE-05, D4)")
    void t18_oneOrderIsPaidOnce() throws Exception {
        Wallet w = rider(true, 600_000);
        TicketOrderResponse placed = place(w, line("MULTI_MONTH", 1));

        List<Object> results = inParallel(4, () -> payOrErrorCode(w, placed.getTicketOrderId()));

        assertThat(results.stream().filter(UUID.class::isInstance)).hasSize(1);
        assertThat(results.stream().filter(r -> !(r instanceof UUID)))
                .allMatch(r -> r == ErrorCode.TICKET_ORDER_NOT_PAYABLE || r == ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(purchaseLines(w.transitAccountId())).isEqualTo(1);
        assertThat(orderPaymentRows(placed.getTicketOrderId())).hasSize(1);
        assertThat(ticketRows(placed.getTicketOrderId())).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(600_000L - MONTHLY_PRIORITY);
    }
}
