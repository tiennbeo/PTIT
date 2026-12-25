package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/**
 * Bảng nối notification_rule_recipients(event_code, recipient_group): nhóm người nhận được bật cho một sự kiện.
 */
@Getter
@Setter
@Entity
@Table(name = "notification_rule_recipients")
@IdClass(NotificationRuleRecipientId.class)
public class NotificationRuleRecipient {
    @Id
    @Column(name = "event_code", length = 40)
    private String eventCode;

    @Id
    @Column(name = "recipient_group", length = 40)
    private String recipientGroup;
}
