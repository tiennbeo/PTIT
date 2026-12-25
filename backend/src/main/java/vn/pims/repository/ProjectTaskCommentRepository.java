package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.pims.entity.ProjectTaskComment;

import java.util.List;

public interface ProjectTaskCommentRepository extends JpaRepository<ProjectTaskComment, Long> {
    List<ProjectTaskComment> findByTaskIdOrderByIdAsc(Long taskId);
}
