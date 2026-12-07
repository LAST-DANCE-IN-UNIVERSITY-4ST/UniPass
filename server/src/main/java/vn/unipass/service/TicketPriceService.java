package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.dto.response.ticket.TicketShelfPrice;
import vn.unipass.enums.RiderClass;

public interface TicketPriceService {

    /**
     * Looks up the price of a time pass by product code, passenger and day (srs-04 UP-FARE-05, srs-06 UP-SALE-03).
     * An empty requestedClass lets the service pick PRIORITY or STANDARD; an empty onDate means today in Vietnam time.
     */
    TicketPriceQuote getTimePassPrice(String productCode, UUID passengerId, RiderClass requestedClass, LocalDate onDate);

    /** The three sellable passes with today's standard price, priority price and the price this passenger pays. */
    List<TicketShelfPrice> listShelf(UUID passengerId);

    /** The price shelf for the signed-in user; a user without a passenger profile sees standard prices only. */
    List<TicketShelfPrice> listShelfForCurrentUser();
}
