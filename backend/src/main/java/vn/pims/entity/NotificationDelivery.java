package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.OffsetDateTime;

/**
 * Nhật ký Email/Zalo (mô phỏng). (dedupKey, channel, recipientId) là duy nhất nên một lần phát sinh sự kiện
 * không tạo trùng. Bản ghi chỉ là lịch sử kiểm tra cấu hình, không phải hàng đợi gửi.
 */
@Getter
@Setter
@Entity
@Table(name = "notification_deliveries")
public class NotificationDelivery {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dedup_key", nullable = false, length = 120)
    private String dedupKey;

    @Column(name = "event_code", nullable = false, length = 40)
    private String eventCode;

    @Column(name = "channel", nullable = false, length = 20)
    private String channel;

    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "task_id")
    private Long taskId;

    /** Địa chỉ/định danh đã che một phần. */
    @Column(name = "target_masked", length = 120)
    private String targetMasked;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "skip_reason", length = 200)
    private String skipReason;

    /** Lượt chạy job tạo ra dòng này (null nếu do thao tác nghiệp vụ). */
    @Column(name = "job_run_id")
    private Long jobRunId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void defaults() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
