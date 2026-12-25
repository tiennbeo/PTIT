package vn.pims.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import vn.pims.entity.NotificationRule;
import vn.pims.repository.NotificationRuleRepository;
import vn.pims.repository.ProjectRepository;
import vn.pims.repository.ProjectTaskRepository;
import vn.pims.service.DispatchResult;
import vn.pims.service.NotificationCatalog.Event;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * Job DUE_DATE_REMINDER: quét hạn của dự án và đầu việc theo ngày lịch (múi giờ của job), gửi nhắc trước hạn, đến hạn
 * hôm nay và cảnh báo quá hạn qua cơ chế thông báo hiện có (chuông, Email/Zalo mô phỏng).
 * Quét theo lô theo ID tăng dần; mỗi lô được commit trước khi ghi số liệu nên lượt lỗi giữa chừng chạy lại không gửi trùng.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class DueDateReminderJob implements ScheduledJobHandler {
    public static final String CODE = "DUE_DATE_REMINDER";
    private static final int BATCH = 100;

    private final NotificationRuleRepository rules;
    private final ProjectRepository projects;
    private final ProjectTaskRepository tasks;
    private final DueDateProcessor processor;

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String run(JobContext ctx) {
        LocalDate today = LocalDate.now(ZoneId.of(ctx.job.getTimezone()));
        Map<String, NotificationRule> byCode = rules.findAllById(
                Arrays.stream(Event.values()).filter(e -> e.name().contains("DUE") || e.name().endsWith("OVERDUE")).map(Enum::name).collect(Collectors.toList())
        ).stream().collect(Collectors.toMap(NotificationRule::getEventCode, r -> r));
        DueConfig projectCfg = new DueConfig(Event.PROJECT_DUE_SOON, Event.PROJECT_DUE_TODAY, Event.PROJECT_OVERDUE, byCode, ctx.job.getOverdueFromDate());
        DueConfig taskCfg = new DueConfig(Event.TASK_DUE_SOON, Event.TASK_DUE_TODAY, Event.TASK_OVERDUE, byCode, ctx.job.getOverdueFromDate());
        if (!projectCfg.any() && !taskCfg.any()) return "Không có loại nhắc hạn nào đang bật.";

        ctx.counters.scanned((int) projects.countOpen(), (int) tasks.countOpenWithDue());
        ctx.checkpoint();

        if (projectCfg.any())
            scan(ctx, today, projectCfg,
                    (after, page) -> projects.dueCandidates(after, projectCfg.soonDate(today), projectCfg.todayDate(today), projectCfg.overdueFrom(today), page),
                    id -> processor.project(id, ctx.runId, today, projectCfg));
        if (taskCfg.any())
            scan(ctx, today, taskCfg,
                    (after, page) -> tasks.dueCandidates(after, taskCfg.soonDate(today), taskCfg.todayDate(today), taskCfg.overdueFrom(today), page),
                    id -> processor.task(id, ctx.runId, today, taskCfg));

        JobCounters c = ctx.counters;
        return "Ngày " + today + ": quét " + c.getScannedProjects() + " dự án, " + c.getScannedTasks() + " đầu việc; "
                + c.getEligible() + " đối tượng khớp mốc nhắc; " + c.getInApp() + " chuông, "
                + (c.getEmailSimulated() + c.getZaloSimulated()) + " mô phỏng Email/Zalo, "
                + (c.getEmailSkipped() + c.getZaloSkipped()) + " bị bỏ qua.";
    }

    private interface Processor {
        DispatchResult apply(long id);
    }

    private void scan(
            JobContext ctx,
            LocalDate today,
            DueConfig cfg,
            BiFunction<Long, PageRequest, List<Long>> candidates,
            Processor handler
    ) {
        long after = 0;
        while (true) {
            List<Long> ids = candidates.apply(after, PageRequest.of(0, BATCH));
            if (ids.isEmpty()) return;
            for (long id : ids) {
                try {
                    DispatchResult r = handler.apply(id);
                    if (r != null) ctx.counters.processed(r);
                } catch (RuntimeException e) {
                    // Lỗi một đối tượng chỉ rollback giao dịch của đối tượng đó; các đối tượng khác vẫn xử lý tiếp.
                    ctx.counters.error();
                    log.error("Nhắc hạn lỗi ở đối tượng {} (lượt {})", id, ctx.runId, e);
                }
                after = id;
            }
            ctx.checkpoint();
            if (ids.size() < BATCH) return;
        }
    }
}
