package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.RouteVariantStopId;

public interface RouteVariantStopRepository extends JpaRepository<RouteVariantStop, RouteVariantStopId> {

    Optional<RouteVariantStop> findByRouteVariantIdAndSeqNo(Integer routeVariantId, Short seqNo);

    Optional<RouteVariantStop> findByRouteVariantIdAndIsTerminalTrue(Integer routeVariantId);

    List<RouteVariantStop> findByRouteVariantIdOrderBySeqNoAsc(Integer routeVariantId);

    Optional<RouteVariantStop> findByRouteVariantIdAndStopId(Integer routeVariantId, Integer stopId);

    // Stops of many variants in one query, in route order, for the journey planner (UNI-91).
    List<RouteVariantStop> findByRouteVariantIdInOrderByRouteVariantIdAscSeqNoAsc(java.util.Collection<Integer> routeVariantIds);
}
