package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.pims.entity.ProjectTaskAttachment;
import vn.pims.model.Actor;
import vn.pims.util.Maps;
import vn.pims.service.TaskService;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class TaskController {
    private final TaskService service;


    /** Công việc được giao cho người đăng nhập (mục "Công việc được giao" ở trang chủ); scope=open|done|all, có phân trang. */
    @GetMapping("/tasks/mine")
    public Object mine(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "open") String scope,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.myTasks(a, scope, page, size);
    }

    /** Checklist đầu việc của dự án kèm số việc hoàn thành/tổng và cờ can_assign. Nhân viên chỉ thấy việc của mình. */
    @GetMapping("/projects/{id}/tasks")
    public Object projectTasks(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.projectTasks(a, id, page, size);
    }

    /** Nhân viên hợp lệ để giao việc (đang hoạt động trong Nhóm của dự án). Chỉ Trưởng nhóm của dự án. */
    @GetMapping("/projects/{id}/task-assignees")
    public Object assignees(@AuthenticationPrincipal Actor a, @PathVariable long id) {
        return service.assignees(a, id);
    }

    /** Trưởng nhóm tạo và giao đầu việc; ghi lịch sử và tính lại tiến độ dự án. */
    @PostMapping("/projects/{id}/tasks")
    public Object create(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        return service.create(a, id, b);
    }

    /** Chi tiết đầu việc: thông tin, bình luận, tệp, lịch sử hoạt động và các cờ quyền thao tác (can_update, can_reassign...). */
    @GetMapping("/tasks/{id}")
    public Object detail(@AuthenticationPrincipal Actor a, @PathVariable long id) {
        return service.detail(a, id);
    }

    /** Người phụ trách cập nhật phần trăm; trạng thái suy ra theo 0 = TODO, 1-99 = IN_PROGRESS, 100 = DONE; tính lại tiến độ dự án. */
    @PostMapping("/tasks/{id}/progress")
    public Object progress(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.progress(a, id, b);
        return ok();
    }

    /** Trưởng nhóm giao lại đầu việc chưa xong cho nhân viên khác; lưu người cũ, người mới, thời điểm bàn giao. */
    @PostMapping("/tasks/{id}/reassign")
    public Object reassign(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.reassign(a, id, b);
        return ok();
    }

    /** Trưởng nhóm mở lại đầu việc đã DONE (về 99%); tiến độ dự án có thể giảm. */
    @PostMapping("/tasks/{id}/reopen")
    public Object reopen(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.reopen(a, id, b);
        return ok();
    }

    /** Thêm bình luận (người phụ trách hoặc Trưởng nhóm). */
    @PostMapping("/tasks/{id}/comments")
    public Object comment(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestBody Map<String, Object> b
    ) {
        service.comment(a, id, b);
        return ok();
    }

    /** Tải tệp đính kèm lên (multipart); kiểm tra loại tệp, dung lượng và lưu ngoài vùng public. */
    @PostMapping(value = "/tasks/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object attach(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @RequestParam("file") MultipartFile file
    ) {
        return service.attach(a, id, file);
    }

    /** Tải tệp đính kèm; kiểm tra quyền xem đầu việc trước khi trả tệp. */
    @GetMapping("/tasks/{id}/attachments/{fileId}")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal Actor a,
            @PathVariable long id,
            @PathVariable long fileId
    ) {
        ProjectTaskAttachment f = service.attachment(a, id, fileId);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(f.getOriginalName(), StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .contentType(MediaType.parseMediaType(f.getContentType()))
                .body(service.open(f));
    }

    private Object ok() {
        return Maps.params("message", "Đã cập nhật thành công");
    }
}
