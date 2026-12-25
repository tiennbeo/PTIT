package vn.pims.service;

import static vn.pims.exception.ApiError.require;

/**
 * Quy tắc thuần (không truy cập DB) cho đầu việc và tiến độ dự án tính từ checklist.
 */
public final class TaskRules {
    private TaskRules() {
    }

    /**
     * TODO = 0%, IN_PROGRESS = 1–99%, DONE = 100%.
     */
    public static String statusFor(int progress) {
        require(progress >= 0 && progress <= 100, 400, "Tiến độ phải từ 0 đến 100");
        return progress == 0 ? "TODO" : progress == 100 ? "DONE" : "IN_PROGRESS";
    }

    /**
     * Trạng thái do client gửi (nếu có) phải khớp với phần trăm.
     */
    public static void matches(String status, int progress) {
        require(
                status.equals(statusFor(progress)),
                400,
                "Trạng thái không khớp với tiến độ (TODO=0%, IN_PROGRESS=1–99%, DONE=100%)"
        );
    }

    /**
     * floor(100 × done / total); chưa có đầu việc thì 0.
     */
    public static int projectProgress(long done, long total) {
        return total <= 0 ? 0 : (int) (done * 100 / total);
    }

    /**
     * Trạng thái dự án khi checklist có ít nhất một đầu việc.
     * Tất cả DONE: chờ Trưởng nhóm kiểm tra. 0%: chưa bắt đầu (ràng buộc DB: IN_PROGRESS cần 1–99%).
     */
    public static String projectStatus(long done, long total) {
        require(total > 0, 400, "Dự án chưa có đầu việc");
        if (done == total) return "PENDING_REVIEW";
        return projectProgress(done, total) == 0 ? "NOT_STARTED" : "IN_PROGRESS";
    }
}
