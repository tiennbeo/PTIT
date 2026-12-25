package vn.pims.service;

import vn.pims.entity.*;

import vn.pims.util.DueDates;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static vn.pims.repository.spec.ProjectSpecs.today;

/**
 * Chuyển entity thành Map JSON giữ nguyên tên trường (snake_case) mà frontend đang dùng.
 * Entity chỉ giữ ID liên kết; tên hiển thị (người, Nhóm, Phòng, khách hàng, dự án) lấy từ {@link Lookup} đã nạp theo lô.
 */
public final class Views {
    private Views() {
    }

    public static String ts(OffsetDateTime t) {
        return t == null ? null : t.toInstant().toString();
    }

    private static Map<String, Object> map() {
        return new LinkedHashMap<>();
    }

    public static Map<String, Object> project(Project p, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", p.getId());
        m.put("code", p.getCode());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("customer_id", p.getCustomerId());
        m.put("department_id", p.getDepartmentId());
        m.put("team_id", p.getTeamId());
        m.put("assignee_id", p.getAssigneeId());
        m.put("start_date", p.getStartDate().toString());
        m.put("due_date", p.getDueDate().toString());
        m.put("priority", p.getPriority());
        m.put("status", p.getStatus());
        m.put("progress", p.getProgress());
        m.put("created_by", p.getCreatedById());
        m.put("created_at", ts(p.getCreatedAt()));
        m.put("updated_at", ts(p.getUpdatedAt()));
        m.put("deleted_at", ts(p.getDeletedAt()));
        m.put("deleted_by", p.getDeletedById());
        m.put("delete_reason", p.getDeleteReason());
        m.put("version", p.getVersion());
        m.put("customer_name", l.customer(p.getCustomerId()));
        m.put("team_name", l.team(p.getTeamId()));
        m.put("assignee_name", l.user(p.getAssigneeId()));
        m.put("department_name", l.department(p.getDepartmentId()));
        // Số ngày còn lại theo ngày lịch Asia/Ho_Chi_Minh. Dự án hoàn thành/hủy không có cảnh báo hạn.
        // PENDING_REVIEW vẫn tính quá hạn như quy tắc nghiệp vụ hiện có (xem ProjectSpecs.overdue).
        boolean active = !"COMPLETED".equals(p.getStatus()) && !"CANCELLED".equals(p.getStatus());
        due(m, active ? p.getDueDate() : null, active);
        return m;
    }

    /** Ghi days_remaining, due_state và overdue; đối tượng không còn hiệu lực (active=false) thì không có cảnh báo. */
    private static void due(Map<String, Object> m, LocalDate due, boolean active) {
        if (!active) {
            m.put("days_remaining", null);
            m.put("due_state", null);
            m.put("overdue", false);
            return;
        }
        LocalDate today = today();
        String state = DueDates.state(due, today);
        m.put("days_remaining", due == null ? null : DueDates.daysRemaining(due, today));
        m.put("due_state", state);
        m.put("overdue", DueDates.OVERDUE.equals(state));
    }

    public static Map<String, Object> progressUpdate(ProjectProgressUpdate u, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", u.getId());
        m.put("project_id", u.getProjectId());
        m.put("progress", u.getProgress());
        m.put("status", u.getStatus());
        m.put("content", u.getContent());
        m.put("created_by", u.getCreatedById());
        m.put("created_at", ts(u.getCreatedAt()));
        m.put("author_name", l.user(u.getCreatedById()));
        return m;
    }

    public static Map<String, Object> assignment(ProjectAssignment h, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", h.getId());
        m.put("project_id", h.getProjectId());
        m.put("assignee_id", h.getAssigneeId());
        m.put("team_id", h.getTeamId());
        m.put("assigned_by", h.getAssignedById());
        m.put("note", h.getNote());
        m.put("created_at", ts(h.getCreatedAt()));
        m.put("assignee_name", l.user(h.getAssigneeId()));
        m.put("assigned_by_name", l.user(h.getAssignedById()));
        m.put("team_name", l.team(h.getTeamId()));
        return m;
    }

    public static Map<String, Object> customer(Customer c) {
        Map<String, Object> m = map();
        m.put("id", c.getId());
        m.put("code", c.getCode());
        m.put("name", c.getName());
        m.put("contact_name", c.getContactName());
        m.put("phone", c.getPhone());
        m.put("email", c.getEmail());
        m.put("address", c.getAddress());
        m.put("notes", c.getNotes());
        m.put("department_id", c.getDepartmentId());
        m.put("created_by", c.getCreatedById());
        m.put("created_at", ts(c.getCreatedAt()));
        m.put("updated_at", ts(c.getUpdatedAt()));
        m.put("version", c.getVersion());
        return m;
    }

    public static Map<String, Object> user(User u, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("full_name", u.getFullName());
        m.put("email", u.getEmail());
        m.put("zalo_id", u.getZaloId());
        m.put("role", u.getRoleCode());
        m.put("department_id", u.getDepartmentId());
        m.put("team_id", u.getTeamId());
        m.put("active", u.getActive());
        m.put("created_at", ts(u.getCreatedAt()));
        m.put("department_name", l.department(u.getDepartmentId()));
        m.put("team_name", l.team(u.getTeamId()));
        return m;
    }

    public static Map<String, Object> auditLog(AuditLog g, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", g.getId());
        m.put("actor_id", g.getActorId());
        m.put("action", g.getAction());
        m.put("entity_type", g.getEntityType());
        m.put("entity_id", g.getEntityId());
        m.put("details", g.getDetails());
        m.put("created_at", ts(g.getCreatedAt()));
        m.put("actor_name", l.user(g.getActorId()));
        return m;
    }

    public static Map<String, Object> deleteRequest(ProjectDeleteRequest r, Lookup l) {
        Map<String, Object> m = map();
        Project p = l.project(r.getProjectId());
        m.put("id", r.getId());
        m.put("project_id", r.getProjectId());
        m.put("requested_by", r.getRequestedById());
        m.put("reason", r.getReason());
        m.put("status", r.getStatus());
        m.put("reviewed_by", r.getReviewedById());
        m.put("review_note", r.getReviewNote());
        m.put("reviewed_at", ts(r.getReviewedAt()));
        m.put("created_at", ts(r.getCreatedAt()));
        m.put("project_code", p == null ? null : p.getCode());
        m.put("project_name", p == null ? null : p.getName());
        m.put("requester_name", l.user(r.getRequestedById()));
        m.put("reviewer_name", l.user(r.getReviewedById()));
        return m;
    }

    public static Map<String, Object> task(ProjectTask t, Lookup l) {
        Map<String, Object> m = map();
        Project p = l.project(t.getProjectId());
        m.put("id", t.getId());
        m.put("project_id", t.getProjectId());
        m.put("title", t.getTitle());
        m.put("description", t.getDescription());
        m.put("assignee_id", t.getAssigneeId());
        m.put("assigned_by", t.getAssignedById());
        m.put("assigned_at", ts(t.getAssignedAt()));
        m.put("due_date", t.getDueDate() == null ? null : t.getDueDate().toString());
        m.put("status", t.getStatus());
        m.put("progress", t.getProgress());
        m.put("completed_at", ts(t.getCompletedAt()));
        m.put("created_at", ts(t.getCreatedAt()));
        m.put("updated_at", ts(t.getUpdatedAt()));
        m.put("version", t.getVersion());
        m.put("project_name", p == null ? null : p.getName());
        m.put("project_code", p == null ? null : p.getCode());
        m.put("project_status", p == null ? null : p.getStatus());
        m.put("project_team_id", p == null ? null : p.getTeamId());
        m.put("assignee_name", l.user(t.getAssigneeId()));
        m.put("assigned_by_name", l.user(t.getAssignedById()));
        // Đầu việc đã DONE hoặc thuộc dự án đã hoàn thành/hủy không có cảnh báo hạn.
        boolean active = !"DONE".equals(t.getStatus()) && (p == null || (!"COMPLETED".equals(p.getStatus()) && !"CANCELLED".equals(p.getStatus())));
        due(m, t.getDueDate(), active);
        return m;
    }

    public static Map<String, Object> comment(ProjectTaskComment c, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", c.getId());
        m.put("task_id", c.getTaskId());
        m.put("author_id", c.getAuthorId());
        m.put("content", c.getContent());
        m.put("created_at", ts(c.getCreatedAt()));
        m.put("author_name", l.user(c.getAuthorId()));
        return m;
    }

    public static Map<String, Object> attachment(ProjectTaskAttachment f, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", f.getId());
        m.put("task_id", f.getTaskId());
        m.put("original_name", f.getOriginalName());
        m.put("content_type", f.getContentType());
        m.put("size_bytes", f.getSizeBytes());
        m.put("created_at", ts(f.getCreatedAt()));
        m.put("uploaded_by_name", l.user(f.getUploadedById()));
        return m;
    }

    public static Map<String, Object> event(ProjectTaskEvent e, Lookup l) {
        Map<String, Object> m = map();
        m.put("id", e.getId());
        m.put("task_id", e.getTaskId());
        m.put("actor_id", e.getActorId());
        m.put("action", e.getAction());
        m.put("old_status", e.getOldStatus());
        m.put("new_status", e.getNewStatus());
        m.put("old_progress", e.getOldProgress());
        m.put("new_progress", e.getNewProgress());
        m.put("old_assignee_id", e.getOldAssigneeId());
        m.put("new_assignee_id", e.getNewAssigneeId());
        m.put("note", e.getNote());
        m.put("created_at", ts(e.getCreatedAt()));
        m.put("actor_name", l.user(e.getActorId()));
        m.put("old_assignee_name", l.user(e.getOldAssigneeId()));
        m.put("new_assignee_name", l.user(e.getNewAssigneeId()));
        return m;
    }

    public static Map<String, Object> notification(Notification n, Lookup l) {
        Map<String, Object> m = map();
        Project p = l.project(n.getProjectId());
        m.put("id", n.getId());
        m.put("event_code", n.getEventCode());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("actor_name", l.user(n.getActorId()));
        m.put("project_id", n.getProjectId());
        m.put("project_name", p == null ? null : p.getName());
        m.put("task_id", n.getTaskId());
        m.put("created_at", ts(n.getCreatedAt()));
        m.put("read_at", ts(n.getReadAt()));
        m.put("read", n.getReadAt() != null);
        return m;
    }
}
