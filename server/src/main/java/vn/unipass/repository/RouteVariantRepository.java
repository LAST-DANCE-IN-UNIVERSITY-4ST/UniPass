package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.entity.RouteVariant;

public interface RouteVariantRepository extends JpaRepository<RouteVariant, Integer> {

    List<RouteVariant> findByRouteId(Integer routeId);

    // Variants in force on a day, for the journey planner (UNI-91 D11); one query for the whole network.
    @Query("select v from RouteVariant v where (v.validFrom is null or v.validFrom <= :day) "
            + "and (v.validTo is null or v.validTo >= :day) order by v.routeVariantId")
    List<RouteVariant> findValidOn(@Param("day") LocalDate day);
}
