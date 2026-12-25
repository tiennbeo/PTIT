package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.model.Actor;
import vn.pims.util.Maps;
import vn.pims.service.OrganizationService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class OrganizationController {

    private final OrganizationService service;


    /** Dữ liệu danh mục cho các ô chọn trên giao diện (Phòng, Nhóm, nhân viên) theo phạm vi người dùng. */
    @GetMapping("/options")
    public Object options(@AuthenticationPrincipal Actor a) {
        return service.options(a);
    }

    /** Màn hình Phòng & Nhóm: Nhóm kèm Trưởng nhóm và số thành viên; tìm theo tên, phân trang phía server. Quyền ORG_MANAGE. */
    @GetMapping("/teams")
    public Object teamPage(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.teamPage(a, q, page, size);
    }

    /** Danh sách Phòng kèm số Nhóm; tìm theo tên, phân trang phía server. Quyền ORG_MANAGE. */
    @GetMapping("/departments")
    public Object departmentPage(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.departmentPage(a, q, page, size);
    }

    /** Thành viên mọi Nhóm; tìm theo họ tên, phân trang phía server. Quyền ORG_MANAGE. */
    @GetMapping("/members")
    public Object memberPage(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.memberPage(a, q, page, size);
    }

    /** Danh sách tài khoản, có tìm kiếm và phân trang. Quyền USER_MANAGE. */
    @GetMapping("/users")
    public Object users(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.users(a, q, page, size);
    }

    /** Tạo tài khoản mới (vai trò, Phòng, Nhóm). Quyền USER_MANAGE. */
    @PostMapping("/users")
    public Object createUser(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        return service.saveUser(a, null, b);
    }

    /** Sửa tài khoản, gồm đổi vai trò, Nhóm hoặc khóa/mở tài khoản. Quyền USER_MANAGE. */
    @PutMapping("/users/{id}")
    public Object updateUser(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.saveUser(a, id, b);
    }

    /** Quản trị đặt lại mật khẩu cho một tài khoản. Quyền USER_MANAGE. */
    @PostMapping("/users/{id}/reset-password")
    public Object reset(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.resetPassword(a, id, b);
        return Maps.params("message", "Đã đặt lại mật khẩu");
    }

    /** Tạo Phòng mới. Quyền ORG_MANAGE. */
    @PostMapping("/departments")
    public Object department(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        return service.department(a, b);
    }

    /** Tạo Nhóm mới trong một Phòng. Quyền ORG_MANAGE. */
    @PostMapping("/teams")
    public Object team(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        return service.team(a, null, b);
    }

    /** Sửa tên hoặc bật/tắt hoạt động của Nhóm. Quyền ORG_MANAGE. */
    @PutMapping("/teams/{id}")
    public Object team(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.team(a, id, b);
    }

    /** Xem ma trận quyền theo vai trò. Quyền PERMISSION_MANAGE. */
    @GetMapping("/permissions")
    public Object permissions(@AuthenticationPrincipal Actor a) {
        return service.permissions(a);
    }

    /** Lưu danh sách quyền của một vai trò. Quyền PERMISSION_MANAGE. */
    @PutMapping("/roles/{role}/permissions")
    public Object permissions(
            @AuthenticationPrincipal Actor a,
            @PathVariable String role,
            @RequestBody Map<String, Object> b
    ) {
        service.permissions(a, role, b);
        return Maps.params("message", "Đã lưu phân quyền");
    }

    /** Xem nhật ký thao tác hệ thống (ai làm gì, lúc nào), có tìm kiếm và phân trang. Quyền AUDIT_VIEW. */
    @GetMapping("/audit-logs")
    public Object logs(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.logs(a, q, page, size);
    }
}
