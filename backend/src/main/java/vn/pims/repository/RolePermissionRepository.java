package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.RolePermission;
import vn.pims.entity.RolePermissionId;

import java.util.List;

/** Liên kết vai trò - quyền (bảng nối role_permissions), mỗi dòng gồm hai ID. */
public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
    @Query("select rp.permissionCode from RolePermission rp where rp.roleCode = :role")
    List<String> permissionCodes(@Param("role") String role);

    @Modifying(flushAutomatically = true)
    @Query("delete from RolePermission rp where rp.roleCode = :role")
    int deleteByRole(@Param("role") String role);
}
