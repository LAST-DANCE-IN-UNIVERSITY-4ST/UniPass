package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Ring1SubsidyLine;

@Repository
public interface Ring1SubsidyLineRepository extends JpaRepository<Ring1SubsidyLine, Long> {
}
