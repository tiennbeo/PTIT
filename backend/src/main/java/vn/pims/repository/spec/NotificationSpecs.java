package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Notification;
import vn.pims.entity.Project;
import vn.pims.entity.ProjectTask;
import vn.pims.model.Actor;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.util.function.BiFunction;

/**
 * Thông báo mà người dùng hiện còn quyền xem nội dung. Thông báo của dự án đã xóa hoặc ngoài phạm vi
 * (đã chuyển Nhóm, đã bị gỡ khỏi đầu việc, mất quyền PROJECT_VIEW) bị loại khỏi danh sách và bộ đếm.
 * Mọi liên kết được tra qua ID bằng truy vấn con.
 */
public final class NotificationSpecs {
    private NotificationSpecs() {
    }

    /** Dự án của thông báo còn tồn tại (chưa xóa mềm) và thỏa điều kiện thêm. */
    private static Predicate projectMatches(
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            Root<Notification> r,
            BiFunction<Root<Project>, Subquery<Long>, Predicate> extra
    ) {
        Subquery<Long> sq = query.subquery(Long.class);
        Root<Project> p = sq.from(Project.class);
        Predicate cond = cb.and(cb.equal(p.get("id"), r.get("projectId")), cb.isNull(p.get("deletedAt")));
        if (extra != null) cond = cb.and(cond, extra.apply(p, sq));
        sq.select(p.<Long>get("id")).where(cond);
        return cb.exists(sq);
    }

    public static Specification<Notification> visibleTo(Actor a, boolean unreadOnly) {
        return (r, query, cb) -> {
            if (!a.permissions.contains("PROJECT_VIEW")) return cb.disjunction();
            Predicate mine = cb.equal(r.get("recipientId"), a.id);
            if (unreadOnly) mine = cb.and(mine, cb.isNull(r.get("readAt")));
            Predicate scope;
            switch (a.role) {
                case "LEADER":
                    scope = projectMatches(query, cb, r, (p, sq) -> cb.equal(p.get("departmentId"), a.departmentId));
                    break;
                case "TEAM_LEADER":
                    scope = projectMatches(query, cb, r, (p, sq) -> cb.equal(p.get("teamId"), a.teamId));
                    break;
                case "EMPLOYEE": {
                    // Thông báo gắn đầu việc: phải đang là người phụ trách đầu việc đó.
                    Subquery<Long> own = query.subquery(Long.class);
                    Root<ProjectTask> t = own.from(ProjectTask.class);
                    own.select(t.<Long>get("id")).where(cb.equal(t.get("id"), r.get("taskId")), cb.equal(t.get("assigneeId"), a.id));
                    Predicate taskLevel = cb.and(
                            cb.isNotNull(r.get("taskId")),
                            cb.exists(own),
                            projectMatches(query, cb, r, null)
                    );
                    // Thông báo cấp dự án: người phụ trách dự án hoặc đang có đầu việc trong dự án.
                    Predicate projectLevel = cb.and(
                            cb.isNull(r.get("taskId")),
                            projectMatches(query, cb, r, (p, sq) -> {
                                Subquery<Long> has = sq.subquery(Long.class);
                                Root<ProjectTask> ot = has.from(ProjectTask.class);
                                has.select(ot.<Long>get("id")).where(
                                        cb.equal(ot.get("projectId"), p.get("id")),
                                        cb.equal(ot.get("assigneeId"), a.id)
                                );
                                return cb.or(cb.equal(p.get("assigneeId"), a.id), cb.exists(has));
                            })
                    );
                    scope = cb.or(taskLevel, projectLevel);
                    break;
                }
                default:
                    return cb.disjunction();
            }
            return cb.and(mine, scope);
        };
    }
}
