package vn.pims.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.pims.entity.ProjectTaskAttachment;

import java.util.List;
import java.util.Optional;

public interface ProjectTaskAttachmentRepository extends JpaRepository<ProjectTaskAttachment, Long> {
    long countByTaskId(Long taskId);

    Optional<ProjectTaskAttachment> findByIdAndTaskId(Long id, Long taskId);

    List<ProjectTaskAttachment> findByTaskIdOrderByIdAsc(Long taskId);
}
