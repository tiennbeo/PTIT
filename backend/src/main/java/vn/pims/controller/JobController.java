package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.job.JobAdminService;
import vn.pims.model.Actor;

import java.util.Map;

/**
 * Quản lý job theo lịch. Chỉ ADMIN (JOB_MANAGE); kiểm tra quyền ở service.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class JobController {
    private final JobAdminService service;

    /** Danh sách job: lịch, trạng thái, lần chạy gần nhất/tiếp theo, số lượt đã chạy. */
    @GetMapping("/jobs")
    public Object jobs(@AuthenticationPrincipal Actor a) {
        return service.list(a);
    }

    /** Đổi giờ chạy hằng ngày, bật/tạm dừng; có hiệu lực ngay. */
    @PutMapping("/jobs/{id}")
    public Object update(@AuthenticationPrincipal Actor a, @PathVariable long id, @RequestBody Map<String, Object> b) {
        return service.update(a, id, b);
    }

    /** Chạy ngay: tạo lượt chạy và trả về ngay, xử lý chạy nền. 409 nếu job đang chạy hoặc đang tạm dừng. */
    @PostMapping("/jobs/{id}/run")
    public Object run(@AuthenticationPrincipal Actor a, @PathVariable long id) {
        return service.runNow(a, id);
    }

    /** Lịch sử chạy job, mới nhất trước; lọc theo job, trạng thái, cách kích hoạt, khoảng ngày; phân trang phía server. */
    @GetMapping("/job-runs")
    public Object runs(
            @AuthenticationPrincipal Actor a,
            @RequestParam Map<String, String> filters,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.runs(a, filters, page, size);
    }

    /** Chi tiết một lượt chạy. */
    @GetMapping("/job-runs/{id}")
    public Object runDetail(@AuthenticationPrincipal Actor a, @PathVariable long id) {
        return service.run(a, id);
    }
}
