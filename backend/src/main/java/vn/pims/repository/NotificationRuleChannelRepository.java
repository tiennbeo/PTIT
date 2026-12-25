package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.NotificationRuleChannel;
import vn.pims.entity.NotificationRuleChannelId;

import java.util.List;

public interface NotificationRuleChannelRepository extends JpaRepository<NotificationRuleChannel, NotificationRuleChannelId> {
    List<NotificationRuleChannel> findByEventCode(String eventCode);

    @Modifying(flushAutomatically = true)
    @Query("delete from NotificationRuleChannel c where c.eventCode = :code")
    int deleteByEventCode(@Param("code") String eventCode);
}
