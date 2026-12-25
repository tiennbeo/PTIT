package vn.pims.repository.spec;

import org.springframework.data.jpa.domain.Specification;
import vn.pims.entity.Project;
import vn.pims.entity.ProjectDeleteRequest;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;
import java.util.Arrays;

import static vn.pims.exception.ApiError.require;

/**
 * Tìm yêu cầu xóa dự án theo phạm vi và trạng thái.
 */
public final class DeleteRequestSpecs {
    private DeleteRequestSpecs() {
    }

    /** approverTeamId != null: yêu cầu của dự án thuộc Nhóm đó; ngược lại: yêu cầu do chính người dùng gửi. */
    public static Specification<ProjectDeleteRequest> search(Long approverTeamId, long requesterId, String status) {
        if (!status.isEmpty())
            require(Arrays.asList("PENDING", "APPROVED", "REJECTED").contains(status), 400, "Trạng thái không hợp lệ");
        return (r, query, cb) -> {
            Predicate p;
            if (approverTeamId != null) {
                Subquery<Long> projects = query.subquery(Long.class);
                Root<Project> pr = projects.from(Project.class);
                projects.select(pr.<Long>get("id")).where(cb.equal(pr.get("teamId"), approverTeamId));
                p = r.<Long>get("projectId").in(projects);
            } else {
                p = cb.equal(r.get("requestedById"), requesterId);
            }
            return status.isEmpty() ? p : cb.and(p, cb.equal(r.get("status"), status));
        };
    }
}
