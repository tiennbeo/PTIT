package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "project_progress_updates")
public class ProjectProgressUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "progress", nullable = false, columnDefinition = "INT CHECK(progress BETWEEN 0 AND 100)")
    private Integer progress;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_by", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime createdAt;

    @PrePersist
    void defaults() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) createdAt = now;
    }
}
