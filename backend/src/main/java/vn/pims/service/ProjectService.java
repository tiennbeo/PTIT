package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.*;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.repository.*;
import vn.pims.repository.spec.DeleteRequestSpecs;
import vn.pims.repository.spec.ProjectSpecs;
import vn.pims.util.Input;
import vn.pims.util.Paging;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

@Service
@RequiredArgsConstructor
public class ProjectService {
    /** Cột sắp xếp cho phép: tên tham số API -> thuộc tính entity. */
    private static final Map<String, String> SORTS = new HashMap<>();

    static {
        SORTS.put("updated_at", "updatedAt");
        SORTS.put("due_date", "dueDate");
        SORTS.put("name", "name");
        SORTS.put("progress", "progress");
        SORTS.put("created_at", "createdAt");
    }

    private final ProjectRepository projects;
    private final CustomerRepository customers;
    private final DepartmentRepository departments;
    private final TeamRepository teams;
    private final UserRepository users;
    private final ProjectAssignmentRepository assignments;
    private final ProjectProgressUpdateRepository updates;
    private final ProjectDeleteRequestRepository requests;
    private final ProjectTaskRepository taskRepo;
    private final Audit audit;
    private final TaskService tasks;
    private final NotificationService notifications;
    private final LinkGuard links;
    private final Lookups lookups;


    /** ID liên kết tùy chọn: null được coi là 0 (chưa có). */
    private static long zero(Long id) {
        return id == null ? 0 : id;
    }

    /** Danh sách dự án trong phạm vi: tìm kiếm bằng Specification, sắp xếp và phân trang phía server. */
    @Transactional(readOnly = true)
    public Object list(Actor a, Map<String, String> f, int page, int size) {
        a.need("PROJECT_VIEW");
        String field = SORTS.get(f.getOrDefault("sort", "updated_at"));
        require(field != null, 400, "Cột sắp xếp không hợp lệ");
        Sort.Direction direction = "asc".equals(f.get("direction")) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, field).and(Sort.by(Sort.Direction.DESC, "id"));
        Page<Project> result = projects.findAll(
                ProjectSpecs.search(a, f),
                PageRequest.of(Paging.page(page), Paging.size(size), sort)
        );
        Lookup names = lookups.forProjects(result.getContent());
        return Paging.result(
                result.getContent().stream().map(p -> Views.project(p, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    /** Toàn bộ dự án khớp bộ lọc, dùng cho báo cáo và xuất Excel (không phân trang). */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> reportRows(Actor a, Map<String, String> f) {
        a.need("REPORT_VIEW");
        List<Project> rows = projects.findAll(ProjectSpecs.search(a, f), Sort.by(Sort.Direction.DESC, "id"));
        Lookup names = lookups.forProjects(rows);
        return rows.stream().map(p -> Views.project(p, names)).collect(Collectors.toList());
    }

    /** Dự án chưa xóa mềm và nằm trong phạm vi của người dùng; không thì 404. lock=true: khóa ghi dòng dự án. */
    @Transactional
    public Project accessible(Actor a, long id, boolean lock) {
        Project p = found(lock ? projects.lockById(id) : projects.findById(id));
        require(
                p.getDeletedAt() == null &&
                        a.canSee(zero(p.getDepartmentId()), zero(p.getTeamId()), zero(p.getAssigneeId())),
                404,
                ApiError.NOT_FOUND
        );
        return p;
    }

    @Transactional(readOnly = true)
    public Object detail(Actor a, long id) {
        a.need("PROJECT_VIEW");
        Project p = accessible(a, id, false);
        return params("project", Views.project(p, lookups.forProjects(Collections.singletonList(p))));
    }

    /** Lịch sử tiến độ của dự án, mới nhất trước, phân trang phía server. */
    @Transactional(readOnly = true)
    public Object progressHistory(Actor a, long id, int page, int size) {
        a.need("PROJECT_VIEW");
        accessible(a, id, false);
        Page<ProjectProgressUpdate> result = updates.findByProjectId(id, history(page, size));
        Lookup names = lookups.forProgressUpdates(result.getContent());
        return Paging.result(
                result.getContent().stream().map(u -> Views.progressUpdate(u, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    /** Lịch sử phân công của dự án, mới nhất trước, phân trang phía server. */
    @Transactional(readOnly = true)
    public Object assignmentHistory(Actor a, long id, int page, int size) {
        a.need("PROJECT_VIEW");
        accessible(a, id, false);
        Page<ProjectAssignment> result = assignments.findByProjectId(id, history(page, size));
        Lookup names = lookups.forAssignments(result.getContent());
        return Paging.result(
                result.getContent().stream().map(h -> Views.assignment(h, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    private static Pageable history(int page, int size) {
        return PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"));
    }

    private void canEdit(Actor a) {
        a.need(a.role.equals("LEADER") ? "PROJECT_CREATE_DEPT" : "PROJECT_CREATE_TEAM");
        require(
                a.role.equals("LEADER") || a.role.equals("TEAM_LEADER"),
                403,
                "Chỉ lãnh đạo hoặc trưởng nhóm có thể quản lý thông tin dự án"
        );
    }

    @Transactional
    public Object save(Actor a, Long projectId, Map<String, Object> b) {
        canEdit(a);
        LocalDate start = Input.date(b, "start_date"), due = Input.date(b, "due_date");
        require(!start.isAfter(due), 400, "Ngày bắt đầu không được sau hạn hoàn thành");
        long customerId = Input.number(b, "customer_id");
        String priority = Input.text(b, "priority", 20, true);
        require(
                Arrays.asList("LOW", "MEDIUM", "HIGH", "URGENT").contains(priority),
                400,
                "Mức ưu tiên không hợp lệ"
        );
        String name = Input.text(b, "name", 200, true), description = Input.text(b, "description", 5000, false);
        Project p;
        Customer customer;
        long team = 0;
        if (projectId == null) {
            team = a.role.equals("TEAM_LEADER") ? a.teamId : Input.number(b, "team_id");
            p = new Project();
            require(a.departmentId > 0, 400, "Tài khoản cần thuộc một Phòng");
            p.setDepartmentId(links.department(a.departmentId).getId());
            p.setCreatedById(a.id);
            // Liên kết bắt buộc: khách hàng thuộc Phòng của dự án. Liên kết tùy chọn: Nhóm (0 = chưa giao) đang hoạt động, đúng Phòng.
            customer = links.customer(customerId, a.departmentId);
            if (team > 0) p.setTeamId(links.activeTeam(team, a.departmentId).getId());
        } else {
            p = accessible(a, projectId, true);
            require(!p.getStatus().equals("CANCELLED"), 409, "Dự án đã hủy");
            // Đổi khách hàng: bản ghi đích phải thuộc Phòng của chính dự án đang sửa.
            customer = links.customer(customerId, p.getDepartmentId());
            require(
                    p.getVersion() == Input.version(b),
                    409,
                    "Dự án đã thay đổi, vui lòng tải lại"
            );
            p.setVersion(p.getVersion() + 1);
            p.setUpdatedAt(OffsetDateTime.now());
        }
        p.setName(name);
        p.setDescription(description);
        p.setCustomerId(customer.getId());
        p.setStartDate(start);
        p.setDueDate(due);
        p.setPriority(priority);
        p = projects.saveAndFlush(p);
        if (projectId == null && team > 0) assignment(a, p, team, 0, "Khởi tạo dự án");
        if (projectId == null) notifications.projectCreated(a, p);
        audit.log(
                a,
                projectId == null ? "CREATE_PROJECT" : "UPDATE_PROJECT",
                "PROJECT",
                p.getId(),
                name
        );
        return params("id", p.getId());
    }

    private ProjectAssignment assignment(Actor a, Project project, long team, long user, String note) {
        ProjectAssignment h = new ProjectAssignment();
        h.setProjectId(project.getId());
        h.setAssigneeId(user == 0 ? null : user);
        h.setTeamId(team == 0 ? null : team);
        h.setAssignedById(a.id);
        h.setNote(note);
        return assignments.save(h);
    }

    @Transactional
    public void assign(Actor a, long id, Map<String, Object> b) {
        Project old = accessible(a, id, true);
        String status = old.getStatus();
        require(!status.equals("COMPLETED") && !status.equals("CANCELLED"), 409, "Dự án đã đóng");
        long team, user;
        if (a.role.equals("LEADER")) {
            a.need("PROJECT_CREATE_DEPT");
            team = Input.number(b, "team_id");
            require(team > 0, 400, "Cần chọn Nhóm");
            links.activeTeam(team, old.getDepartmentId());
            user = zero(old.getTeamId()) == team ? zero(old.getAssigneeId()) : 0;
            require(
                    requests.countByProjectIdAndStatus(id, "PENDING") == 0,
                    409,
                    "Cần xử lý yêu cầu xóa trước khi chuyển Nhóm"
            );
            require(
                    zero(old.getTeamId()) == team || taskRepo.countByProjectId(id) == 0,
                    409,
                    "Dự án đã có đầu việc giao cho nhân viên của Nhóm hiện tại, không thể chuyển Nhóm"
            );
        } else {
            a.need("PROJECT_ASSIGN");
            require(a.role.equals("TEAM_LEADER"), 403, "Chỉ trưởng nhóm được phân công nhân viên");
            team = zero(old.getTeamId());
            links.activeTeam(team, old.getDepartmentId());
            user = Input.number(b, "assignee_id");
            require(user > 0, 400, "Cần chọn nhân viên phụ trách");
            // Khóa ghi nhân viên trước khi ghi: luồng khóa/chuyển nhân viên khóa cùng bản ghi rồi mới kiểm tra dự án đang mở.
            links.employee(user, team, true);
        }
        require(old.getVersion() == Input.version(b), 409, "Dự án đã thay đổi, vui lòng tải lại");
        Set<Long> membersBefore = notifications.memberIds(old);
        old.setTeamId(team);
        old.setAssigneeId(user == 0 ? null : user);
        old.setVersion(old.getVersion() + 1);
        old.setUpdatedAt(OffsetDateTime.now());
        projects.saveAndFlush(old);
        ProjectAssignment history = assignment(a, old, team, user, Input.text(b, "note", 2000, false));
        notifications.memberAdded(a, old, membersBefore, history.getId());
        audit.log(a, "ASSIGN_PROJECT", "PROJECT", id, "Nhóm " + team + ", nhân viên " + user);
    }

    /**
     * Tiến độ dự án được tính tự động từ checklist; không còn ghi trực tiếp qua API.
     */
    public void progress(Actor a, long id, Map<String, Object> b) {
        throw new ApiError(
                409,
                "Tiến độ dự án được tính tự động từ các đầu việc. Hãy cập nhật tiến độ ở từng đầu việc."
        );
    }

    @Transactional
    public void review(Actor a, long id, Map<String, Object> b) {
        a.need("PROJECT_REVIEW");
        require(a.role.equals("TEAM_LEADER"), 403, "Chỉ trưởng nhóm được kiểm tra hoàn thành");
        Project old = accessible(a, id, true);
        require(b.get("accepted") instanceof Boolean, 400, "Cần chọn kết quả xử lý");
        require(b.get("progress") == null, 400, "Tiến độ dự án được tính tự động, không nhập thủ công");
        boolean accepted = Boolean.TRUE.equals(b.get("accepted"));
        require(old.getStatus().equals("PENDING_REVIEW"), 409, "Dự án chưa chờ kiểm tra");
        require(old.getVersion() == Input.version(b), 409, "Dự án đã được cập nhật, vui lòng tải lại");
        if (accepted) {
            require(
                    taskRepo.countByProjectIdAndStatusNot(id, "DONE") == 0,
                    409,
                    "Còn đầu việc chưa hoàn thành"
            );
            updateProgress(a, old, b, 100, ProjectRules.review("PENDING_REVIEW", true, 100), "REVIEW_PROJECT");
            return;
        }
        String content = Input.text(b, "content", 3000, true);
        require(b.get("reopen_task_ids") instanceof List, 400, "Cần chọn đầu việc cần mở lại");
        tasks.reopenForReview(a, id, (List<?>) b.get("reopen_task_ids"), content);
        audit.log(a, "REVIEW_PROJECT", "PROJECT", id, "Trả lại: " + content);
    }

    private void updateProgress(Actor a, Project p, Map<String, Object> b, int value, String status, String action) {
        String content = Input.text(b, "content", 3000, true);
        require(p.getVersion() == Input.version(b), 409, "Dự án đã được cập nhật, vui lòng tải lại");
        p.setProgress(value);
        p.setStatus(status);
        p.setVersion(p.getVersion() + 1);
        p.setUpdatedAt(OffsetDateTime.now());
        projects.saveAndFlush(p);
        ProjectProgressUpdate h = new ProjectProgressUpdate();
        h.setProjectId(p.getId());
        h.setProgress(value);
        h.setStatus(status);
        h.setContent(content);
        h.setCreatedById(a.id);
        h = updates.saveAndFlush(h);
        audit.log(a, action, "PROJECT", p.getId(), status + " " + value + "%");
        if (status.equals("COMPLETED")) notifications.completed(a, p, h.getId());
    }

    @Transactional
    public void cancel(Actor a, long id, Map<String, Object> b) {
        canEdit(a);
        Project old = accessible(a, id, true);
        require(
                !Arrays.asList("COMPLETED", "CANCELLED").contains(old.getStatus()),
                409,
                "Dự án đã đóng"
        );
        updateProgress(a, old, b, old.getProgress(), "CANCELLED", "CANCEL_PROJECT");
    }

    @Transactional
    public Object requestDelete(Actor a, long id, Map<String, Object> b) {
        a.need("DELETE_REQUEST");
        Project old = accessible(a, id, true);
        require(zero(old.getAssigneeId()) == a.id, 403, "Chỉ người phụ trách được gửi yêu cầu");
        require(
                requests.countByProjectIdAndStatus(id, "PENDING") == 0,
                409,
                "Dự án đã có yêu cầu đang chờ duyệt"
        );
        ProjectDeleteRequest r = new ProjectDeleteRequest();
        r.setProjectId(old.getId());
        r.setRequestedById(a.id);
        r.setReason(Input.text(b, "reason", 2000, true));
        r = requests.saveAndFlush(r);
        audit.log(a, "REQUEST_DELETE", "PROJECT", id, "YC" + r.getId());
        return params("id", r.getId());
    }

    /** Yêu cầu xóa trong phạm vi (Trưởng nhóm duyệt: của Nhóm; còn lại: của mình), lọc theo trạng thái, phân trang phía server. */
    @Transactional(readOnly = true)
    public Object requests(Actor a, String status, int page, int size) {
        require(
                a.permissions.contains("DELETE_REQUEST") || a.permissions.contains("DELETE_APPROVE"),
                403,
                "Không có quyền xem yêu cầu xóa"
        );
        Long team = a.permissions.contains("DELETE_APPROVE") && a.role.equals("TEAM_LEADER") ? a.teamId : null;
        Page<ProjectDeleteRequest> result = requests.findAll(
                DeleteRequestSpecs.search(team, a.id, status),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"))
        );
        Lookup names = lookups.forDeleteRequests(result.getContent());
        return Paging.result(
                result.getContent().stream().map(r -> Views.deleteRequest(r, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    @Transactional
    public void decide(Actor a, long id, Map<String, Object> b) {
        a.need("DELETE_APPROVE");
        require(a.role.equals("TEAM_LEADER"), 403, "Chỉ trưởng nhóm được phê duyệt xóa");
        ProjectDeleteRequest ref = found(requests.findById(id));
        // Khóa dự án trước rồi mới khóa yêu cầu, cùng thứ tự với các thao tác khác trên dự án.
        Project project = found(projects.lockById(ref.getProjectId()));
        require(zero(project.getTeamId()) == a.teamId && a.teamId > 0, 404, ApiError.NOT_FOUND);
        ProjectDeleteRequest r = found(requests.lockById(id));
        require(
                r.getStatus().equals("PENDING") && project.getDeletedAt() == null,
                409,
                "Yêu cầu đã được xử lý hoặc dự án đã xóa"
        );
        require(b.get("accepted") instanceof Boolean, 400, "Cần chọn kết quả xử lý");
        boolean accepted = Boolean.TRUE.equals(b.get("accepted"));
        String note = Input.text(b, "review_note", 2000, !accepted);
        r.setStatus(accepted ? "APPROVED" : "REJECTED");
        r.setReviewNote(note);
        r.setReviewedById(a.id);
        r.setReviewedAt(OffsetDateTime.now());
        requests.save(r);
        if (accepted) {
            project.setDeletedAt(OffsetDateTime.now());
            project.setDeletedById(a.id);
            project.setDeleteReason(r.getReason());
            project.setVersion(project.getVersion() + 1);
            project.setUpdatedAt(OffsetDateTime.now());
            projects.save(project);
        }
        audit.log(a, accepted ? "APPROVE_DELETE" : "REJECT_DELETE", "PROJECT", project.getId(), note);
    }
}
