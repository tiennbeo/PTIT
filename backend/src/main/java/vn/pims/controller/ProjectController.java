package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.model.Actor;
import vn.pims.util.Maps;
import vn.pims.service.ProjectService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ProjectController {

    private final ProjectService service;


    /** Danh sách dự án trong phạm vi người dùng (Phòng, Nhóm hoặc phụ trách), có lọc, sắp xếp và phân trang. */
    @GetMapping("/projects")
    public Object list(
            @AuthenticationPrincipal Actor a,
            @RequestParam Map<String, String> filters,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.list(a, filters, page, size);
    }

    /** Chi tiết dự án kèm lịch sử tiến độ và lịch sử phân công. */
    @GetMapping("/projects/{id}")
    public Object detail(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id
    ) {
        return service.detail(a, id);
    }

    /** Lịch sử tiến độ của dự án, mới nhất trước; phân trang phía server. */
    @GetMapping("/projects/{id}/updates")
    public Object updates(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.progressHistory(a, id, page, size);
    }

    /** Lịch sử phân công của dự án, mới nhất trước; phân trang phía server. */
    @GetMapping("/projects/{id}/assignments")
    public Object assignments(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.assignmentHistory(a, id, page, size);
    }

    /** Tạo dự án: Ban lãnh đạo tạo ở cấp Phòng, Trưởng nhóm tạo cho Nhóm mình. */
    @PostMapping("/projects")
    public Object create(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        return service.save(a, null, b);
    }

    /** Sửa thông tin dự án (tên, khách hàng, ngày, ưu tiên, mô tả); kiểm tra version. */
    @PutMapping("/projects/{id}")
    public Object edit(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.save(a, id, b);
    }

    /** Phân công: Ban lãnh đạo giao dự án cho Nhóm, Trưởng nhóm giao cho nhân viên phụ trách dự án. */
    @PostMapping("/projects/{id}/assign")
    public Object assign(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.assign(a, id, b);
        return ok();
    }

    /** Đã khóa: tiến độ dự án tính tự động từ đầu việc, endpoint trả 409. Dùng /tasks/{id}/progress thay thế. */
    @PostMapping("/projects/{id}/progress")
    public Object progress(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.progress(a, id, b);
        return ok();
    }

    /** Trưởng nhóm kiểm tra dự án chờ kiểm tra: xác nhận hoàn thành, hoặc trả lại kèm danh sách đầu việc cần mở lại. */
    @PostMapping("/projects/{id}/review")
    public Object review(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.review(a, id, b);
        return ok();
    }

    /** Hủy dự án kèm lý do; giữ nguyên phần trăm hiện có. */
    @PostMapping("/projects/{id}/cancel")
    public Object cancel(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.cancel(a, id, b);
        return ok();
    }

    /** Người phụ trách gửi yêu cầu xóa dự án để Trưởng nhóm duyệt. */
    @PostMapping("/projects/{id}/delete-requests")
    public Object request(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.requestDelete(a, id, b);
    }

    /** Danh sách yêu cầu xóa (Trưởng nhóm thấy của Nhóm, nhân viên thấy của mình), lọc theo trạng thái. */
    @GetMapping("/delete-requests")
    public Object requests(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.requests(a, status, page, size);
    }

    /** Trưởng nhóm chấp thuận (xóa mềm dự án) hoặc từ chối yêu cầu xóa. */
    @PostMapping("/delete-requests/{id}/decision")
    public Object decide(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.decide(a, id, b);
        return ok();
    }

    private Object ok() {
        return Maps.params("message", "Đã cập nhật thành công");
    }
}
