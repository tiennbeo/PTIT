package vn.pims.entity;

import org.hibernate.annotations.Check;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "projects")
@Check(
        constraints = "(start_date<=due_date)" +
                " AND (assignee_id IS NULL OR team_id IS NOT NULL)" +
                " AND ((status='NOT_STARTED' AND progress=0) OR (status='IN_PROGRESS' AND progress BETWEEN 1 AND 99)" +
                " OR (status IN ('PENDING_REVIEW','COMPLETED') AND progress=100) OR status='CANCELLED')"
)
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Mã do database tự sinh (DAxxxxxxxxxxxx).
     */
    @Column(
            name = "code",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "VARCHAR(30) DEFAULT ('DA'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12)))"
    )
    private String code;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "team_id")
    private Long teamId;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(
            name = "priority",
            nullable = false,
            columnDefinition = "VARCHAR(20) DEFAULT 'MEDIUM' CHECK(priority IN ('LOW','MEDIUM','HIGH','URGENT'))"
    )
    private String priority;

    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "VARCHAR(30) DEFAULT 'NOT_STARTED' CHECK(status IN ('NOT_STARTED','IN_PROGRESS','PENDING_REVIEW','COMPLETED','CANCELLED'))"
    )
    private String status;

    @Column(
            name = "progress",
            nullable = false,
            columnDefinition = "INT DEFAULT 0 CHECK(progress BETWEEN 0 AND 100)"
    )
    private Integer progress;

    @Column(name = "created_by", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at", columnDefinition = "TIMESTAMPTZ")
    private OffsetDateTime deletedAt;

    @Column(name = "deleted_by")
    private Long deletedById;

    @Column(name = "delete_reason", columnDefinition = "TEXT")
    private String deleteReason;

    @Column(name = "version", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private Long version;

    @PrePersist
    void defaults() {
        OffsetDateTime now = OffsetDateTime.now();
        if (status == null) status = "NOT_STARTED";
        if (progress == null) progress = 0;
        if (priority == null) priority = "MEDIUM";
        if (version == null) version = 0L;
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }
}
