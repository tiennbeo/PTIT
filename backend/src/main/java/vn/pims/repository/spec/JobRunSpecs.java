package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.ScheduledJobRun;

import javax.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Lọc lịch sử chạy job theo job, trạng thái, cách kích hoạt và khoảng ngày bắt đầu (giờ Việt Nam, gồm cả hai đầu).
 */
public final class JobRunSpecs {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private JobRunSpecs() {
    }

    public static Specification<ScheduledJobRun> filter(Long jobId, String status, String trigger, LocalDate from, LocalDate to) {
        return (r, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (jobId != null) all.add(cb.equal(r.get("jobId"), jobId));
            if (status != null && !status.isEmpty()) all.add(cb.equal(r.get("status"), status));
            if (trigger != null && !trigger.isEmpty()) all.add(cb.equal(r.get("triggerType"), trigger));
            if (from != null)
                all.add(cb.greaterThanOrEqualTo(r.<OffsetDateTime>get("startedAt"), from.atStartOfDay(ZONE).toOffsetDateTime()));
            if (to != null)
                all.add(cb.lessThan(r.<OffsetDateTime>get("startedAt"), to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime()));
            return cb.and(all.toArray(new Predicate[0]));
        };
    }
}
