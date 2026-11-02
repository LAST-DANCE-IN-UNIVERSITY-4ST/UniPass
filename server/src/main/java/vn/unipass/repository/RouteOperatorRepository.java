package vn.unipass.repository;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.entity.RouteOperator;
import vn.unipass.entity.RouteOperatorId;

public interface RouteOperatorRepository extends JpaRepository<RouteOperator, RouteOperatorId> {

    @Query("""
            select o from RouteOperator o
            where o.routeId = :routeId
              and o.validFrom <= :onDate
              and (o.validTo is null or o.validTo >= :onDate)
              and o.operatorRole = 'PRIMARY'
            """)
    Optional<RouteOperator> findPrimaryOnDate(@Param("routeId") Integer routeId, @Param("onDate") LocalDate onDate);
}
