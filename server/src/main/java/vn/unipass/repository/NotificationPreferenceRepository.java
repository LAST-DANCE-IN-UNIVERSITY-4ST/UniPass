package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.NotificationPreference;
import vn.unipass.entity.NotificationPreferenceId;
import vn.unipass.enums.NotificationChannel;

/** A passenger's channel choices. Source: docs/database/09-dispute-notification-report.md §4.6. */
@Repository
public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, NotificationPreferenceId> {

    List<NotificationPreference> findByPassengerId(UUID passengerId);

    Optional<NotificationPreference> findByPassengerIdAndChannel(UUID passengerId, NotificationChannel channel);
}
