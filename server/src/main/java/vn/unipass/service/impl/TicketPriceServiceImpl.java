package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.entity.TicketPrice;
import vn.unipass.entity.TicketProduct;
import vn.unipass.enums.RiderClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.TicketPriceRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketPriceService;
import vn.unipass.service.calculator.RiderClassSelector;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class TicketPriceServiceImpl implements TicketPriceService {

    // Prices are dated in Vietnam time, like the fare rules (UNI-24 Q1, UNI-25 Q7).
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    TicketProductRepository ticketProductRepository;
    TicketPriceRepository ticketPriceRepository;
    ObjectProvider<EntitlementService> entitlementServices;
    SystemLogService systemLogService;
    Clock clock;

    /** Looks up the price of a time pass for the passenger on the day. Source: srs-04 UP-FARE-05, srs-06 UP-SALE-03, 06 §6 mục 1. */
    @Override
    @Transactional(readOnly = true)
    public TicketPriceQuote getTimePassPrice(String productCode, UUID passengerId, RiderClass requestedClass, LocalDate onDate) {
        LocalDate day = onDate != null ? onDate : LocalDate.now(clock.withZone(VIETNAM));
        log.info("[TicketPriceService.getTimePassPrice] product={}, passenger={}, requestedClass={}, onDate={}",
                productCode, passengerId, requestedClass, day);

        TicketProduct product = findUsableProduct(productCode);
        boolean allowsPriority = Boolean.TRUE.equals(product.getAllowsPriorityPrice());
        boolean entitled = isEntitled(allowsPriority, requestedClass, passengerId, day);
        RiderClass riderClass = RiderClassSelector.select(requestedClass, allowsPriority, entitled);

        TicketPrice price = ticketPriceRepository.findActive(product.getTicketProductId(), riderClass.name(), day)
                .orElseThrow(() -> {
                    log.warn("[TicketPriceService.getTimePassPrice] no {} price for product {} on {}", riderClass, productCode, day);
                    return new AppException(ErrorCode.TICKET_PRICE_NOT_FOUND);
                });

        log.info("[TicketPriceService.getTimePassPrice] {} {} = {} VND", productCode, riderClass, price.getPriceVnd());
        systemLogService.log("TicketPriceService", "getTimePassPrice", "INFO",
                "Product=" + productCode + ", passenger=" + passengerId + ", class=" + riderClass + ", onDate=" + day
                        + ", price=" + price.getPriceVnd() + " VND");
        return TicketPriceQuote.builder()
                .ticketPriceId(price.getTicketPriceId())
                .productCode(product.getProductCode())
                .riderClass(riderClass)
                .priceVnd(price.getPriceVnd())
                .onDate(day)
                .build();
    }

    // The active product with the code, else TICKET_PRODUCT_NOT_FOUND (an inactive product cannot be sold).
    private TicketProduct findUsableProduct(String productCode) {
        if (productCode == null || productCode.isBlank()) {
            throw new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND);
        }
        return ticketProductRepository.findByProductCode(productCode)
                .filter(found -> Boolean.TRUE.equals(found.getIsActive()))
                .orElseThrow(() -> {
                    log.warn("[TicketPriceService] no usable product with code {}", productCode);
                    return new AppException(ErrorCode.TICKET_PRODUCT_NOT_FOUND);
                });
    }

    // Asks Entitlement only when the answer can change the price class; no passenger or no priority price means not entitled (UNI-25 D1, D2).
    private boolean isEntitled(boolean allowsPriority, RiderClass requestedClass, UUID passengerId, LocalDate day) {
        if (!allowsPriority || requestedClass == RiderClass.STANDARD || passengerId == null) {
            return false;
        }
        EntitlementService entitlement = entitlementServices.getIfAvailable(DenyAllEntitlementService::new);
        return entitlement.hasValidPriorityEntitlement(passengerId, day);
    }
}
