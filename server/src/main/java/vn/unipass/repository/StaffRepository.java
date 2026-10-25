package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Staff;

@Repository
public interface StaffRepository extends JpaRepository<Staff, UUID> {

    // StaffCode is unique (docs/database/01-iam-rbac.md §4.2); the seeder uses it to skip existing accounts.
    boolean existsByStaffCode(String staffCode);
}
