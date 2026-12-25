package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.Project;

import javax.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> lockById(@Param("id") Long id);

    @Query("select count(p) from Project p where p.assigneeId = :user and p.deletedAt is null "
            + "and p.status not in ('COMPLETED', 'CANCELLED')")
    long countOpenByAssignee(@Param("user") Long userId);

    long countByTeamIdAndDeletedAtIsNull(Long teamId);

    boolean existsByDepartmentIdAndName(Long departmentId, String name);

    /** Khóa đọc: đọc lại trạng thái/hạn hiện tại trong khi xử lý nhắc hạn, thao tác ghi khác phải chờ. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> lockShare(@Param("id") Long id);

    /** Số dự án đang mở (chưa xóa mềm, chưa hoàn thành/hủy): phạm vi quét của job nhắc hạn. */
    @Query("select count(p) from Project p where p.deletedAt is null and p.status not in ('COMPLETED', 'CANCELLED')")
    long countOpen();

    /**
     * ID dự án đang mở có hạn trùng một mốc nhắc (soon, today) hoặc đã quá hạn từ ngày overdueFrom; theo lô, tăng dần theo ID.
     */
    @Query("select p.id from Project p where p.deletedAt is null and p.status not in ('COMPLETED', 'CANCELLED') and p.id > :after "
            + "and (p.dueDate = :soon or p.dueDate = :today or (p.dueDate < :today and p.dueDate >= :overdueFrom)) order by p.id")
    List<Long> dueCandidates(
            @Param("after") Long afterId,
            @Param("soon") LocalDate soon,
            @Param("today") LocalDate today,
            @Param("overdueFrom") LocalDate overdueFrom,
            Pageable page
    );
}
