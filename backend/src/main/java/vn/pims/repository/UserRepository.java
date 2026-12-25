package vn.pims.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.User;

import javax.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    @Query("select u from User u where u.id = :id and u.active = true")
    Optional<User> findActiveById(@Param("id") Long id);

    Optional<User> findByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(@Param("id") Long id);

    /** Nhân viên đang hoạt động trong Nhóm; khóa ghi để người nhận việc không bị chuyển Nhóm giữa chừng. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id and u.teamId = :team and u.roleCode = 'EMPLOYEE' and u.active = true")
    Optional<User> lockEmployee(@Param("id") Long id, @Param("team") Long team);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select u from User u where u.id = :id and u.teamId = :team and u.roleCode = 'EMPLOYEE' and u.active = true")
    Optional<User> shareEmployee(@Param("id") Long id, @Param("team") Long team);

    @Query("select u from User u where u.teamId = :team and u.roleCode = 'EMPLOYEE' and u.active = true order by u.fullName")
    List<User> activeEmployees(@Param("team") Long team);

    long countByRoleCodeAndActiveTrue(String role);

    /** Trưởng nhóm đang hoạt động của Nhóm. */
    @Query("select u from User u where u.teamId = :team and u.roleCode = 'TEAM_LEADER' and u.active = true")
    List<User> activeTeamLeaders(@Param("team") Long teamId);

    /** Mọi tài khoản đang hoạt động của Nhóm. */
    @Query("select u from User u where u.teamId = :team and u.active = true")
    List<User> activeInTeam(@Param("team") Long teamId);

    /** Ban lãnh đạo đang hoạt động của Phòng. */
    @Query("select u from User u where u.departmentId = :dept and u.roleCode = 'LEADER' and u.active = true")
    List<User> activeLeadersOfDepartment(@Param("dept") Long departmentId);

    long countByTeamId(Long teamId);

    /** Số Trưởng nhóm đang hoạt động của Nhóm, không tính một tài khoản (đang sửa). */
    @Query("select count(u) from User u where u.teamId = :team and u.roleCode = 'TEAM_LEADER' and u.active = true and u.id <> :except")
    long countActiveTeamLeaders(@Param("team") Long teamId, @Param("except") Long exceptUserId);

    /** Trưởng nhóm đang hoạt động của các Nhóm: (teamId, họ tên). */
    @Query("select u.teamId, u.fullName from User u where u.teamId in :ids and u.roleCode = 'TEAM_LEADER' and u.active = true")
    List<Object[]> leadersOf(@Param("ids") Collection<Long> teamIds);

    /** Số thành viên đang hoạt động của các Nhóm: (teamId, số lượng). */
    @Query("select u.teamId, count(u) from User u where u.teamId in :ids and u.active = true group by u.teamId")
    List<Object[]> memberCounts(@Param("ids") Collection<Long> teamIds);

    /** Họ tên tài khoản theo lô: (id, fullName). */
    @Query("select u.id, u.fullName from User u where u.id in :ids")
    List<Object[]> names(@Param("ids") Collection<Long> ids);

    /** Khóa toàn bộ thao tác sửa tài khoản trong một giao dịch (giữ ràng buộc quản trị/trưởng nhóm). */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(73401) AS text)", nativeQuery = true)
    String lockUserChanges();

    List<User> findByDepartmentId(Long departmentId, Sort sort);

    List<User> findByTeamId(Long teamId, Sort sort);
}
