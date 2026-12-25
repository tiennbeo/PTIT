package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/**
 * Bảng nối notification_rule_channels(event_code, channel): kênh được chọn cho một sự kiện.
 */
@Getter
@Setter
@Entity
@Table(name = "notification_rule_channels")
@IdClass(NotificationRuleChannelId.class)
public class NotificationRuleChannel {
    @Id
    @Column(name = "event_code", length = 40)
    private String eventCode;

    @Id
    @Column(name = "channel", length = 20)
    private String channel;
}
