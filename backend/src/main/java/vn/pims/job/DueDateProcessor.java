package vn.pims.job;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.Project;
import vn.pims.entity.ProjectTask;
import vn.pims.repository.ProjectRepository;
import vn.pims.repository.ProjectTaskRepository;
import vn.pims.service.DispatchResult;
import vn.pims.service.NotificationService;
import vn.pims.util.DueDates;

import java.time.LocalDate;

/**
 * Xử lý nhắc hạn cho từng dự án/đầu việc trong một giao dịch riêng. Đọc lại bản ghi với khóa đọc để kiểm tra trạng thái,
 * ngày hạn hiện tại ngay tại thời điểm gửi: mục đã hoàn thành, hủy, xóa mềm hoặc đã đổi hạn trong lúc job chạy được bỏ qua.
 * Lỗi của một đối tượng chỉ rollback đối tượng đó. Khóa chống trùng nằm ở thông báo/nhật ký nên chạy lại không gửi trùng.
 */
@Service
@RequiredArgsConstructor
public class DueDateProcessor {
    private final ProjectRepository projects;
    private final ProjectTaskRepository tasks;
    private final NotificationService notifications;

    /** @return kết quả phát, hoặc null nếu đối tượng không còn đủ điều kiện/không khớp mốc nào */
    @Transactional
    public DispatchResult project(long id, long runId, LocalDate today, DueConfig cfg) {
        Project p = projects.lockShare(id).orElse(null);
        if (p == null || p.getDeletedAt() != null || closed(p) || p.getDueDate() == null) return null;
        long days = DueDates.daysRemaining(p.getDueDate(), today);
        DueConfig.Milestone m = cfg.pick(days, p.getDueDate());
        if (m == null) return null;
        // Khóa chống trùng: loại đối tượng, ID, ngày hạn hiện tại, mốc nhắc (người nhận và kênh được thêm khi ghi).
        String occurrence = "project:" + id + ":" + p.getDueDate() + ":" + m.key;
        return notifications.dispatchDue(m.event, p, null, occurrence, runId, p.getDueDate(), days);
    }

    @Transactional
    public DispatchResult task(long id, long runId, LocalDate today, DueConfig cfg) {
        ProjectTask t = tasks.lockShare(id).orElse(null);
        if (t == null || t.getDueDate() == null || "DONE".equals(t.getStatus())) return null;
        Project p = projects.findById(t.getProjectId()).orElse(null);
        if (p == null || p.getDeletedAt() != null || closed(p)) return null;
        long days = DueDates.daysRemaining(t.getDueDate(), today);
        DueConfig.Milestone m = cfg.pick(days, t.getDueDate());
        if (m == null) return null;
        String occurrence = "task:" + id + ":" + t.getDueDate() + ":" + m.key;
        return notifications.dispatchDue(m.event, p, t, occurrence, runId, t.getDueDate(), days);
    }

    private static boolean closed(Project p) {
        return "COMPLETED".equals(p.getStatus()) || "CANCELLED".equals(p.getStatus());
    }
}
