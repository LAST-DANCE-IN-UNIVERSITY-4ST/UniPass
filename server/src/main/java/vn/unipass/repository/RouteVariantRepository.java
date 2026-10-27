package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.RouteVariant;
import vn.unipass.enums.DirectionCode;

public interface RouteVariantRepository extends JpaRepository<RouteVariant, Integer> {

    Optional<RouteVariant> findByRouteIdAndDirectionCodeAndVersion(
            Integer routeId, DirectionCode directionCode, Short version);
}
