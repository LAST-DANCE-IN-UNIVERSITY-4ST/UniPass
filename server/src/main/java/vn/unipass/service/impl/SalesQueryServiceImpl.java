package vn.unipass.service.impl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.allocation.TimePassForAllocation;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.TicketProduct;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.service.SalesQuery;

// Reads activated time passes for the allocation job (UNI-32 §1.B). No cash fields (Q11).
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SalesQueryServiceImpl implements SalesQuery {

    // Never ISSUED (not yet activated, nothing to allocate), CANCELLED or REFUNDED (§1.B3, review F3).
    private static final List<PassengerTicketStatus> ALLOCATABLE_STATUSES = List.of(PassengerTicketStatus.ACTIVE,
            PassengerTicketStatus.EXPIRED, PassengerTicketStatus.EXHAUSTED);

    PassengerTicketRepository passengerTicketRepository;
    TicketProductRepository ticketProductRepository;
    vn.unipass.repository.ConcessionRefundLineRepository lineRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TimePassForAllocation> timePassesActivatedBy(OffsetDateTime asOf) {
        log.info("[SalesQuery.timePassesActivatedBy] asOf={}", asOf);
        List<PassengerTicket> tickets = passengerTicketRepository
                .findByActivatedAtIsNotNullAndActivatedAtLessThanEqualAndStatusIn(asOf, ALLOCATABLE_STATUSES);
        java.util.Map<UUID, List<TimePassForAllocation.RefundPart>> refunds = new java.util.HashMap<>();
        List<UUID> refundedIds = tickets.stream().filter(t -> t.getRefundedVnd() > 0).map(PassengerTicket::getPassengerTicketId).toList();
        for (vn.unipass.entity.ConcessionRefundLine line : lineRepository.findByPassengerTicketIdIn(refundedIds)) {
            refunds.computeIfAbsent(line.getPassengerTicketId(), id -> new java.util.ArrayList<>())
                    .add(new TimePassForAllocation.RefundPart(line.getRefundVnd(), line.getEffectiveFrom()));
        }
        return tickets.stream().map(ticket -> toTimePass(ticket, refunds.getOrDefault(ticket.getPassengerTicketId(), List.of()))).toList();
    }

    private TimePassForAllocation toTimePass(PassengerTicket ticket, List<TimePassForAllocation.RefundPart> refunds) {
        TicketProduct product = ticketProductRepository.findById(ticket.getTicketProductId())
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND));
        return new TimePassForAllocation(ticket.getPassengerTicketId(), ticket.getPricePaidVnd(), ticket.getActivatedAt(),
                ticket.getValidTo(), product.getValidityDays(), refunds);
    }
}
