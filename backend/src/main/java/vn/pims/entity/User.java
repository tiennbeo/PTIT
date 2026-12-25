package vn.pims.entity;

import org.hibernate.annotations.Check;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "users")
@Check(
        constraints = "(role='ADMIN' OR department_id IS NOT NULL) AND (role NOT IN ('TEAM_LEADER','EMPLOYEE') OR team_id IS NOT NULL)"
)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, length = 60)
    private String username;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "role", nullable = false, length = 30)
    private String roleCode;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "team_id")
    private Long teamId;

    /** Định danh nhận Zalo (tùy chọn), tách riêng với email/số điện thoại liên hệ. */
    @Column(name = "zalo_id", length = 64)
    private String zaloId;

    @Column(name = "active", nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean active;

    @Column(name = "token_version", nullable = false, columnDefinition = "INT DEFAULT 0")
    private Integer tokenVersion;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime createdAt;

    @PrePersist
    void defaults() {
        OffsetDateTime now = OffsetDateTime.now();
        if (active == null) active = true;
        if (tokenVersion == null) tokenVersion = 0;
        if (createdAt == null) createdAt = now;
    }
}
