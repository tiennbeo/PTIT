package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.ScheduledJob;

import javax.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface ScheduledJobRepository extends JpaRepository<ScheduledJob, Long> {
    Optional<ScheduledJob> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from ScheduledJob j where j.id = :id")
    Optional<ScheduledJob> lockById(@Param("id") Long id);

    /**
     * Nhận quyền chạy lượt theo lịch một cách nguyên tử: chỉ một instance cập nhật được dòng khớp đúng giá trị
     * nextRunAt đã đọc. Trả 1 nếu nhận được, 0 nếu đã có nơi khác nhận hoặc job vừa bị tạm dừng/đổi lịch.
     */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ScheduledJob j set j.nextRunAt = :next where j.id = :id and j.enabled = true and j.nextRunAt = :expected")
    int claim(@Param("id") Long id, @Param("expected") OffsetDateTime expected, @Param("next") OffsetDateTime next);

    /** Đặt lịch lần đầu khi job đang bật mà chưa có nextRunAt. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ScheduledJob j set j.nextRunAt = :next where j.id = :id and j.enabled = true and j.nextRunAt is null")
    int initSchedule(@Param("id") Long id, @Param("next") OffsetDateTime next);
}
