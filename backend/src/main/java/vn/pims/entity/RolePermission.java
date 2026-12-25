package vn.pims.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/**
 * Bảng nối role_permissions(role, permission): mỗi dòng là một liên kết vai trò - quyền, lưu bằng hai ID.
 */
@Getter
@Setter
@Entity
@Table(name = "role_permissions")
@IdClass(RolePermissionId.class)
public class RolePermission {
    @Id
    @Column(name = "role", length = 30)
    private String roleCode;

    @Id
    @Column(name = "permission", length = 50)
    private String permissionCode;
}
