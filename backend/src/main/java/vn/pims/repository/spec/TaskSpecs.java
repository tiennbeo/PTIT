package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Project;
import vn.pims.entity.ProjectTask;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;

import static vn.pims.exception.ApiError.require;

/**
 * Tìm đầu việc: công việc được giao cho tôi, và checklist của một dự án.
 */
public final class TaskSpecs {
    private TaskSpecs() {
    }

    /** scope: open (chưa DONE, dự án chưa hủy), done, all. Dự án đã xóa mềm bị loại. */
    public static Specification<ProjectTask> mine(long userId, String scope) {
        require(scope.equals("open") || scope.equals("done") || scope.equals("all"), 400, "Bộ lọc không hợp lệ");
        return (r, query, cb) -> {
            Subquery<Long> projects = query.subquery(Long.class);
            Root<Project> p = projects.from(Project.class);
            Predicate alive = cb.isNull(p.get("deletedAt"));
            if (scope.equals("open")) alive = cb.and(alive, cb.notEqual(p.get("status"), "CANCELLED"));
            projects.select(p.<Long>get("id")).where(alive);
            Predicate mine = cb.and(cb.equal(r.get("assigneeId"), userId), r.<Long>get("projectId").in(projects));
            if (scope.equals("done")) return cb.and(mine, cb.equal(r.get("status"), "DONE"));
            if (scope.equals("open")) return cb.and(mine, cb.notEqual(r.get("status"), "DONE"));
            return mine;
        };
    }

    /** Đầu việc của dự án; assigneeId != null: chỉ việc của người đó (nhân viên). */
    public static Specification<ProjectTask> ofProject(long projectId, Long assigneeId) {
        return (r, query, cb) -> {
            Predicate p = cb.equal(r.get("projectId"), projectId);
            return assigneeId == null ? p : cb.and(p, cb.equal(r.get("assigneeId"), assigneeId));
        };
    }
}
