package vn.pims.service;

import lombok.extern.log4j.Log4j2;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import vn.pims.entity.*;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.repository.*;
import vn.pims.repository.spec.TaskSpecs;
import vn.pims.util.Input;
import vn.pims.util.Paging;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.repository.spec.ProjectSpecs.today;
import static vn.pims.util.Maps.params;

/**
 * Đầu việc (checklist) của dự án. Mọi thay đổi khóa dòng dự án trước, rồi khóa dòng đầu việc,
 * ghi lịch sử và tính lại tiến độ dự án trong cùng giao dịch.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class TaskService {

    @RequiredArgsConstructor
    private static final class Ctx {
        final Project project;
        final ProjectTask task;
    }

    private final ProjectTaskRepository taskRepo;
    private final ProjectTaskEventRepository eventRepo;
    private final ProjectTaskCommentRepository commentRepo;
    private final ProjectTaskAttachmentRepository fileRepo;
    private final ProjectRepository projects;
    private final ProjectProgressUpdateRepository progressRepo;
    private final UserRepository users;
    private final Audit audit;
    private final AttachmentStorage storage;
    private final NotificationService notifications;
    private final LinkGuard links;
    private final Lookups lookups;


    // ---------- Phạm vi dữ liệu và kiểm tra quyền ----------

    /** ID liên kết tùy chọn: null được coi là 0 (chưa có). */
    private static long id(Long id) {
        return id == null ? 0 : id;
    }

    /** Dự án chứa đầu việc nằm trong phạm vi: Nhân viên được xác định tiếp theo từng đầu việc (người phụ trách). */
    private static boolean inScope(Actor a, Project p) {
        switch (a.role) {
            case "ADMIN":
                return true;
            case "LEADER":
                return id(p.getDepartmentId()) == a.departmentId;
            default:
                return a.teamId > 0 && id(p.getTeamId()) == a.teamId;
        }
    }

    private Project lockProject(Actor a, long id) {
        Project p = found(projects.lockById(id));
        require(p.getDeletedAt() == null && inScope(a, p), 404, ApiError.NOT_FOUND);
        return p;
    }

    /** Khóa dự án rồi đầu việc. Nhân viên chỉ mở được đầu việc của mình (khác thì coi như không tồn tại). */
    private Ctx lock(Actor a, long taskId) {
        long projectId = found(taskRepo.projectIdOf(taskId));
        Project project = lockProject(a, projectId);
        ProjectTask task = found(taskRepo.lockById(taskId));
        require(!a.role.equals("EMPLOYEE") || id(task.getAssigneeId()) == a.id, 404, ApiError.NOT_FOUND);
        return new Ctx(project, task);
    }

    private static boolean isOpen(Project project) {
        return !"COMPLETED".equals(project.getStatus()) && !"CANCELLED".equals(project.getStatus());
    }

    private static void requireOpen(Project project) {
        require(!project.getStatus().equals("CANCELLED"), 409, "Dự án đã hủy");
        require(!project.getStatus().equals("COMPLETED"), 409, "Dự án đã hoàn thành");
    }

    private static boolean teamLead(Actor a, Project project) {
        return a.role.equals("TEAM_LEADER") && id(project.getTeamId()) == a.teamId;
    }

    private static boolean assignee(Actor a, ProjectTask task) {
        return a.role.equals("EMPLOYEE") &&
                a.permissions.contains("PROJECT_PROGRESS") &&
                id(task.getAssigneeId()) == a.id;
    }

    private void leadOnly(Actor a, Project project, String permission) {
        a.need(permission);
        require(teamLead(a, project), 403, "Chỉ trưởng nhóm của dự án được thực hiện thao tác này");
    }

    private void contributor(Actor a, Project project, ProjectTask task) {
        boolean lead = teamLead(a, project) && a.permissions.contains("PROJECT_ASSIGN");
        require(
                assignee(a, task) || lead,
                403,
                "Chỉ người phụ trách hoặc trưởng nhóm được thực hiện thao tác này"
        );
    }

    /** Người nhận đầu việc: nhân viên đang hoạt động thuộc đúng Nhóm phụ trách dự án; khóa đọc đến hết giao dịch. */
    private User employee(long user, long team) {
        return links.employee(user, team, false);
    }

    private static void versionMatches(ProjectTask task, Map<String, Object> b) {
        require(
                task.getVersion() == Input.version(b),
                409,
                "Đầu việc đã được cập nhật, vui lòng tải lại"
        );
    }

    private void touch(ProjectTask t) {
        t.setUpdatedAt(OffsetDateTime.now());
        t.setVersion(t.getVersion() + 1);
        taskRepo.saveAndFlush(t);
    }

    // ---------- Lịch sử và tiến độ dự án ----------

    private void event(
            Actor a,
            ProjectTask task,
            String action,
            String oldStatus,
            String newStatus,
            Integer oldProgress,
            Integer newProgress,
            Long oldAssignee,
            Long newAssignee,
            String note
    ) {
        ProjectTaskEvent e = new ProjectTaskEvent();
        e.setTaskId(task.getId());
        e.setActorId(a.id);
        e.setAction(action);
        e.setOldStatus(oldStatus);
        e.setNewStatus(newStatus);
        e.setOldProgress(oldProgress);
        e.setNewProgress(newProgress);
        e.setOldAssigneeId(oldAssignee);
        e.setNewAssigneeId(newAssignee);
        e.setNote(note == null || note.isEmpty() ? null : note);
        eventRepo.save(e);
    }

    /**
     * Tính lại tiến độ và trạng thái dự án từ checklist. Dự án chưa có đầu việc giữ nguyên số liệu cũ.
     * Phải gọi khi dòng dự án đã được khóa.
     */
    private void recalc(Actor a, Project project, String note) {
        String status = project.getStatus();
        if (status.equals("COMPLETED") || status.equals("CANCELLED")) return;
        long total = taskRepo.countByProjectId(project.getId());
        long done = taskRepo.countByProjectIdAndStatus(project.getId(), "DONE");
        if (total == 0) {
            log.debug("Dự án {} chưa có đầu việc, giữ tiến độ đã lưu", project.getId());
            return;
        }
        int progress = TaskRules.projectProgress(done, total);
        String next = TaskRules.projectStatus(done, total);
        if (next.equals(status) && progress == project.getProgress()) {
            log.debug("Dự án {} không đổi tiến độ: {}% {}", project.getId(), progress, status);
            return;
        }
        log.info("Tính lại tiến độ dự án {}: {}/{} việc DONE, {}% {} -> {}% {}", project.getId(), done, total,
                project.getProgress(), status, progress, next);
        String content = (note == null || note.isEmpty() ? "" : note + ". ") +
                "Tự động tính từ checklist: " + done + "/" + total + " đầu việc hoàn thành";
        project.setProgress(progress);
        project.setStatus(next);
        project.setVersion(project.getVersion() + 1);
        project.setUpdatedAt(OffsetDateTime.now());
        projects.saveAndFlush(project);
        ProjectProgressUpdate h = new ProjectProgressUpdate();
        h.setProjectId(project.getId());
        h.setProgress(progress);
        h.setStatus(next);
        h.setContent(content);
        h.setCreatedById(a.id);
        h = progressRepo.saveAndFlush(h);
        audit.log(a, "AUTO_PROGRESS", "PROJECT", project.getId(), next + " " + progress + "%");
        // Lần chuyển hợp lệ lên 100%: dự án rời trạng thái khác PENDING_REVIEW sang PENDING_REVIEW (khóa dự án đang giữ).
        if (next.equals("PENDING_REVIEW") && !status.equals("PENDING_REVIEW")) notifications.reachedFull(a, project, h.getId());
    }

    // ---------- Đọc dữ liệu ----------

    /** Công việc được giao cho người dùng; scope = open | done | all; phân trang phía server. */
    @Transactional(readOnly = true)
    public Object myTasks(Actor a, String scope, int page, int size) {
        a.need("PROJECT_VIEW");
        Sort sort;
        if (scope.equals("done")) sort = Sort.by(Sort.Order.desc("completedAt"), Sort.Order.desc("id"));
        else sort = Sort.by(
                Sort.Order.asc("dueDate").nullsLast(),
                Sort.Order.desc("assignedAt"),
                Sort.Order.desc("id")
        );
        Page<ProjectTask> result = taskRepo.findAll(
                TaskSpecs.mine(a.id, scope),
                PageRequest.of(Paging.page(page), Paging.size(size), sort)
        );
        Lookup names = lookups.forTasks(result.getContent());
        return Paging.result(
                result.getContent().stream().map(t -> Views.task(t, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    /** Checklist của dự án (phân trang phía server) kèm số việc hoàn thành/tổng số và cờ can_assign. */
    @Transactional(readOnly = true)
    public Object projectTasks(Actor a, long projectId, int page, int size) {
        a.need("PROJECT_VIEW");
        Project project = found(projects.findById(projectId));
        require(project.getDeletedAt() == null && inScope(a, project), 404, ApiError.NOT_FOUND);
        Page<ProjectTask> result = taskRepo.findAll(
                TaskSpecs.ofProject(projectId, a.role.equals("EMPLOYEE") ? a.id : null),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by("id"))
        );
        Lookup names = lookups.forTasks(result.getContent());
        Map<String, Object> out = Paging.result(
                result.getContent().stream().map(t -> Views.task(t, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
        out.put("total", taskRepo.countByProjectId(projectId));
        out.put("done", taskRepo.countByProjectIdAndStatus(projectId, "DONE"));
        out.put("progress", project.getProgress());
        out.put("project_status", project.getStatus());
        out.put("can_assign", isOpen(project) && teamLead(a, project) && a.permissions.contains("PROJECT_ASSIGN"));
        return out;
    }

    /** Nhân viên hợp lệ để giao việc: đang hoạt động trong Nhóm phụ trách dự án. */
    @Transactional(readOnly = true)
    public Object assignees(Actor a, long projectId) {
        a.need("PROJECT_ASSIGN");
        Project project = found(projects.findById(projectId));
        require(project.getDeletedAt() == null && inScope(a, project), 404, ApiError.NOT_FOUND);
        require(teamLead(a, project), 403, "Chỉ trưởng nhóm của dự án được giao việc");
        return users.activeEmployees(project.getTeamId()).stream()
                .map(u -> params("id", u.getId(), "full_name", u.getFullName()))
                .collect(Collectors.toList());
    }

    /** Đầu việc và dự án chứa nó, nếu người dùng được xem; không thì 404. */
    private Ctx readable(Actor a, long id) {
        a.need("PROJECT_VIEW");
        ProjectTask t = found(taskRepo.findById(id));
        Project p = found(projects.findById(t.getProjectId()));
        boolean allowed = p.getDeletedAt() == null && (a.role.equals("EMPLOYEE")
                ? a.teamId > 0 && id(p.getTeamId()) == a.teamId && id(t.getAssigneeId()) == a.id
                : inScope(a, p));
        require(allowed, 404, ApiError.NOT_FOUND);
        return new Ctx(p, t);
    }

    @Transactional(readOnly = true)
    public Object detail(Actor a, long id) {
        Ctx c = readable(a, id);
        ProjectTask task = c.task;
        Project project = c.project;
        boolean opened = isOpen(project);
        boolean done = "DONE".equals(task.getStatus());
        boolean lead = teamLead(a, project);
        boolean mine = assignee(a, task);
        List<ProjectTaskComment> comments = commentRepo.findByTaskIdOrderByIdAsc(id);
        List<ProjectTaskAttachment> files = fileRepo.findByTaskIdOrderByIdAsc(id);
        List<ProjectTaskEvent> events = eventRepo.findByTaskIdOrderByIdAsc(id);
        // Một lần nạp tên theo lô cho cả chi tiết đầu việc, bình luận, tệp và lịch sử.
        Lookups.Builder nb = lookups.builder().project(task.getProjectId()).user(task.getAssigneeId()).user(task.getAssignedById());
        comments.forEach(m -> nb.user(m.getAuthorId()));
        files.forEach(f -> nb.user(f.getUploadedById()));
        events.forEach(e -> nb.user(e.getActorId()).user(e.getOldAssigneeId()).user(e.getNewAssigneeId()));
        Lookup names = nb.build();
        return params(
                "task", Views.task(task, names),
                "comments", comments.stream().map(m -> Views.comment(m, names)).collect(Collectors.toList()),
                "attachments", files.stream().map(f -> Views.attachment(f, names)).collect(Collectors.toList()),
                "events", events.stream().map(e -> Views.event(e, names)).collect(Collectors.toList()),
                "can_update", opened && mine && !done,
                "can_comment", opened && (mine || (lead && a.permissions.contains("PROJECT_ASSIGN"))),
                "can_reassign", opened && lead && a.permissions.contains("PROJECT_ASSIGN") && !done,
                "can_reopen", opened && lead && a.permissions.contains("PROJECT_REVIEW") && done
        );
    }

    // ---------- Thay đổi ----------

    @Transactional
    public Object create(Actor a, long projectId, Map<String, Object> b) {
        Project project = lockProject(a, projectId);
        leadOnly(a, project, "PROJECT_ASSIGN");
        requireOpen(project);
        String title = Input.text(b, "title", 200, true);
        String description = Input.text(b, "description", 5000, false);
        String dueText = Input.text(b, "due_date", 10, false);
        LocalDate due = dueText.isEmpty() ? null : LocalDate.parse(dueText);
        require(due == null || !due.isBefore(today()), 400, "Hạn hoàn thành không được trước ngày hôm nay");
        // Liên kết bắt buộc: người nhận là nhân viên đang hoạt động thuộc Nhóm phụ trách dự án (đã khóa đọc hàng nhân viên).
        User user = employee(Input.number(b, "assignee_id"), id(project.getTeamId()));
        ProjectTask t = new ProjectTask();
        t.setProjectId(project.getId());
        t.setTitle(title);
        t.setDescription(description.isEmpty() ? null : description);
        t.setAssigneeId(user.getId());
        t.setAssignedById(a.id);
        t.setDueDate(due);
        t = taskRepo.saveAndFlush(t);
        event(a, t, "CREATED", null, "TODO", null, 0, null, user.getId(), title);
        recalc(a, project, "Thêm đầu việc \"" + title + "\"");
        audit.log(a, "CREATE_TASK", "TASK", t.getId(), title);
        notifications.taskCreated(a, project, t);
        return params("id", t.getId());
    }

    @Transactional
    public void progress(Actor a, long id, Map<String, Object> b) {
        a.need("PROJECT_PROGRESS");
        Ctx c = lock(a, id);
        require(assignee(a, c.task), 403, "Chỉ người phụ trách được cập nhật tiến độ");
        requireOpen(c.project);
        String old = c.task.getStatus();
        require(!old.equals("DONE"), 409, "Đầu việc đã hoàn thành, liên hệ Trưởng nhóm để mở lại");
        versionMatches(c.task, b);
        require(b.get("progress") != null, 400, "Thiếu thông tin: progress");
        long raw = Input.number(b, "progress");
        require(raw >= 0 && raw <= 100, 400, "Tiến độ phải từ 0 đến 100");
        int progress = (int) raw;
        String status = TaskRules.statusFor(progress);
        if (b.get("status") != null) {
            TaskRules.matches(Input.text(b, "status", 20, true), progress);
        }
        int oldProgress = c.task.getProgress();
        String note = Input.text(b, "content", 2000, false);
        require(progress != oldProgress || !note.isEmpty(), 400, "Tiến độ chưa thay đổi");
        c.task.setStatus(status);
        c.task.setProgress(progress);
        c.task.setCompletedAt(status.equals("DONE") ? OffsetDateTime.now() : null);
        touch(c.task);
        event(a, c.task, "PROGRESS_UPDATED", old, status, oldProgress, progress, null, null, note);
        recalc(a, c.project, null);
        audit.log(a, "UPDATE_TASK_PROGRESS", "TASK", id, status + " " + progress + "%");
    }

    @Transactional
    public void reassign(Actor a, long id, Map<String, Object> b) {
        Ctx c = lock(a, id);
        leadOnly(a, c.project, "PROJECT_ASSIGN");
        requireOpen(c.project);
        require(
                !"DONE".equals(c.task.getStatus()),
                409,
                "Đầu việc đã hoàn thành, hãy mở lại trước khi giao lại"
        );
        versionMatches(c.task, b);
        User user = employee(Input.number(b, "assignee_id"), id(c.project.getTeamId()));
        Long old = c.task.getAssigneeId();
        require(!user.getId().equals(old), 400, "Đầu việc đang do nhân viên này phụ trách");
        // Cập nhật một assigneeId và ghi lịch sử bàn giao (người cũ, người mới) trong cùng giao dịch.
        c.task.setAssigneeId(user.getId());
        c.task.setAssignedById(a.id);
        c.task.setAssignedAt(OffsetDateTime.now());
        touch(c.task);
        event(a, c.task, "REASSIGNED", null, null, null, null, old, user.getId(), Input.text(b, "note", 2000, false));
        audit.log(a, "REASSIGN_TASK", "TASK", id, old + " -> " + user.getId());
    }

    @Transactional
    public void reopen(Actor a, long id, Map<String, Object> b) {
        Ctx c = lock(a, id);
        leadOnly(a, c.project, "PROJECT_REVIEW");
        requireOpen(c.project);
        versionMatches(c.task, b);
        reopenLocked(a, c.task, Input.text(b, "content", 2000, true));
        recalc(a, c.project, "Mở lại đầu việc");
    }

    /**
     * Trả lại dự án chờ kiểm tra: mở lại các đầu việc được chọn rồi tính lại tiến độ.
     * Dòng dự án phải đã được khóa bởi người gọi.
     */
    @Transactional
    public void reopenForReview(Actor a, long projectId, List<?> rawIds, String opinion) {
        require(rawIds != null && !rawIds.isEmpty(), 400, "Cần chọn ít nhất một đầu việc để mở lại");
        require(rawIds.size() <= 200, 400, "Chọn quá nhiều đầu việc");
        Set<Long> ids = new LinkedHashSet<>();
        for (Object o : rawIds) ids.add(Long.parseLong(String.valueOf(o)));
        Project project = found(projects.findById(projectId));
        for (long id : ids) {
            ProjectTask t = taskRepo.lockByIdAndProject(id, projectId)
                    .orElseThrow(() -> new ApiError(400, "Đầu việc không thuộc dự án"));
            require("DONE".equals(t.getStatus()), 409, "Chỉ mở lại được đầu việc đã hoàn thành");
            reopenLocked(a, t, opinion);
        }
        recalc(a, project, "Trưởng nhóm trả lại, mở lại " + ids.size() + " đầu việc: " + opinion);
    }

    private void reopenLocked(Actor a, ProjectTask task, String note) {
        require("DONE".equals(task.getStatus()), 409, "Chỉ mở lại được đầu việc đã hoàn thành");
        // Giữ phần việc đã làm: quay về 99% (chưa tính là hoàn thành).
        task.setStatus("IN_PROGRESS");
        task.setProgress(99);
        task.setCompletedAt(null);
        touch(task);
        event(a, task, "REOPENED", "DONE", "IN_PROGRESS", 100, 99, null, null, note);
        audit.log(a, "REOPEN_TASK", "TASK", task.getId(), note);
    }

    @Transactional
    public void comment(Actor a, long id, Map<String, Object> b) {
        a.need("PROJECT_VIEW");
        Ctx c = lock(a, id);
        contributor(a, c.project, c.task);
        requireOpen(c.project);
        String content = Input.text(b, "content", 3000, true);
        ProjectTaskComment m = new ProjectTaskComment();
        m.setTaskId(c.task.getId());
        m.setAuthorId(a.id);
        m.setContent(content);
        commentRepo.save(m);
        event(a, c.task, "COMMENTED", null, null, null, null, null, null,
                content.length() > 200 ? content.substring(0, 200) + "…" : content);
        audit.log(a, "COMMENT_TASK", "TASK", id, null);
    }

    @Transactional
    public Object attach(Actor a, long id, MultipartFile file) {
        a.need("PROJECT_VIEW");
        Ctx c = lock(a, id);
        contributor(a, c.project, c.task);
        requireOpen(c.project);
        require(fileRepo.countByTaskId(id) < 20, 409, "Mỗi đầu việc tối đa 20 tệp đính kèm");
        AttachmentStorage.Stored s = storage.save(file);
        // Tệp đã ghi ra đĩa: xóa nếu giao dịch không commit (lỗi ghi metadata, rollback).
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) storage.delete(s.storedName);
            }
        });
        try {
            ProjectTaskAttachment f = new ProjectTaskAttachment();
            f.setTaskId(c.task.getId());
            f.setUploadedById(a.id);
            f.setOriginalName(s.originalName);
            f.setStoredName(s.storedName);
            f.setContentType(s.contentType);
            f.setSizeBytes(s.size);
            f = fileRepo.saveAndFlush(f);
            event(a, c.task, "ATTACHED", null, null, null, null, null, null, s.originalName);
            audit.log(a, "ATTACH_TASK_FILE", "TASK", id, s.originalName);
            return params("id", f.getId());
        } catch (RuntimeException e) {
            storage.delete(s.storedName);
            throw e;
        }
    }

    /** Tệp đính kèm của đầu việc mà người dùng được xem. */
    @Transactional(readOnly = true)
    public ProjectTaskAttachment attachment(Actor a, long taskId, long fileId) {
        readable(a, taskId);
        return found(fileRepo.findByIdAndTaskId(fileId, taskId));
    }

    public Resource open(ProjectTaskAttachment attachment) {
        return storage.open(attachment.getStoredName());
    }
}
