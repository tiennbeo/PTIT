package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Customer;
import vn.pims.entity.Project;
import vn.pims.model.Actor;

import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;

/**
 * Tìm khách hàng: phạm vi theo vai trò và từ khóa (tên, mã, số điện thoại).
 */
public final class CustomerSpecs {
    private CustomerSpecs() {
    }

    public static Specification<Customer> scope(Actor a) {
        return (r, query, cb) -> {
            if (a.role.equals("ADMIN")) return cb.conjunction();
            if (a.role.equals("EMPLOYEE")) {
                // Khách hàng do mình tạo hoặc thuộc dự án mình phụ trách.
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Project> p = sq.from(Project.class);
                sq.select(p.<Long>get("id")).where(
                        cb.equal(p.get("customerId"), r.get("id")),
                        cb.equal(p.get("assigneeId"), a.id),
                        cb.isNull(p.get("deletedAt"))
                );
                return cb.or(cb.equal(r.get("createdById"), a.id), cb.exists(sq));
            }
            return cb.equal(r.get("departmentId"), a.departmentId);
        };
    }

    public static Specification<Customer> search(Actor a, String q) {
        Specification<Customer> spec = scope(a);
        String key = q == null ? "" : q.trim();
        if (key.isEmpty()) return spec;
        return spec.and((r, query, cb) -> cb.or(
                Specs.contains(cb, r.get("name"), key),
                Specs.contains(cb, r.get("code"), key),
                Specs.contains(cb, cb.coalesce(r.<String>get("phone"), ""), key)
        ));
    }
}
