package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.NotificationRuleRecipient;
import vn.pims.entity.NotificationRuleRecipientId;

import java.util.Collection;
import java.util.List;

public interface NotificationRuleRecipientRepository extends JpaRepository<NotificationRuleRecipient, NotificationRuleRecipientId> {
    List<NotificationRuleRecipient> findByEventCode(String eventCode);

    List<NotificationRuleRecipient> findByEventCodeIn(Collection<String> eventCodes);

    @Modifying(flushAutomatically = true)
    @Query("delete from NotificationRuleRecipient r where r.eventCode = :code")
    int deleteByEventCode(@Param("code") String eventCode);
}
