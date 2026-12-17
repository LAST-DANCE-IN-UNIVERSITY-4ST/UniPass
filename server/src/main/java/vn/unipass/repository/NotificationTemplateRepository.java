package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.NotificationTemplate;

/** Active templates of one event code, one per channel. Source: docs/database/09-dispute-notification-report.md §4.4. */
@Repository
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Integer> {

    List<NotificationTemplate> findByTemplateCodeAndActiveTrue(String templateCode);
}
