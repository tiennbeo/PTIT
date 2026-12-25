package vn.pims.model;

import vn.pims.exception.ApiError;
import vn.pims.util.Maps;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Người dùng đang đăng nhập. Phạm vi dữ liệu theo vai trò nằm ở các Specification (repository.spec).
 */
public class Actor {
    public final long id, departmentId, teamId;
    public final String role;
    public final int tokenVersion;
    public final Set<String> permissions;
    public final Map<String, Object> profile;

    public Actor(Map<String, Object> row, Set<String> permissions) {
        this.id = Maps.id(row, "id");
        this.departmentId = Maps.id(row, "department_id");
        this.teamId = Maps.id(row, "team_id");
        this.role = (String) row.get("role");
        this.tokenVersion = ((Number) row.get("token_version")).intValue();
        this.permissions = permissions;
        this.profile = new LinkedHashMap<>(row);
        this.profile.remove("token_version");
        this.profile.put("permissions", permissions);
    }

    public void need(String permission) {
        ApiError.require(
                permissions.contains(permission),
                403,
                "Bạn không có quyền thực hiện chức năng này"
        );
    }

    /** Dự án có nằm trong phạm vi của người dùng không (bản kiểm tra tương ứng ProjectSpecs.scope). */
    public boolean canSee(long projectDepartmentId, long projectTeamId, long projectAssigneeId) {
        switch (role) {
            case "ADMIN":
                return true;
            case "LEADER":
                return projectDepartmentId == departmentId;
            case "TEAM_LEADER":
                return projectTeamId != 0 && projectTeamId == teamId;
            default:
                return projectAssigneeId == id;
        }
    }
}
