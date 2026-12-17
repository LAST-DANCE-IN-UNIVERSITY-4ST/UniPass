package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.FareMedium;
import vn.unipass.enums.MediumType;

@Repository
public interface FareMediumRepository extends JpaRepository<FareMedium, UUID> {

    List<FareMedium> findByTransitAccountIdOrderByIssuedAtDesc(UUID transitAccountId);

    // The one APP_QR or NFC_CARD of the account that is ACTIVE; CCCD_CHIP never counts (UP-WAL-02, UP-WAL-04).
    @Query("select m from FareMedium m where m.transitAccountId = :accountId and m.status = vn.unipass.enums.FareMediumStatus.ACTIVE "
            + "and m.mediumType in (vn.unipass.enums.MediumType.APP_QR, vn.unipass.enums.MediumType.NFC_CARD)")
    Optional<FareMedium> findActiveCard(@Param("accountId") UUID accountId);

    boolean existsByMediumTypeAndTokenHash(MediumType mediumType, byte[] tokenHash);
}
