package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.clearing.adapter.persistence.entity.UserAccountEntity;

/** Spring Data access to tblUserAccount. Source: docs/database/01-iam-rbac.md §4.1. */
public interface UserAccountJpaRepository extends JpaRepository<UserAccountEntity, UUID> {

    /** Finds by sign-in identifier; the citext column compares without letter case. Source: 01 §4.1. */
    Optional<UserAccountEntity> findByLoginIdentifier(String loginIdentifier);
}
