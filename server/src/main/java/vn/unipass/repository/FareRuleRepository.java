package vn.unipass.repository;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.FareRule;

@Repository
public interface FareRuleRepository extends JpaRepository<FareRule, Integer> {

    // The ACTIVE rule of one mode and payment class on one day. EX_tblFareRule_Active (V06) allows at most one row.
    @Query(value = "select r.* from tblFareRule r join tblTransportMode m on m.ModeId = r.ModeId "
            + "where m.ModeCode = :modeCode and r.PaymentClass = :paymentClass and r.Status = 'ACTIVE' "
            + "and r.ValidDuring @> cast(:onDate as date)", nativeQuery = true)
    Optional<FareRule> findActive(
            @Param("modeCode") String modeCode, @Param("paymentClass") String paymentClass, @Param("onDate") LocalDate onDate);

    // The mode code (BUS, METRO) of a mode id, from tblTransportMode (UNI-23 V18).
    @Query(value = "select m.ModeCode from tblTransportMode m where m.ModeId = :modeId", nativeQuery = true)
    Optional<String> findModeCode(@Param("modeId") Short modeId);

    // The reverse of findModeCode, so PassAllocationLine.ModeId can be set from a RideQuery TransportMode (UNI-32 E10).
    @Query(value = "select m.ModeId from tblTransportMode m where m.ModeCode = :modeCode", nativeQuery = true)
    Optional<Short> findModeId(@Param("modeCode") String modeCode);
}
