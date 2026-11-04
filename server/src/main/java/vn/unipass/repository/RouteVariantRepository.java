package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.RouteVariant;

public interface RouteVariantRepository extends JpaRepository<RouteVariant, Integer> {

    List<RouteVariant> findByRouteId(Integer routeId);
}
