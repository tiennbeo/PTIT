package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.OffsetDateTime;

/**
 * Một lượt chạy job. handlerClass là tên class đã thực thi tại thời điểm chạy.
 */
@Getter
@Setter
@Entity
@Table(name = "scheduled_job_runs")
public class ScheduledJobRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @Column(name = "job_code", nullable = false, length = 50)
    private String jobCode;

    @Column(name = "job_name", nullable = false, length = 150)
    private String jobName;

    @Column(name = "handler_class", nullable = false, length = 150)
    private String handlerClass;

    /** SCHEDULED | MANUAL */
    @Column(name = "trigger_type", nullable = false, length = 10)
    private String triggerType;

    @Column(name = "triggered_by")
    private Long triggeredById;

    /** RUNNING | SUCCESS | PARTIAL_SUCCESS | FAILED */
    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "runner", length = 120)
    private String runner;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "heartbeat_at", nullable = false)
    private OffsetDateTime heartbeatAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    @Column(name = "message", length = 500)
    private String message;

    @Column(name = "error_message", length = 300)
    private String errorMessage;

    @Column(name = "scanned_projects", nullable = false)
    private Integer scannedProjects = 0;

    @Column(name = "scanned_tasks", nullable = false)
    private Integer scannedTasks = 0;

    @Column(name = "eligible_count", nullable = false)
    private Integer eligibleCount = 0;

    @Column(name = "in_app_created", nullable = false)
    private Integer inAppCreated = 0;

    @Column(name = "email_simulated", nullable = false)
    private Integer emailSimulated = 0;

    @Column(name = "email_skipped", nullable = false)
    private Integer emailSkipped = 0;

    @Column(name = "zalo_simulated", nullable = false)
    private Integer zaloSimulated = 0;

    @Column(name = "zalo_skipped", nullable = false)
    private Integer zaloSkipped = 0;

    @Column(name = "error_count", nullable = false)
    private Integer errorCount = 0;
}
