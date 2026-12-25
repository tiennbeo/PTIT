package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.OffsetDateTime;

/**
 * Quy tắc thông báo của một sự kiện: bật/tắt (do ADMIN cấu hình). Các nhóm người nhận nằm ở {@link NotificationRuleRecipient}.
 */
@Getter
@Setter
@Entity
@Table(name = "notification_rules")
public class NotificationRule {
    @Id
    @Column(name = "event_code", length = 40)
    private String eventCode;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    /** Số ngày nhắc trước hạn (chỉ dùng cho sự kiện *_DUE_SOON). */
    @Column(name = "lead_days", nullable = false)
    private Integer leadDays = 2;

    @Column(name = "updated_by")
    private Long updatedById;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
