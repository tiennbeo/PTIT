package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.pims.entity.Permission;

public interface PermissionRepository extends JpaRepository<Permission, String> {
}
