package vn.pims.job;

import vn.pims.entity.ScheduledJob;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Tính thời điểm chạy kế tiếp của lịch hằng ngày (giờ chạy + múi giờ của job).
 */
public final class JobSchedules {
    private JobSchedules() {
    }

    /** Lần chạy đầu tiên sau now (nghiêm ngặt): hôm nay nếu giờ chạy còn ở phía trước, ngược lại ngày mai. */
    public static OffsetDateTime nextAfter(ScheduledJob job, OffsetDateTime now) {
        ZoneId zone = ZoneId.of(job.getTimezone());
        ZonedDateTime n = now.atZoneSameInstant(zone);
        ZonedDateTime candidate = n.toLocalDate().atTime(job.getRunTime()).atZone(zone);
        if (!candidate.isAfter(n)) candidate = n.toLocalDate().plusDays(1).atTime(job.getRunTime()).atZone(zone);
        return candidate.toOffsetDateTime();
    }
}
