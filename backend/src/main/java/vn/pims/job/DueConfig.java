package vn.pims.job;

import vn.pims.entity.NotificationRule;
import vn.pims.service.NotificationCatalog.Event;

import java.time.LocalDate;
import java.util.Map;

/**
 * Cấu hình nhắc hạn của một loại đối tượng (dự án hoặc đầu việc): ba sự kiện độc lập, số ngày nhắc trước hạn
 * và ngày bắt đầu áp dụng cảnh báo quá hạn.
 */
public final class DueConfig {
    /** Mốc nhắc cho một đối tượng: sự kiện và khóa mốc (đưa vào khóa chống trùng). */
    public static final class Milestone {
        final Event event;
        final String key;

        Milestone(Event event, String key) {
            this.event = event;
            this.key = key;
        }
    }

    private static final LocalDate NEVER = LocalDate.of(1900, 1, 1);

    final Event soon, today, overdue;
    final boolean soonOn, todayOn, overdueOn;
    final int lead;
    final LocalDate overdueFrom;

    DueConfig(Event soon, Event today, Event overdue, Map<String, NotificationRule> rules, LocalDate overdueFrom) {
        this.soon = soon;
        this.today = today;
        this.overdue = overdue;
        this.soonOn = on(rules.get(soon.name()));
        this.todayOn = on(rules.get(today.name()));
        this.overdueOn = on(rules.get(overdue.name()));
        NotificationRule s = rules.get(soon.name());
        this.lead = s == null || s.getLeadDays() == null ? 2 : s.getLeadDays();
        this.overdueFrom = overdueFrom;
    }

    private static boolean on(NotificationRule r) {
        return r != null && Boolean.TRUE.equals(r.getEnabled());
    }

    boolean any() {
        return soonOn || todayOn || overdueOn;
    }

    /** Ngày hạn cần quét cho mốc "trước hạn" (ngày sentinel khi mốc tắt để truy vấn không khớp gì). */
    LocalDate soonDate(LocalDate day) {
        return soonOn ? day.plusDays(lead) : NEVER;
    }

    LocalDate todayDate(LocalDate day) {
        return todayOn ? day : NEVER;
    }

    /** Quá hạn từ ngày overdueFrom; khi mốc tắt trả về chính ngày hôm nay nên khoảng [from, today) rỗng. */
    LocalDate overdueFrom(LocalDate day) {
        return overdueOn ? overdueFrom : day;
    }

    /**
     * Mốc áp dụng cho một hạn, hoặc null: đúng số ngày nhắc trước (không bù mốc đã qua), đúng hôm nay, hoặc đã quá hạn
     * (xét cả khi job lỡ ngày đầu tiên; chỉ với hạn từ ngày overdueFrom để không gửi hàng loạt cho dữ liệu cũ).
     */
    Milestone pick(long days, LocalDate due) {
        if (soonOn && days == lead) return new Milestone(soon, "SOON" + lead);
        if (todayOn && days == 0) return new Milestone(today, "TODAY");
        if (overdueOn && days < 0 && !due.isBefore(overdueFrom)) return new Milestone(overdue, "OVERDUE");
        return null;
    }
}
