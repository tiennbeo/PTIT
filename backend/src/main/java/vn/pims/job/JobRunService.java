package vn.pims.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.ScheduledJob;
import vn.pims.entity.ScheduledJobRun;
import vn.pims.repository.ScheduledJobRunRepository;

import java.time.OffsetDateTime;

import static vn.pims.exception.ApiError.found;

/**
 * Ghi lịch sử lượt chạy; mỗi phương thức là một giao dịch riêng nên số liệu đã checkpoint không mất khi lượt chạy lỗi.
 */
@Service
@RequiredArgsConstructor
public class JobRunService {
    private final ScheduledJobRunRepository runs;

    /**
     * Tạo lượt RUNNING. Chỉ số duy nhất một phần (job_id, status = RUNNING) bảo đảm mỗi job chỉ có một lượt đang chạy:
     * lượt thứ hai (từ instance khác hoặc yêu cầu đồng thời) nhận DataIntegrityViolationException.
     */
    @Transactional
    public ScheduledJobRun create(ScheduledJob job, String handlerClass, String trigger, Long userId, String runner) {
        ScheduledJobRun r = new ScheduledJobRun();
        OffsetDateTime now = OffsetDateTime.now();
        r.setJobId(job.getId());
        r.setJobCode(job.getCode());
        r.setJobName(job.getName());
        r.setHandlerClass(handlerClass);
        r.setTriggerType(trigger);
        r.setTriggeredById(userId);
        r.setStatus("RUNNING");
        r.setRunner(runner);
        r.setStartedAt(now);
        r.setHeartbeatAt(now);
        return runs.saveAndFlush(r);
    }

    @Transactional
    public void checkpoint(long runId, JobCounters c) {
        ScheduledJobRun r = found(runs.findById(runId));
        apply(r, c);
        r.setHeartbeatAt(OffsetDateTime.now());
    }

    @Transactional
    public void finish(long runId, JobCounters c, String status, String message, String error) {
        ScheduledJobRun r = found(runs.findById(runId));
        // Lượt đã bị đánh dấu gián đoạn (heartbeat quá hạn) thì không ghi đè.
        if (!"RUNNING".equals(r.getStatus())) return;
        apply(r, c);
        r.setStatus(status);
        r.setMessage(message == null ? null : cut(message, 500));
        r.setErrorMessage(error == null ? null : cut(error, 300));
        r.setFinishedAt(OffsetDateTime.now());
        r.setHeartbeatAt(r.getFinishedAt());
    }

    @Transactional
    public int interruptStale(OffsetDateTime cutoff, OffsetDateTime now) {
        return runs.interruptStale(cutoff, now, "Lượt chạy bị gián đoạn (ứng dụng dừng hoặc không còn phản hồi)");
    }

    @Transactional
    public int interruptOwn(String runner) {
        return runs.interruptOwn(runner, OffsetDateTime.now(), "Lượt chạy bị gián đoạn vì ứng dụng dừng");
    }

    private static void apply(ScheduledJobRun r, JobCounters c) {
        r.setScannedProjects(c.getScannedProjects());
        r.setScannedTasks(c.getScannedTasks());
        r.setEligibleCount(c.getEligible());
        r.setInAppCreated(c.getInApp());
        r.setEmailSimulated(c.getEmailSimulated());
        r.setEmailSkipped(c.getEmailSkipped());
        r.setZaloSimulated(c.getZaloSimulated());
        r.setZaloSkipped(c.getZaloSkipped());
        r.setErrorCount(c.getErrors());
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
