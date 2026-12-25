package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

/**
 * Cấu hình job theo lịch. Tên class thực thi do backend đăng ký theo {@link #code}, không lưu trong DB.
 */
@Getter
@Setter
@Entity
@Table(name = "scheduled_jobs")
public class ScheduledJob {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;

    @Column(name = "run_time", nullable = false)
    private LocalTime runTime;

    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone;

    @Column(name = "next_run_at")
    private OffsetDateTime nextRunAt;

    @Column(name = "overdue_from_date", nullable = false)
    private LocalDate overdueFromDate;

    @Column(name = "updated_by")
    private Long updatedById;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
