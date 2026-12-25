package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Customer;
import vn.pims.entity.Project;
import vn.pims.model.Actor;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static vn.pims.exception.ApiError.require;

/**
 * Điều kiện tìm kiếm dự án: phạm vi theo vai trò và các bộ lọc của màn hình Dự án / Báo cáo.
 */
public final class ProjectSpecs {
    public static final List<String> STATUSES = Arrays.asList("NOT_STARTED", "IN_PROGRESS", "PENDING_REVIEW", "COMPLETED", "CANCELLED");
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private ProjectSpecs() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    /** Dự án chưa xóa mềm. */
    public static Specification<Project> notDeleted() {
        return (r, q, cb) -> cb.isNull(r.get("deletedAt"));
    }

    /** Phạm vi dữ liệu: Admin tất cả, Lãnh đạo theo Phòng, Trưởng nhóm theo Nhóm, Nhân viên theo người phụ trách. */
    public static Specification<Project> scope(Actor a) {
        return (r, q, cb) -> {
            switch (a.role) {
                case "ADMIN":
                    return cb.conjunction();
                case "LEADER":
                    return cb.equal(r.get("departmentId"), a.departmentId);
                case "TEAM_LEADER":
                    return cb.equal(r.get("teamId"), a.teamId);
                default:
                    return cb.equal(r.get("assigneeId"), a.id);
            }
        };
    }

    public static Specification<Project> overdue() {
        return (r, q, cb) -> cb.and(
                cb.lessThan(r.<LocalDate>get("dueDate"), today()),
                cb.not(r.get("status").in("COMPLETED", "CANCELLED"))
        );
    }

    /** Danh sách có phạm vi + bộ lọc q, status, department_id, team_id, assignee_id, from, to, overdue. */
    public static Specification<Project> search(Actor a, Map<String, String> f) {
        String q = f.getOrDefault("q", "").trim();
        String status = f.getOrDefault("status", "");
        if (!status.isEmpty()) require(STATUSES.contains(status), 400, "Trạng thái không hợp lệ");
        LocalDate from = date(f, "from"), to = date(f, "to");
        if (from != null && to != null) require(!from.isAfter(to), 400, "Khoảng ngày không hợp lệ");
        Long dept = number(f, "department_id"), team = number(f, "team_id"), assignee = number(f, "assignee_id");

        Specification<Project> spec = Specification.where(notDeleted()).and(scope(a));
        if (!q.isEmpty()) spec = spec.and((r, query, cb) -> {
            // Khách hàng tra qua ID bằng truy vấn con (không còn quan hệ entity).
            Subquery<Long> customers = query.subquery(Long.class);
            Root<Customer> c = customers.from(Customer.class);
            customers.select(c.<Long>get("id")).where(Specs.contains(cb, c.<String>get("name"), q));
            Predicate byCustomer = r.<Long>get("customerId").in(customers);
            return cb.or(Specs.contains(cb, r.get("name"), q), Specs.contains(cb, r.get("code"), q), byCustomer);
        });
        if (!status.isEmpty()) spec = spec.and((r, query, cb) -> cb.equal(r.get("status"), status));
        if (dept != null) spec = spec.and((r, query, cb) -> cb.equal(r.get("departmentId"), dept));
        if (team != null) spec = spec.and((r, query, cb) -> cb.equal(r.get("teamId"), team));
        if (assignee != null) spec = spec.and((r, query, cb) -> cb.equal(r.get("assigneeId"), assignee));
        if (from != null) spec = spec.and((r, query, cb) -> cb.greaterThanOrEqualTo(r.<LocalDate>get("startDate"), from));
        if (to != null) spec = spec.and((r, query, cb) -> cb.lessThanOrEqualTo(r.<LocalDate>get("startDate"), to));
        if ("true".equals(f.get("overdue"))) spec = spec.and(overdue());
        return spec;
    }

    private static LocalDate date(Map<String, String> f, String key) {
        String v = f.get(key);
        return v == null || v.isEmpty() ? null : LocalDate.parse(v);
    }

    private static Long number(Map<String, String> f, String key) {
        String v = f.get(key);
        return v == null || v.isEmpty() ? null : Long.parseLong(v);
    }
}
