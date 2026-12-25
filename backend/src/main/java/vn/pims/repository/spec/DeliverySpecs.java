package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.NotificationDelivery;

import javax.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Lọc nhật ký Email/Zalo theo kênh, sự kiện, trạng thái và khoảng ngày (theo giờ Việt Nam, gồm cả ngày đầu và ngày cuối).
 */
public final class DeliverySpecs {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DeliverySpecs() {
    }

    public static Specification<NotificationDelivery> filter(String channel, String event, String status, LocalDate from, LocalDate to, Long runId) {
        return (r, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (channel != null && !channel.isEmpty()) all.add(cb.equal(r.get("channel"), channel));
            if (event != null && !event.isEmpty()) all.add(cb.equal(r.get("eventCode"), event));
            if (status != null && !status.isEmpty()) all.add(cb.equal(r.get("status"), status));
            if (runId != null) all.add(cb.equal(r.get("jobRunId"), runId));
            if (from != null)
                all.add(cb.greaterThanOrEqualTo(r.<OffsetDateTime>get("createdAt"), from.atStartOfDay(ZONE).toOffsetDateTime()));
            if (to != null)
                all.add(cb.lessThan(r.<OffsetDateTime>get("createdAt"), to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime()));
            return cb.and(all.toArray(new Predicate[0]));
        };
    }
}
