package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.WalletPin;

@Repository
public interface WalletPinRepository extends JpaRepository<WalletPin, UUID> {
}
