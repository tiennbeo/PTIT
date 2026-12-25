package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.ScheduledJobRun;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ScheduledJobRunRepository extends JpaRepository<ScheduledJobRun, Long>, JpaSpecificationExecutor<ScheduledJobRun> {
    Optional<ScheduledJobRun> findFirstByJobIdOrderByIdDesc(Long jobId);

    Optional<ScheduledJobRun> findFirstByJobIdAndStatus(Long jobId, String status);

    long countByJobId(Long jobId);

    long countByJobIdAndStatus(Long jobId, String status);

    /** Giải phóng quyền chạy của các lượt RUNNING không còn nhịp tim (ứng dụng dừng/chết giữa chừng). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ScheduledJobRun r set r.status = 'FAILED', r.finishedAt = :now, r.errorMessage = :reason "
            + "where r.status = 'RUNNING' and r.heartbeatAt < :cutoff")
    int interruptStale(@Param("cutoff") OffsetDateTime cutoff, @Param("now") OffsetDateTime now, @Param("reason") String reason);

    /** Khi ứng dụng dừng êm: giải phóng ngay các lượt đang chạy của chính instance này. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ScheduledJobRun r set r.status = 'FAILED', r.finishedAt = :now, r.errorMessage = :reason "
            + "where r.status = 'RUNNING' and r.runner = :runner")
    int interruptOwn(@Param("runner") String runner, @Param("now") OffsetDateTime now, @Param("reason") String reason);
}
