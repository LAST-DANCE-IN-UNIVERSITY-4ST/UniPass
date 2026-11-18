package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.MetroStationDeparture;

public interface MetroStationDepartureRepository extends JpaRepository<MetroStationDeparture, Integer> {

    @Query("""
            select d from MetroStationDeparture d
            where d.station.metroStationSnapshotId = :stationId and d.dayType = :dayType
            order by d.directionCode, d.departTime, d.sortOrder
            """)
    List<MetroStationDeparture> findByStationAndDayType(Integer stationId, String dayType);
}
