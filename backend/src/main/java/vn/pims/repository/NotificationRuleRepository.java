package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.NotificationRule;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface NotificationRuleRepository extends JpaRepository<NotificationRule, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from NotificationRule r where r.eventCode = :code")
    Optional<NotificationRule> lockByCode(@Param("code") String code);
}
