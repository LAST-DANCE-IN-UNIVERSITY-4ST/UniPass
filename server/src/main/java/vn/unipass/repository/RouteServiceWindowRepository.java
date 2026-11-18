package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.RouteServiceWindow;

public interface RouteServiceWindowRepository extends JpaRepository<RouteServiceWindow, Integer> {

    @Query("""
            select w from RouteServiceWindow w
            join fetch w.notice
            order by w.routeCode
            """)
    List<RouteServiceWindow> findAllWithNotice();

    @Query("""
            select w from RouteServiceWindow w
            join fetch w.notice
            where w.routeCode = :routeCode
            order by w.notice.effectiveFrom desc
            """)
    List<RouteServiceWindow> findByRouteCodeWithNotice(String routeCode);
}
