package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.pims.entity.ProjectTaskEvent;

import java.util.List;

public interface ProjectTaskEventRepository extends JpaRepository<ProjectTaskEvent, Long> {
    List<ProjectTaskEvent> findByTaskIdOrderByIdAsc(Long taskId);
}
