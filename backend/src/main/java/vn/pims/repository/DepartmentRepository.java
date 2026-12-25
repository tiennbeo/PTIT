package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.Department;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {
    boolean existsByName(String name);

    Optional<Department> findByName(String name);

    /** Tên Phòng theo lô: (id, name). */
    @Query("select d.id, d.name from Department d where d.id in :ids")
    List<Object[]> names(@Param("ids") Collection<Long> ids);
}
