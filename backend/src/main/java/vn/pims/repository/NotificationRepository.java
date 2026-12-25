package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.Notification;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long>, JpaSpecificationExecutor<Notification> {
    boolean existsByRecipientIdAndDedupKey(Long recipientId, String dedupKey);

    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);

    @Modifying(flushAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.recipientId = :user and n.readAt is null")
    int markAllRead(@Param("user") Long userId, @Param("now") OffsetDateTime now);
}
