package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/**
 * Vai trò. Quyền của vai trò nằm ở bảng nối role_permissions (xem {@link RolePermission}), truy vấn qua repository.
 */
@Getter
@Setter
@Entity
@Table(name = "roles")
public class Role {
    @Id
    @Column(name = "code", length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;
}
