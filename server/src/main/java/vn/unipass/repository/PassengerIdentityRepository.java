package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;

public interface PassengerIdentityRepository extends JpaRepository<PassengerIdentity, Long> {

    boolean existsByPassengerIdAndReviewStatus(UUID passengerId, IdentityReviewStatus reviewStatus);

    Optional<PassengerIdentity> findByIdentityTypeAndIdNumberHash(IdentityType identityType, byte[] idNumberHash);

    Optional<PassengerIdentity> findFirstByPassengerIdOrderByCreatedAtDesc(UUID passengerId);

    List<PassengerIdentity> findByPassengerIdOrderByCreatedAtDesc(UUID passengerId);

    List<PassengerIdentity> findByReviewStatusOrderByCreatedAtDesc(IdentityReviewStatus reviewStatus);

    List<PassengerIdentity> findAllByOrderByCreatedAtDesc();

    @Modifying(clearAutomatically = true)
    @Query("update PassengerIdentity i set i.isPrimary = false where i.passengerId = :passengerId and i.isPrimary = true")
    void clearPrimaryForPassenger(@Param("passengerId") UUID passengerId);
}
