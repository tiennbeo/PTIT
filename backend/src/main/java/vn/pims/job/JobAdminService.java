package vn.pims.job;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.ScheduledJob;
import vn.pims.entity.ScheduledJobRun;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.repository.ScheduledJobRepository;
import vn.pims.repository.ScheduledJobRunRepository;
import vn.pims.repository.spec.JobRunSpecs;
import vn.pims.service.Audit;
import vn.pims.service.Lookup;
import vn.pims.service.Lookups;
import vn.pims.service.Views;
import vn.pims.util.Paging;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

/**
 * API quản trị job: xem, chỉnh lịch, bật/tạm dừng, chạy ngay và xem lịch sử. Chỉ ADMIN (quyền JOB_MANAGE).
 */
@Service
@RequiredArgsConstructor
public class JobAdminService {
    private static final java.util.regex.Pattern TIME = java.util.regex.Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    private final ScheduledJobRepository jobs;
    private final ScheduledJobRunRepository runs;
    private final JobRegistry registry;
    private final JobRunner runner;
    private final Lookups lookups;
    private final Audit audit;

    // ---------- Job ----------

    @Transactional(readOnly = true)
    public Object list(Actor a) {
        a.need("JOB_MANAGE");
        return jobs.findAll(Sort.by("id")).stream().map(this::view).collect(Collectors.toList());
    }

    private Map<String, Object> view(ScheduledJob j) {
        String handler = registry.className(j.getCode());
        ScheduledJobRun last = runs.findFirstByJobIdOrderByIdDesc(j.getId()).orElse(null);
        ScheduledJobRun running = runs.findFirstByJobIdAndStatus(j.getId(), "RUNNING").orElse(null);
        boolean enabled = Boolean.TRUE.equals(j.getEnabled());
        return params(
                "id", j.getId(),
                "code", j.getCode(),
                "name", j.getName(),
                "description", j.getDescription(),
                "handler_class", handler,
                "registered", handler != null,
                "enabled", enabled,
                "run_time", j.getRunTime().toString().substring(0, 5),
                "timezone", j.getTimezone(),
                "schedule_text", "Hằng ngày lúc " + j.getRunTime().toString().substring(0, 5) + " (" + j.getTimezone() + ")",
                // Tạm dừng: không có lần chạy tiếp theo. Nếu đang bật mà chưa tính xong thì null (bộ lập lịch tính ở chu kỳ kế tiếp).
                "next_run_at", enabled ? Views.ts(j.getNextRunAt()) : null,
                "paused", !enabled,
                "overdue_from_date", j.getOverdueFromDate().toString(),
                "last_run_at", last == null ? null : Views.ts(last.getStartedAt()),
                "last_status", last == null ? null : last.getStatus(),
                "started_count", runs.countByJobId(j.getId()),
                "success_count", runs.countByJobIdAndStatus(j.getId(), "SUCCESS"),
                "partial_count", runs.countByJobIdAndStatus(j.getId(), "PARTIAL_SUCCESS"),
                "failed_count", runs.countByJobIdAndStatus(j.getId(), "FAILED"),
                "running", running != null,
                "running_run_id", running == null ? null : running.getId()
        );
    }

    /** Đổi giờ chạy hằng ngày, bật/tạm dừng, ngày bắt đầu áp dụng cảnh báo quá hạn. Có hiệu lực ngay, không cần restart. */
    @Transactional
    public Object update(Actor a, long id, Map<String, Object> b) {
        a.need("JOB_MANAGE");
        ScheduledJob j = found(jobs.lockById(id));
        require(b.get("enabled") instanceof Boolean, 400, "Cần chọn bật hoặc tạm dừng job");
        boolean enabled = (Boolean) b.get("enabled");
        Object rawTime = b.get("run_time");
        require(rawTime instanceof String && TIME.matcher((String) rawTime).matches(), 400, "Giờ chạy phải có dạng HH:mm (00:00 đến 23:59)");
        LocalTime time = LocalTime.parse((String) rawTime);
        LocalDate from = j.getOverdueFromDate();
        if (b.get("overdue_from_date") != null) {
            try {
                from = LocalDate.parse(String.valueOf(b.get("overdue_from_date")));
            } catch (java.time.format.DateTimeParseException e) {
                throw new ApiError(400, "Ngày áp dụng cảnh báo quá hạn không hợp lệ");
            }
        }
        boolean wasEnabled = Boolean.TRUE.equals(j.getEnabled());
        boolean timeChanged = !time.equals(j.getRunTime());
        j.setEnabled(enabled);
        j.setRunTime(time);
        j.setOverdueFromDate(from);
        j.setUpdatedById(a.id);
        j.setUpdatedAt(OffsetDateTime.now());
        if (!enabled) j.setNextRunAt(null);
        else if (!wasEnabled || timeChanged || j.getNextRunAt() == null) j.setNextRunAt(JobSchedules.nextAfter(j, OffsetDateTime.now()));
        jobs.saveAndFlush(j);
        audit.log(a, "UPDATE_JOB", "JOB", j.getId(), j.getCode() + ": " + (enabled ? "bật" : "tạm dừng") + " lúc " + time + ", quá hạn từ " + from);
        return view(j);
    }

    /**
     * Chạy ngay: tạo lượt MANUAL rồi trả về ngay (xử lý chạy nền). Chỉ khi job đang bật; không đổi lịch tự động.
     * Từ chối nếu job đang có một lượt chạy.
     */
    public Object runNow(Actor a, long id) {
        a.need("JOB_MANAGE");
        ScheduledJob j = found(jobs.findById(id));
        require(Boolean.TRUE.equals(j.getEnabled()), 409, "Job đang tạm dừng, hãy bật lại trước khi chạy ngay");
        ScheduledJobRun run = runner.start(j, "MANUAL", a.id);
        audit.log(a, "RUN_JOB", "JOB", j.getId(), j.getCode() + " lượt " + run.getId());
        return runView(run, lookups.builder().user(a.id).build());
    }

    // ---------- Lịch sử chạy ----------

    @Transactional(readOnly = true)
    public Object runs(Actor a, Map<String, String> f, int page, int size) {
        a.need("JOB_MANAGE");
        String status = f.getOrDefault("status", ""), trigger = f.getOrDefault("trigger", "");
        require(status.isEmpty() || Arrays.asList("RUNNING", "SUCCESS", "PARTIAL_SUCCESS", "FAILED").contains(status), 400, "Trạng thái không hợp lệ");
        require(trigger.isEmpty() || Arrays.asList("SCHEDULED", "MANUAL").contains(trigger), 400, "Cách kích hoạt không hợp lệ");
        Long jobId = f.getOrDefault("job", "").isEmpty() ? null : Long.parseLong(f.get("job"));
        LocalDate from = date(f.get("from")), to = date(f.get("to"));
        if (from != null && to != null) require(!from.isAfter(to), 400, "Khoảng ngày không hợp lệ");
        Page<ScheduledJobRun> result = runs.findAll(
                JobRunSpecs.filter(jobId, status, trigger, from, to),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"))
        );
        Lookups.Builder nb = lookups.builder();
        result.getContent().forEach(r -> nb.user(r.getTriggeredById()));
        Lookup names = nb.build();
        List<Map<String, Object>> items = result.getContent().stream().map(r -> runView(r, names)).collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public Object run(Actor a, long id) {
        a.need("JOB_MANAGE");
        ScheduledJobRun r = found(runs.findById(id));
        return runView(r, lookups.builder().user(r.getTriggeredById()).build());
    }

    private static Map<String, Object> runView(ScheduledJobRun r, Lookup names) {
        OffsetDateTime end = r.getFinishedAt();
        Long seconds = end == null ? null : Duration.between(r.getStartedAt(), end).getSeconds();
        return params(
                "id", r.getId(),
                "job_id", r.getJobId(),
                "job_code", r.getJobCode(),
                "job_name", r.getJobName(),
                "handler_class", r.getHandlerClass(),
                "trigger_type", r.getTriggerType(),
                "triggered_by", r.getTriggeredById(),
                "triggered_by_name", names.user(r.getTriggeredById()),
                "status", r.getStatus(),
                "started_at", Views.ts(r.getStartedAt()),
                "finished_at", Views.ts(r.getFinishedAt()),
                "duration_seconds", seconds,
                "message", r.getMessage(),
                "error_message", r.getErrorMessage(),
                "scanned_projects", r.getScannedProjects(),
                "scanned_tasks", r.getScannedTasks(),
                "eligible_count", r.getEligibleCount(),
                "in_app_created", r.getInAppCreated(),
                "email_simulated", r.getEmailSimulated(),
                "email_skipped", r.getEmailSkipped(),
                "zalo_simulated", r.getZaloSimulated(),
                "zalo_skipped", r.getZaloSkipped(),
                "skipped_total", r.getEmailSkipped() + r.getZaloSkipped(),
                "error_count", r.getErrorCount()
        );
    }

    private static LocalDate date(String v) {
        return v == null || v.isEmpty() ? null : LocalDate.parse(v);
    }
}
