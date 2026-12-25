package vn.pims.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.Team;

import javax.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long>, JpaSpecificationExecutor<Team> {
    /** Nhóm đang hoạt động của Phòng, khóa đọc: Nhóm không bị ngừng hoạt động/chuyển Phòng giữa lúc kiểm tra và ghi. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select t from Team t where t.id = :id and t.departmentId = :dept and t.active = true")
    Optional<Team> shareActive(@Param("id") Long id, @Param("dept") Long departmentId);

    Optional<Team> findByDepartmentIdAndName(Long departmentId, String name);

    List<Team> findByDepartmentId(Long departmentId, Sort sort);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Team t where t.id = :id")
    Optional<Team> lockById(@Param("id") Long id);

    /** Số Nhóm của các Phòng: (departmentId, số lượng). */
    @Query("select t.departmentId, count(t) from Team t where t.departmentId in :ids group by t.departmentId")
    List<Object[]> countByDepartments(@Param("ids") Collection<Long> departmentIds);

    /** Tên Nhóm theo lô: (id, name). */
    @Query("select t.id, t.name from Team t where t.id in :ids")
    List<Object[]> names(@Param("ids") Collection<Long> ids);
}
