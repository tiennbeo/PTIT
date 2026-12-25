package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Department;
import vn.pims.entity.Team;
import vn.pims.entity.User;

import javax.persistence.criteria.Predicate;

/**
 * Tìm tài khoản, thành viên và Nhóm theo từ khóa.
 */
public final class UserSpecs {
    private UserSpecs() {
    }

    /** Tên đăng nhập hoặc họ tên chứa từ khóa. */
    public static Specification<User> search(String q) {
        String key = q == null ? "" : q.trim();
        return (r, query, cb) -> key.isEmpty()
                ? cb.conjunction()
                : cb.or(Specs.contains(cb, r.get("username"), key), Specs.contains(cb, r.get("fullName"), key));
    }

    /** Thành viên thuộc một Nhóm (nếu có teamId) hoặc mọi Nhóm, họ tên chứa từ khóa. */
    public static Specification<User> members(Long teamId, String q) {
        String key = q == null ? "" : q.trim();
        return (r, query, cb) -> {
            Predicate p = cb.isNotNull(r.get("teamId"));
            if (teamId != null) p = cb.and(p, cb.equal(r.get("teamId"), teamId));
            if (!key.isEmpty()) p = cb.and(p, Specs.contains(cb, r.get("fullName"), key));
            return p;
        };
    }

    /** Nhóm theo Phòng (nếu có) và tên Nhóm chứa từ khóa. */
    public static Specification<Team> teams(Long departmentId, String q) {
        String key = q == null ? "" : q.trim();
        return (r, query, cb) -> {
            Predicate p = cb.conjunction();
            if (departmentId != null) p = cb.and(p, cb.equal(r.get("departmentId"), departmentId));
            if (!key.isEmpty()) p = cb.and(p, Specs.contains(cb, r.get("name"), key));
            return p;
        };
    }

    /** Phòng theo tên chứa từ khóa. */
    public static Specification<Department> departments(String q) {
        String key = q == null ? "" : q.trim();
        return (r, query, cb) -> key.isEmpty() ? cb.conjunction() : Specs.contains(cb, r.get("name"), key);
    }
}
