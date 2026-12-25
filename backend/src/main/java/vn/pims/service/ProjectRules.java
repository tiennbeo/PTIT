package vn.pims.service;

import static vn.pims.exception.ApiError.require;

public final class ProjectRules {

    private ProjectRules() {
    }

    public static String progress(String current, int value) {
        require(
                current.equals("NOT_STARTED") || current.equals("IN_PROGRESS"),
                409,
                "Dự án không ở trạng thái cho phép cập nhật"
        );
        require(
                value >= 1 && value <= 100,
                400,
                "Tiến độ phải từ 1 đến 100 khi bắt đầu xử lý"
        );
        return value == 100 ? "PENDING_REVIEW" : "IN_PROGRESS";
    }

    public static String review(String current, boolean accepted, int progress) {
        require(current.equals("PENDING_REVIEW"), 409, "Dự án chưa chờ kiểm tra");
        require(
                accepted || (progress >= 1 && progress <= 99),
                400,
                "Khi trả lại, tiến độ phải từ 1 đến 99"
        );
        return accepted ? "COMPLETED" : "IN_PROGRESS";
    }
}
