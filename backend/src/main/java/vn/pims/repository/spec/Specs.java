package vn.pims.repository.spec;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Predicate;

/**
 * Tiện ích dùng chung cho các Specification.
 */
public final class Specs {
    private Specs() {
    }

    /** Tìm chuỗi con không phân biệt hoa thường (tương đương ILIKE '%q%'); ký tự % _ trong q được escape. */
    public static Predicate contains(CriteriaBuilder cb, Expression<String> field, String q) {
        String escaped = q.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return cb.like(cb.lower(field), "%" + escaped + "%", '\\');
    }
}
