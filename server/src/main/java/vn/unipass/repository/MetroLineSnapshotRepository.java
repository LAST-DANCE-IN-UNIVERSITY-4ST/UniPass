package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.MetroLineSnapshot;

public interface MetroLineSnapshotRepository extends JpaRepository<MetroLineSnapshot, Integer> {

    List<MetroLineSnapshot> findAllByOrderByLineCodeAsc();
}
