package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.ProjectTask;
import vn.pims.entity.User;

import javax.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long>, JpaSpecificationExecutor<ProjectTask> {
    @Query("select t.projectId from ProjectTask t where t.id = :id")
    Optional<Long> projectIdOf(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ProjectTask t where t.id = :id")
    Optional<ProjectTask> lockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ProjectTask t where t.id = :id and t.projectId = :project")
    Optional<ProjectTask> lockByIdAndProject(@Param("id") Long id, @Param("project") Long projectId);

    /** Người đang được giao đầu việc trong dự án (đang hoạt động). */
    @Query("select u from User u where u.active = true and u.id in (select t.assigneeId from ProjectTask t where t.projectId = :project)")
    List<User> activeAssignees(@Param("project") Long projectId);

    /** Đầu việc nhỏ nhất của người đó trong dự án, null nếu không có. */
    @Query("select min(t.id) from ProjectTask t where t.projectId = :project and t.assigneeId = :user")
    Long firstTaskIdOf(@Param("project") Long projectId, @Param("user") Long userId);

    /** Đầu việc chưa xong của người đó trong dự án còn mở (chưa xóa mềm, chưa hoàn thành/hủy). */
    @Query("select count(t) from ProjectTask t, Project p where p.id = t.projectId and t.assigneeId = :user "
            + "and t.status <> 'DONE' and p.deletedAt is null and p.status not in ('COMPLETED', 'CANCELLED')")
    long countOpenByAssignee(@Param("user") Long userId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, String status);

    long countByProjectIdAndStatusNot(Long projectId, String status);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select t from ProjectTask t where t.id = :id")
    Optional<ProjectTask> lockShare(@Param("id") Long id);

    /** Số đầu việc đang mở (chưa DONE, dự án chưa xóa mềm/hoàn thành/hủy, có hạn). */
    @Query("select count(t) from ProjectTask t, Project p where p.id = t.projectId and t.dueDate is not null and t.status <> 'DONE' "
            + "and p.deletedAt is null and p.status not in ('COMPLETED', 'CANCELLED')")
    long countOpenWithDue();

    /** ID đầu việc đang mở có hạn trùng một mốc nhắc hoặc đã quá hạn từ ngày overdueFrom; theo lô, tăng dần theo ID. */
    @Query("select t.id from ProjectTask t, Project p where p.id = t.projectId and t.dueDate is not null and t.status <> 'DONE' "
            + "and p.deletedAt is null and p.status not in ('COMPLETED', 'CANCELLED') and t.id > :after "
            + "and (t.dueDate = :soon or t.dueDate = :today or (t.dueDate < :today and t.dueDate >= :overdueFrom)) order by t.id")
    List<Long> dueCandidates(
            @Param("after") Long afterId,
            @Param("soon") LocalDate soon,
            @Param("today") LocalDate today,
            @Param("overdueFrom") LocalDate overdueFrom,
            Pageable page
    );
}
