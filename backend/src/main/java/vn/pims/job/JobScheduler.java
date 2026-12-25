package vn.pims.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.pims.entity.ScheduledJob;
import vn.pims.exception.ApiError;
import vn.pims.repository.ScheduledJobRepository;

import java.time.OffsetDateTime;

/**
 * Bộ lập lịch đọc cấu hình từ PostgreSQL: mỗi chu kỳ kiểm tra các job đang bật đã đến giờ. Vì lịch nằm trong DB nên
 * đổi giờ, tạm dừng hoặc bật lại có hiệu lực ngay sau khi lưu, không cần restart.
 * <p>
 * Nhiều instance: mỗi instance đều chạy vòng này nhưng chỉ một nơi nhận được lượt nhờ cập nhật có điều kiện
 * {@code next_run_at} (compare-and-set), và chỉ số duy nhất một phần ngăn hai lượt RUNNING của cùng job.
 * Lượt bị lỡ (ứng dụng tạm ngừng) chỉ chạy bù một lần, không chạy lại từng lượt đã bỏ lỡ.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class JobScheduler {
    private final ScheduledJobRepository jobs;
    private final JobRunner runner;
    private final JobRunService runService;

    @Value("${app.jobs.enabled:true}")
    private boolean enabled;

    @Value("${app.jobs.stale-minutes:10}")
    private long staleMinutes;

    @Scheduled(fixedDelayString = "${app.jobs.poll-ms:30000}", initialDelayString = "${app.jobs.poll-ms:30000}")
    public void tick() {
        if (!enabled) return;
        try {
            OffsetDateTime now = OffsetDateTime.now();
            int released = runService.interruptStale(now.minusMinutes(staleMinutes), now);
            if (released > 0) log.warn("Đã giải phóng {} lượt chạy bị gián đoạn", released);
            for (ScheduledJob job : jobs.findAll()) {
                if (!Boolean.TRUE.equals(job.getEnabled())) continue;
                OffsetDateTime due = job.getNextRunAt();
                if (due == null) {
                    // Bật mà chưa có lịch: tính lần chạy kế tiếp, không chạy ngay.
                    jobs.initSchedule(job.getId(), JobSchedules.nextAfter(job, now));
                } else if (!due.isAfter(now)) {
                    // Nhận quyền nguyên tử rồi dời lịch sang lần kế tiếp sau hiện tại (bỏ qua các lượt đã lỡ).
                    if (jobs.claim(job.getId(), due, JobSchedules.nextAfter(job, now)) == 1) {
                        try {
                            runner.start(job, "SCHEDULED", null);
                        } catch (ApiError e) {
                            log.warn("Bỏ qua lượt theo lịch của job {}: {}", job.getCode(), e.getMessage());
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            log.error("Lỗi khi kiểm tra lịch job", e);
        }
    }
}
