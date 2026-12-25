package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "project_delete_requests")
public class ProjectDeleteRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "requested_by", nullable = false)
    private Long requestedById;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "VARCHAR(20) DEFAULT 'PENDING' CHECK(status IN ('PENDING','APPROVED','REJECTED'))"
    )
    private String status;

    @Column(name = "reviewed_by")
    private Long reviewedById;

    @Column(name = "review_note", columnDefinition = "TEXT")
    private String reviewNote;

    @Column(name = "reviewed_at", columnDefinition = "TIMESTAMPTZ")
    private OffsetDateTime reviewedAt;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime createdAt;

    @PrePersist
    void defaults() {
        OffsetDateTime now = OffsetDateTime.now();
        if (status == null) status = "PENDING";
        if (createdAt == null) createdAt = now;
    }
}
