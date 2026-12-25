package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.AuditLog;

import vn.pims.entity.User;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;

/**
 * Tìm nhật ký hệ thống theo hành động, loại đối tượng hoặc tên người thao tác.
 */
public final class AuditSpecs {
    private AuditSpecs() {
    }

    public static Specification<AuditLog> search(String q) {
        String key = q == null ? "" : q.trim();
        return (r, query, cb) -> key.isEmpty()
                ? cb.conjunction()
                : cb.or(
                Specs.contains(cb, r.get("action"), key),
                Specs.contains(cb, r.get("entityType"), key),
                r.<Long>get("actorId").in(actors(query, cb, key))
        );
    }

    /** ID các tài khoản có họ tên chứa từ khóa (người thao tác được tra qua ID). */
    private static Subquery<Long> actors(CriteriaQuery<?> query, CriteriaBuilder cb, String key) {
        Subquery<Long> sq = query.subquery(Long.class);
        Root<User> u = sq.from(User.class);
        sq.select(u.<Long>get("id")).where(Specs.contains(cb, u.<String>get("fullName"), key));
        return sq;
    }
}
