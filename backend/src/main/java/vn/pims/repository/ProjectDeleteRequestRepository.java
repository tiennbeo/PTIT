package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.pims.entity.ProjectDeleteRequest;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface ProjectDeleteRequestRepository
        extends JpaRepository<ProjectDeleteRequest, Long>, JpaSpecificationExecutor<ProjectDeleteRequest> {
    long countByProjectIdAndStatus(Long projectId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ProjectDeleteRequest r where r.id = :id")
    Optional<ProjectDeleteRequest> lockById(@Param("id") Long id);
}
