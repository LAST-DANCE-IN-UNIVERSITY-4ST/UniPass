package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.entity.ConcessionRefundLine;
import vn.unipass.entity.ConcessionRefundReceipt;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TicketOrderLine;
import vn.unipass.entity.TicketPrice;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.AllocationStatus;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.RiderClass;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.mapper.ConcessionRefundReceiptMapper;
import vn.unipass.repository.ConcessionRefundLineRepository;
import vn.unipass.repository.ConcessionRefundReceiptRepository;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.LegalDocumentRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TicketNumberJdbcRepository;
import vn.unipass.repository.TicketOrderLineRepository;
import vn.unipass.repository.TicketPriceRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;

/**
 * UNI-90 TEST.md TR-01, TR-04, TR-06 to TR-10: which passes the approval refunds and by how much. The numbers are the examples of
 * .vibe/UNI-90/SPECS.md section 4c (standard price 200,000, concession price 100,000, validity 30 days).
 */
class ConcessionRefundServiceImplTest {

    private static final UUID PASSENGER = UUID.randomUUID();
    private static final UUID ACCOUNT = UUID.randomUUID();
    private static final UUID ENTITLEMENT = UUID.randomUUID();
    private static final UUID REVIEWER = UUID.randomUUID();
    private static final UUID ORDER = UUID.randomUUID();
    private static final int PRODUCT_ID = 7;
    // 10 Nov 2026, 10:00 in Vietnam: the approval day of SPECS 4c example A.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-10T03:00:00Z"), ZoneOffset.UTC);

    private PassengerTicketRepository tickets;
    private TicketProductRepository products;
    private TicketPriceRepository prices;
    private TicketOrderLineRepository orderLines;
    private TransitAccountRepository accounts;
    private LedgerService ledger;
    private ConcessionRefundReceiptRepository receipts;
    private ConcessionRefundLineRepository lines;
    private NotificationPublisher publisher;
    private ConcessionRefundServiceImpl service;
    private TransitAccount account;

    @BeforeEach
    void setUp() {
        tickets = mock(PassengerTicketRepository.class);
        products = mock(TicketProductRepository.class);
        prices = mock(TicketPriceRepository.class);
        orderLines = mock(TicketOrderLineRepository.class);
        accounts = mock(TransitAccountRepository.class);
        ledger = mock(LedgerService.class);
        receipts = mock(ConcessionRefundReceiptRepository.class);
        lines = mock(ConcessionRefundLineRepository.class);
        publisher = mock(NotificationPublisher.class);
        TicketNumberJdbcRepository counters = mock(TicketNumberJdbcRepository.class);
        when(counters.nextRefundReceiptSequence()).thenReturn(1L);
        service = new ConcessionRefundServiceImpl(tickets, products, prices, orderLines, accounts, mock(PaymentRepository.class), ledger,
                receipts, lines, mock(EntitlementTypeRepository.class), mock(LegalDocumentRepository.class), mock(PassengerRepository.class),
                mock(PassengerEntitlementRepository.class), counters, publisher, mock(CurrentUserService.class),
                mock(ConcessionRefundReceiptMapper.class), mock(SystemLogService.class), CLOCK);

        account = TransitAccount.builder().transitAccountId(ACCOUNT).passengerId(PASSENGER).status(TransitAccountStatus.ACTIVE).build();
        when(accounts.findByPassengerId(PASSENGER)).thenReturn(Optional.of(account));
        when(receipts.existsByPassengerEntitlementId(ENTITLEMENT)).thenReturn(false);
        when(orderLines.findById(1L)).thenReturn(Optional.of(TicketOrderLine.builder().ticketOrderId(ORDER).build()));
        LedgerEntryRecord entry = mock(LedgerEntryRecord.class);
        when(entry.balanceAfterVnd()).thenReturn(530_000L);
        when(ledger.post(any(), any(), any(), anyLong(), any())).thenReturn(entry);
        when(prices.findActive(eq(PRODUCT_ID), eq("PRIORITY"), any(LocalDate.class)))
                .thenReturn(Optional.of(TicketPrice.builder().priceVnd(100_000L).build()));
    }

    private static TicketProduct product(String durationUnit) {
        return TicketProduct.builder().ticketProductId(PRODUCT_ID).productCode("MULTI_MONTH").productGroup("TIME_PASS")
                .durationUnit(durationUnit).validityDays((short) 30).allowsPriorityPrice(true).build();
    }

    private PassengerTicket ticket(PassengerTicketStatus status, String activatedOn) {
        return PassengerTicket.builder().passengerTicketId(UUID.randomUUID()).ticketNo("TK-202610-0000001").ticketOrderLineId(1L)
                .ticketProductId(PRODUCT_ID).transitAccountId(ACCOUNT).riderClassApplied(RiderClass.STANDARD).pricePaidVnd(200_000L)
                .status(status).allocationStatus(AllocationStatus.PENDING).refundedVnd(0L)
                .purchasedAt(OffsetDateTime.parse("2026-10-19T09:00:00+07:00"))
                .activatedAt(activatedOn == null ? null : OffsetDateTime.parse(activatedOn + "T08:00:00+07:00")).build();
    }

    private static PassengerEntitlement entitlement() {
        return PassengerEntitlement.builder().passengerEntitlementId(ENTITLEMENT).passengerId(PASSENGER)
                .createdAt(OffsetDateTime.parse("2026-10-15T09:00:00+07:00")).build();
    }

    private static EntitlementType type(String entitlementClass) {
        return EntitlementType.builder().entitlementCode("PRIORITY_STUDENT").entitlementName("Học sinh, sinh viên")
                .entitlementClass(entitlementClass).build();
    }

    private void candidates(PassengerTicket... found) {
        when(tickets.findRefundCandidates(eq(ACCOUNT), any(), eq(RiderClass.STANDARD), any(), any())).thenReturn(List.of(found));
    }

    @Test
    @DisplayName("TR-01 example A: an ACTIVE pass tapped on 20/10 and approved on 10/11 is refunded 30,000 and the bill says so")
    void activePassIsRefundedForTheDaysAfterApproval() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ACTIVE, "2026-10-20");
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        candidates(pass);

        Optional<UUID> receiptId = service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER);

        assertThat(receiptId).isPresent();
        verify(ledger).post(ACCOUNT, LedgerEntryType.REFUND, LedgerDirection.CR, 30_000L, vn.unipass.domain.ledger.LedgerSource.ofTicketOrder(ORDER));
        assertThat(pass.getRefundedVnd()).isEqualTo(30_000L);
        assertThat(pass.getRefundEffectiveFrom()).isEqualTo(LocalDate.parse("2026-11-10"));
        ArgumentCaptor<ConcessionRefundLine> line = ArgumentCaptor.forClass(ConcessionRefundLine.class);
        verify(lines).saveAndFlush(line.capture());
        assertThat(line.getValue().getRefundVnd()).isEqualTo(30_000L);
        assertThat(line.getValue().getRefundDays()).isEqualTo((short) 9);
        verify(publisher).publish(any(NotificationEvent.class));
    }

    @Test
    @DisplayName("TR-04 example C: a pass not yet tapped is refunded the whole difference 100,000 and keeps no effective day")
    void passNotYetTappedGetsTheWholeDifference() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ISSUED, null);
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        candidates(pass);

        service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER);

        assertThat(pass.getRefundedVnd()).isEqualTo(100_000L);
        assertThat(pass.getRefundEffectiveFrom()).isNull();
    }

    @Test
    @DisplayName("TR-10 a free group gets the whole price 200,000 back for a pass not yet tapped")
    void freeGroupGetsTheWholePrice() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ISSUED, null);
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        candidates(pass);

        service.refundOnApproval(entitlement(), type("FREE"), REVIEWER);

        assertThat(pass.getRefundedVnd()).isEqualTo(200_000L);
    }

    @Test
    @DisplayName("TR-06 a pass whose last day is before the approval day is not refunded")
    void expiredPassIsNotRefunded() {
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        candidates(ticket(PassengerTicketStatus.ACTIVE, "2026-09-01"));

        Optional<UUID> receiptId = service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER);

        assertThat(receiptId).isEmpty();
        verify(ledger, never()).post(any(), any(), any(), anyLong(), any());
    }

    @Test
    @DisplayName("TR-07 a week pass is not refunded")
    void weekPassIsNotRefunded() {
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("WEEK")));
        candidates(ticket(PassengerTicketStatus.ISSUED, null));

        assertThat(service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER)).isEmpty();
        verify(ledger, never()).post(any(), any(), any(), anyLong(), any());
    }

    @Test
    @DisplayName("TR-09 an approval that already has a bill is not refunded again")
    void secondRunDoesNotRefundAgain() {
        when(receipts.existsByPassengerEntitlementId(ENTITLEMENT)).thenReturn(true);

        assertThat(service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER)).isEmpty();
        verify(tickets, never()).findRefundCandidates(any(), any(), any(), any(), any());
        verify(receipts, never()).saveAndFlush(any(ConcessionRefundReceipt.class));
    }

    @Test
    @DisplayName("TR-11 a wallet that is not active is skipped without an error and nothing is refunded")
    void inactiveWalletIsSkipped() {
        account.setStatus(TransitAccountStatus.SUSPENDED);

        assertThat(service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER)).isEmpty();
        verify(ledger, never()).post(any(), any(), any(), anyLong(), any());
    }

    @Test
    @DisplayName("TR-08 no standard-price pass bought after the application means no bill")
    void noCandidateMeansNoBill() {
        candidates();

        assertThat(service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER)).isEmpty();
        verify(receipts, never()).saveAndFlush(any(ConcessionRefundReceipt.class));
        verify(publisher, never()).publish(any(NotificationEvent.class));
    }

    @Test
    @DisplayName("TR-17 a second approval refunds only the new difference: a pass refunded for a 100,000 concession then a free group, 9 of 30 days left, gets 30,000 more")
    void secondApprovalRefundsOnlyTheNewDifference() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ACTIVE, "2026-10-20");
        pass.setRefundedVnd(66_666L);
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        when(lines.findFirstByPassengerTicketIdOrderByConcessionRefundLineIdDesc(pass.getPassengerTicketId()))
                .thenReturn(Optional.of(ConcessionRefundLine.builder().concessionPriceVnd(100_000L).build()));
        candidates(pass);

        service.refundOnApproval(entitlement(), type("FREE"), REVIEWER);

        verify(ledger).post(ACCOUNT, LedgerEntryType.REFUND, LedgerDirection.CR, 30_000L, vn.unipass.domain.ledger.LedgerSource.ofTicketOrder(ORDER));
        assertThat(pass.getRefundedVnd()).isEqualTo(96_666L);
    }

    @Test
    @DisplayName("TR-18 a second approval of a lower or equal group (free group first, then a 100,000 concession) refunds nothing")
    void lowerOrEqualGroupRefundsNothing() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ACTIVE, "2026-10-20");
        pass.setRefundedVnd(100_000L);
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        when(lines.findFirstByPassengerTicketIdOrderByConcessionRefundLineIdDesc(pass.getPassengerTicketId()))
                .thenReturn(Optional.of(ConcessionRefundLine.builder().concessionPriceVnd(0L).build()));
        candidates(pass);

        assertThat(service.refundOnApproval(entitlement(), type("PRIORITY"), REVIEWER)).isEmpty();
        verify(ledger, never()).post(any(), any(), any(), anyLong(), any());
    }

    @Test
    @DisplayName("A priority month pass bought before the free application is refunded the price paid when it has not been tapped")
    void priorityPassBoughtBeforeFreeApplicationIsRefunded() {
        PassengerTicket pass = ticket(PassengerTicketStatus.ISSUED, null);
        pass.setRiderClassApplied(RiderClass.PRIORITY);
        pass.setPricePaidVnd(250_000L);
        when(products.findById(PRODUCT_ID)).thenReturn(Optional.of(product("MONTH")));
        when(tickets.findRefundCandidates(eq(ACCOUNT), any(), eq(RiderClass.PRIORITY), any(), any())).thenReturn(List.of(pass));

        service.refundOnApproval(entitlement(), type("FREE"), REVIEWER);

        assertThat(pass.getRefundedVnd()).isEqualTo(250_000L);
    }
}
