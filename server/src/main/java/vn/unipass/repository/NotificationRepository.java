package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Notification;
import vn.unipass.enums.NotificationChannel;
import vn.unipass.enums.NotificationStatus;

/** Inbox reads, the send queue and the retention purge of tblNotification. Source: docs/database/09-dispute-notification-report.md §4.5; UNI-81 Q3 A, Q4 B. */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** In-app rows of one account: its own staff rows and the rows of the passenger it logs in as, newest first. Source: UNI-81 Q15. */
    @Query(value = "select n from Notification n where n.channel = :channel and (n.userAccountId = :accountId"
            + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))"
            + " order by n.createdAt desc, n.notificationId desc",
            countQuery = "select count(n) from Notification n where n.channel = :channel and (n.userAccountId = :accountId"
                    + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))")
    Page<Notification> findInbox(@Param("accountId") UUID accountId, @Param("channel") NotificationChannel channel, Pageable pageable);

    /** Same as findInbox but only rows still in the given status (SENT means unread). Source: UNI-81 Q15, Q16 (b). */
    @Query(value = "select n from Notification n where n.channel = :channel and n.status = :status and (n.userAccountId = :accountId"
            + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))"
            + " order by n.createdAt desc, n.notificationId desc",
            countQuery = "select count(n) from Notification n where n.channel = :channel and n.status = :status and (n.userAccountId = :accountId"
                    + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))")
    Page<Notification> findInboxByStatus(@Param("accountId") UUID accountId, @Param("channel") NotificationChannel channel,
            @Param("status") NotificationStatus status, Pageable pageable);

    /** Number of in-app rows still unread for one account. Source: UNI-81 Q15. */
    @Query("select count(n) from Notification n where n.channel = :channel and n.status = :status and (n.userAccountId = :accountId"
            + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))")
    long countInboxByStatus(@Param("accountId") UUID accountId, @Param("channel") NotificationChannel channel,
            @Param("status") NotificationStatus status);

    /** One in-app row only when it belongs to the account, so another person's id looks like not found. Source: UNI-81 Q15. */
    @Query("select n from Notification n where n.notificationId = :id and n.channel = :channel and (n.userAccountId = :accountId"
            + " or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))")
    Optional<Notification> findOwned(@Param("id") Long id, @Param("accountId") UUID accountId, @Param("channel") NotificationChannel channel);

    /** Marks every unread in-app row of the account as read; returns the number changed. Source: UNI-81 Q15. */
    @Modifying(clearAutomatically = true)
    @Query("update Notification n set n.status = :read, n.readAt = :now where n.channel = :channel and n.status = :unread"
            + " and (n.userAccountId = :accountId or n.passengerId in (select p.passengerId from Passenger p where p.userAccountId = :accountId))")
    int markAllRead(@Param("accountId") UUID accountId, @Param("channel") NotificationChannel channel,
            @Param("unread") NotificationStatus unread, @Param("read") NotificationStatus read, @Param("now") OffsetDateTime now);

    /** Takes due EMAIL rows for this run and locks them; a second sender skips the locked rows. Source: UNI-81 Q3 A, Q12. */
    @Query(value = "select * from tblNotification where Status = 'PENDING' and Channel = 'EMAIL' and ScheduledAt <= :now"
            + " order by ScheduledAt limit :batch for update skip locked", nativeQuery = true)
    List<Notification> claimDueEmails(@Param("now") OffsetDateTime now, @Param("batch") int batch);

    /** Deletes rows whose business date is before the cutoff. Source: docs/database/11-system-audit.md NOTIFICATION_RETENTION_DAYS; UNI-81 Q4 B. */
    @Modifying
    @Query("delete from Notification n where n.businessDate < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDate cutoff);
}
