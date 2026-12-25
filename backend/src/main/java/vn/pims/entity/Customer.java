package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Mã do database tự sinh (KHxxxxxxxxxxxx).
     */
    @Column(
            name = "code",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "VARCHAR(30) DEFAULT ('KH'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12)))"
    )
    private String code;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "contact_name", nullable = false, length = 150)
    private String contactName;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "created_by", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMPTZ DEFAULT now()")
    private OffsetDateTime updatedAt;

    @Column(name = "version", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private Long version;

    @PrePersist
    void defaults() {
        OffsetDateTime now = OffsetDateTime.now();
        if (version == null) version = 0L;
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }
}
