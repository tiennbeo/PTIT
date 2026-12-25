package vn.pims.job;

import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import vn.pims.entity.ScheduledJob;
import vn.pims.entity.ScheduledJobRun;
import vn.pims.exception.ApiError;
import vn.pims.repository.ScheduledJobRepository;

import javax.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bắt đầu và thực thi một lượt job. Tạo lượt RUNNING (nhận quyền chạy nguyên tử trong DB) rồi trả về ngay;
 * phần xử lý chạy ở luồng nền nên request "Chạy ngay" không phải chờ.
 */
@Log4j2
@Component
public class JobRunner {
    /** Định danh instance này, để giải phóng đúng các lượt của mình khi dừng êm. */
    static final String RUNNER_ID = "pims-" + UUID.randomUUID().toString().substring(0, 8);

    private final JobRegistry registry;
    private final JobRunService runService;
    private final ScheduledJobRepository jobs;
    private final AtomicInteger threads = new AtomicInteger();
    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "pims-job-" + threads.incrementAndGet());
        t.setDaemon(true);
        return t;
    });

    public JobRunner(JobRegistry registry, JobRunService runService, ScheduledJobRepository jobs) {
        this.registry = registry;
        this.runService = runService;
        this.jobs = jobs;
    }

    /**
     * @throws ApiError 409 nếu job chưa có handler hoặc đang có một lượt RUNNING
     */
    public ScheduledJobRun start(ScheduledJob job, String trigger, Long userId) {
        ScheduledJobHandler handler = registry.handler(job.getCode());
        if (handler == null) throw new ApiError(409, "Job chưa có handler được đăng ký");
        ScheduledJobRun run;
        try {
            run = runService.create(job, registry.className(job.getCode()), trigger, userId, RUNNER_ID);
        } catch (DataIntegrityViolationException e) {
            throw new ApiError(409, "Job đang có một lượt chạy. Hãy chờ lượt đó kết thúc.");
        }
        long runId = run.getId(), jobId = job.getId();
        log.info("Bắt đầu lượt chạy {} của job {} ({})", runId, job.getCode(), trigger);
        executor.execute(() -> execute(runId, jobId, handler));
        return run;
    }

    private void execute(long runId, long jobId, ScheduledJobHandler handler) {
        JobCounters counters = new JobCounters();
        String status, message = null, error = null;
        try {
            ScheduledJob job = jobs.findById(jobId).orElseThrow(() -> new IllegalStateException("Job không còn tồn tại"));
            message = handler.run(new JobContext(runId, job, counters, () -> runService.checkpoint(runId, counters)));
            status = counters.status();
            if (status.equals("FAILED")) error = "Mọi đối tượng cần xử lý đều lỗi";
            else if (status.equals("PARTIAL_SUCCESS")) error = counters.getErrors() + " đối tượng lỗi, các đối tượng còn lại đã xử lý";
        } catch (Throwable e) {
            // Chi tiết (kể cả stack trace) chỉ ghi log máy chủ; lịch sử chỉ có thông báo ngắn không lộ nội bộ.
            log.error("Lượt chạy {} thất bại", runId, e);
            status = "FAILED";
            error = "Job gặp lỗi khi xử lý (" + e.getClass().getSimpleName() + ")";
        }
        try {
            runService.finish(runId, counters, status, message, error);
            log.info("Kết thúc lượt chạy {}: {}", runId, status);
        } catch (Throwable e) {
            log.error("Không ghi được kết quả lượt chạy {}", runId, e);
        }
    }

    /** Dừng êm: giải phóng quyền chạy của các lượt do instance này đang giữ. */
    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
        try {
            int released = runService.interruptOwn(RUNNER_ID);
            if (released > 0) log.warn("Đã giải phóng {} lượt chạy dở khi dừng ứng dụng", released);
        } catch (RuntimeException e) {
            log.warn("Không giải phóng được lượt chạy dở: {}", e.toString());
        }
    }
}
