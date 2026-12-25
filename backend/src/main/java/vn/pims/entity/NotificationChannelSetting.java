package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.OffsetDateTime;

/**
 * Công tắc chung của kênh ngoài ứng dụng (EMAIL, ZALO).
 */
@Getter
@Setter
@Entity
@Table(name = "notification_channel_settings")
public class NotificationChannelSetting {
    @Id
    @Column(name = "channel", length = 20)
    private String channel;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @Column(name = "updated_by")
    private Long updatedById;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
