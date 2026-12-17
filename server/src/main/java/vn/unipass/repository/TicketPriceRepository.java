package vn.unipass.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketPrice;

@Repository
public interface TicketPriceRepository extends JpaRepository<TicketPrice, Integer> {

    // The price of one product and rider class on one day. EX_tblTicketPrice_Overlap (V06) allows at most one row.
    @Query(value = "select p.* from tblTicketPrice p "
            + "where p.TicketProductId = :productId and p.RiderClass = :riderClass "
            + "and p.ValidDuring @> cast(:onDate as date)", nativeQuery = true)
    Optional<TicketPrice> findActive(
            @Param("productId") Integer productId, @Param("riderClass") String riderClass, @Param("onDate") LocalDate onDate);

    // Every class price of the given products on one day, in one query for the price shelf. Source: 06-ticket-sales.md §6 mục 1.
    @Query(value = "select p.* from tblTicketPrice p "
            + "where p.TicketProductId in (:productIds) and p.ValidDuring @> cast(:onDate as date)", nativeQuery = true)
    List<TicketPrice> findActiveForProducts(
            @Param("productIds") Collection<Integer> productIds, @Param("onDate") LocalDate onDate);
}
