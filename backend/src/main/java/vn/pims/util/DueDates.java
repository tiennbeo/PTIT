package vn.pims.util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Quy tắc số ngày còn lại đến hạn, dùng chung cho API, bộ lọc và job nhắc hạn.
 * Tính theo ngày lịch (không theo số giờ chia 24): daysRemaining = ngày hạn - ngày hiện tại, ngày hiện tại lấy theo Asia/Ho_Chi_Minh.
 */
public final class DueDates {
    public static final String NONE = "NONE";
    public static final String UPCOMING = "UPCOMING";
    public static final String TODAY = "TODAY";
    public static final String OVERDUE = "OVERDUE";

    private DueDates() {
    }

    /** Số ngày còn lại: dương = còn, 0 = hôm nay, âm = quá hạn. */
    public static long daysRemaining(LocalDate due, LocalDate today) {
        return ChronoUnit.DAYS.between(today, due);
    }

    /** NONE khi chưa có hạn; còn lại theo số ngày còn lại. */
    public static String state(LocalDate due, LocalDate today) {
        if (due == null) return NONE;
        long days = daysRemaining(due, today);
        return days < 0 ? OVERDUE : days == 0 ? TODAY : UPCOMING;
    }
}
