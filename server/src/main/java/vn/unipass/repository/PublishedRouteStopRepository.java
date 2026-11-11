package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.PublishedRouteStop;

public interface PublishedRouteStopRepository extends JpaRepository<PublishedRouteStop, Integer> {

    @Query("""
            select s from PublishedRouteStop s
            where s.routeServiceWindow.routeServiceWindowId = :windowId
            order by s.directionCode, s.sortOrder
            """)
    List<PublishedRouteStop> findByWindowId(Integer windowId);
}
