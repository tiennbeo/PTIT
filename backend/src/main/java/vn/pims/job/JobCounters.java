package vn.pims.job;

import lombok.Getter;
import vn.pims.service.DispatchResult;

/**
 * Số liệu có cấu trúc của một lượt chạy. Đối tượng được quét (dự án/đầu việc) khác với thông báo theo kênh:
 * một đầu việc báo cho hai người qua chuông và Email tạo hai chuông và hai dòng Email.
 */
@Getter
public final class JobCounters {
    int scannedProjects, scannedTasks, eligible, inApp, emailSimulated, emailSkipped, zaloSimulated, zaloSkipped, errors;

    public void scanned(int projects, int tasks) {
        scannedProjects = projects;
        scannedTasks = tasks;
    }

    /** Một đối tượng khớp mốc nhắc và đã được xử lý (có thể tạo 0 thông báo nếu đã gửi trước đó). */
    public void processed(DispatchResult r) {
        eligible++;
        inApp += r.getInApp();
        emailSimulated += r.getEmailSimulated();
        emailSkipped += r.getEmailSkipped();
        zaloSimulated += r.getZaloSimulated();
        zaloSkipped += r.getZaloSkipped();
    }

    public void error() {
        errors++;
    }

    /** SUCCESS khi không lỗi; PARTIAL_SUCCESS khi còn đối tượng xử lý được; FAILED khi mọi đối tượng đều lỗi. */
    String status() {
        if (errors == 0) return "SUCCESS";
        return eligible > errors ? "PARTIAL_SUCCESS" : "FAILED";
    }
}
