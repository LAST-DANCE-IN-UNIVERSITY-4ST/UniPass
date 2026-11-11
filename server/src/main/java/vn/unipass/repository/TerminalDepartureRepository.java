package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.TerminalDeparture;

public interface TerminalDepartureRepository extends JpaRepository<TerminalDeparture, Integer> {

    @Query("""
            select d from TerminalDeparture d
            where d.routeServiceWindow.routeServiceWindowId = :windowId
            order by d.directionCode, d.departTime, d.vehicleNo, d.sortOrder
            """)
    List<TerminalDeparture> findByWindowId(Integer windowId);
}
