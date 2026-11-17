package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.Route;

public interface RouteRepository extends JpaRepository<Route, Integer> {

    Optional<Route> findByRouteCode(String routeCode);

    boolean existsByRouteCode(String routeCode);

    // Routes with a status, for the journey planner (UNI-91 D11).
    List<Route> findByStatusOrderByRouteId(String status);
}
