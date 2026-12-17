package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.MetroStationSnapshot;

public interface MetroStationSnapshotRepository extends JpaRepository<MetroStationSnapshot, Integer> {

    @Query("""
            select s from MetroStationSnapshot s
            join fetch s.line
            where s.line.lineCode = :lineCode
            order by s.sortOrder
            """)
    List<MetroStationSnapshot> findByLineCode(String lineCode);

    @Query("""
            select s from MetroStationSnapshot s
            join fetch s.line
            where s.line.lineCode = :lineCode and s.stationSlug = :slug
            """)
    Optional<MetroStationSnapshot> findByLineCodeAndSlug(String lineCode, String slug);
}
