package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.pims.entity.*;
import vn.pims.exception.ApiError;
import vn.pims.repository.*;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;

/**
 * Kiểm tra liên kết theo ID ở tầng ứng dụng (thay cho FOREIGN KEY): bản ghi đích phải tồn tại, đúng vai trò,
 * đúng Phòng/Nhóm. ID không tồn tại hoặc ngoài phạm vi đều trả cùng một lỗi 404 để không lộ thông tin đối tượng.
 * <p>
 * Thứ tự khóa thống nhất giữa các luồng ghi (tránh deadlock):
 * khóa tài khoản (advisory) → Nhóm → dự án → đầu việc → nhân viên.
 * Các phương thức có "lock/share" phải được gọi trong giao dịch của người gọi.
 */
@Component
@RequiredArgsConstructor
public class LinkGuard {
    private final DepartmentRepository departments;
    private final TeamRepository teams;
    private final UserRepository users;
    private final RoleRepository roles;
    private final CustomerRepository customers;
    private final ProjectRepository projects;
    private final ProjectTaskRepository tasks;

    /** Phòng tồn tại. */
    public Department department(long id) {
        return found(departments.findById(id));
    }

    /** Vai trò tồn tại (liên kết users.role → roles.code). */
    public Role role(String code) {
        return roles.findById(code).orElseThrow(() -> new ApiError(400, "Vai trò không hợp lệ"));
    }

    /** Nhóm đang hoạt động thuộc đúng Phòng; khóa đọc đến hết giao dịch. */
    public Team activeTeam(long team, long department) {
        require(team > 0 && department > 0, 404, ApiError.NOT_FOUND);
        return found(teams.shareActive(team, department));
    }

    /** Khách hàng thuộc đúng Phòng. */
    public Customer customer(long id, long department) {
        return found(customers.findByIdAndDepartmentId(id, department));
    }

    /**
     * Nhân viên đang hoạt động thuộc đúng Nhóm, khóa đọc (hoặc ghi) đến hết giao dịch. Các luồng khóa/chuyển
     * nhân viên khóa ghi cùng bản ghi này rồi mới kiểm tra đầu việc/dự án đang mở nên không xen vào giữa được.
     */
    public User employee(long user, long team, boolean exclusive) {
        require(user > 0, 400, "Cần chọn nhân viên thực hiện");
        return (exclusive ? users.lockEmployee(user, team) : users.shareEmployee(user, team))
                .orElseThrow(() -> new ApiError(400, "Nhân viên phải đang hoạt động trong Nhóm phụ trách dự án"));
    }

    /**
     * Chính sách khi khóa, đổi vai trò hoặc chuyển Nhóm/Phòng một tài khoản: phải bàn giao hết dự án đang phụ trách
     * và đầu việc chưa xong trước. Người gọi phải đã khóa ghi bản ghi tài khoản.
     */
    public void requireReleasable(long userId) {
        require(
                projects.countOpenByAssignee(userId) == 0,
                409,
                "Cần bàn giao hết dự án đang mở trước khi chuyển hoặc khóa nhân viên"
        );
        require(
                tasks.countOpenByAssignee(userId) == 0,
                409,
                "Cần giao lại các đầu việc chưa hoàn thành trước khi chuyển hoặc khóa nhân viên"
        );
    }

    /** Chính sách khi chuyển Phòng/ngừng hoạt động một Nhóm: không còn thành viên và dự án. Người gọi đã khóa ghi Nhóm. */
    public void requireTeamUnused(long teamId) {
        require(
                users.countByTeamId(teamId) + projects.countByTeamIdAndDeletedAtIsNull(teamId) == 0,
                409,
                "Nhóm còn thành viên hoặc dự án, không thể chuyển Phòng/ngừng hoạt động"
        );
    }
}
