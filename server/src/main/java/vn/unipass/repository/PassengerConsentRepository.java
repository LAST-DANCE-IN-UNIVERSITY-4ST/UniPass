package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.PassengerConsent;

public interface PassengerConsentRepository extends JpaRepository<PassengerConsent, Long> {

    long countByPassengerIdAndConsentCode(java.util.UUID passengerId, String consentCode);
}
