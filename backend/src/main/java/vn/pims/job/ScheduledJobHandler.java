package vn.pims.job;

/**
 * Handler của một job theo lịch. Các handler là bean Spring được đăng ký theo mã job ({@link #code()}) trong
 * {@link JobRegistry}; mã job trong DB chỉ ánh xạ tới handler đã đăng ký, không bao giờ tới tên class do người dùng nhập.
 */
public interface ScheduledJobHandler {
    /** Mã job cố định, trùng cột scheduled_jobs.code. */
    String code();

    /**
     * Thực thi một lượt. Cập nhật {@link JobContext#counters} và gọi {@link JobContext#checkpoint()} sau mỗi lô đã xác nhận.
     * Lỗi từng đối tượng nên được đếm vào errors thay vì ném ra; ném lỗi nghĩa là cả lượt thất bại.
     *
     * @return thông điệp tóm tắt ngắn
     */
    String run(JobContext ctx) throws Exception;
}
