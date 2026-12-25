package vn.pims.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.pims.entity.ProjectProgressUpdate;

public interface ProjectProgressUpdateRepository extends JpaRepository<ProjectProgressUpdate, Long> {
    Page<ProjectProgressUpdate> findByProjectId(Long projectId, Pageable pageable);
}
