package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.NotificationChannelSetting;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface NotificationChannelSettingRepository extends JpaRepository<NotificationChannelSetting, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from NotificationChannelSetting s where s.channel = :channel")
    Optional<NotificationChannelSetting> lockByChannel(@Param("channel") String channel);
}
