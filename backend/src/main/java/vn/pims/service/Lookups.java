package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.pims.entity.*;
import vn.pims.repository.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dựng {@link Lookup} cho từng loại danh sách: gom ID cần tra rồi nạp theo lô.
 */
@Component
@RequiredArgsConstructor
public class Lookups {
    private final UserRepository users;
    private final TeamRepository teams;
    private final DepartmentRepository departments;
    private final CustomerRepository customers;
    private final ProjectRepository projects;

    /** Gom ID theo loại rồi nạp. */
    public final class Builder {
        private final Set<Long> user = new HashSet<>(), team = new HashSet<>(), department = new HashSet<>(),
                customer = new HashSet<>(), project = new HashSet<>();

        public Builder user(Long id) {
            if (id != null) user.add(id);
            return this;
        }

        public Builder team(Long id) {
            if (id != null) team.add(id);
            return this;
        }

        public Builder department(Long id) {
            if (id != null) department.add(id);
            return this;
        }

        public Builder customer(Long id) {
            if (id != null) customer.add(id);
            return this;
        }

        public Builder project(Long id) {
            if (id != null) project.add(id);
            return this;
        }

        public Lookup build() {
            Map<Long, Project> byId = project.isEmpty()
                    ? Collections.emptyMap()
                    : projects.findAllById(project).stream().collect(Collectors.toMap(Project::getId, Function.identity()));
            return new Lookup(
                    names(user, users::names),
                    names(team, teams::names),
                    names(department, departments::names),
                    names(customer, customers::names),
                    byId
            );
        }
    }

    public Builder builder() {
        return new Builder();
    }

    private static Map<Long, String> names(Set<Long> ids, Function<Collection<Long>, List<Object[]>> query) {
        if (ids.isEmpty()) return Collections.emptyMap();
        Map<Long, String> m = new HashMap<>();
        for (Object[] r : query.apply(ids)) m.put((Long) r[0], (String) r[1]);
        return m;
    }

    public Lookup forProjects(Collection<Project> list) {
        Builder b = builder();
        for (Project p : list) b.customer(p.getCustomerId()).team(p.getTeamId()).user(p.getAssigneeId()).department(p.getDepartmentId());
        return b.build();
    }

    public Lookup forProgressUpdates(Collection<ProjectProgressUpdate> list) {
        Builder b = builder();
        for (ProjectProgressUpdate u : list) b.user(u.getCreatedById());
        return b.build();
    }

    public Lookup forAssignments(Collection<ProjectAssignment> list) {
        Builder b = builder();
        for (ProjectAssignment h : list) b.user(h.getAssigneeId()).user(h.getAssignedById()).team(h.getTeamId());
        return b.build();
    }

    public Lookup forUsers(Collection<User> list) {
        Builder b = builder();
        for (User u : list) b.department(u.getDepartmentId()).team(u.getTeamId());
        return b.build();
    }

    public Lookup forAuditLogs(Collection<AuditLog> list) {
        Builder b = builder();
        for (AuditLog l : list) b.user(l.getActorId());
        return b.build();
    }

    public Lookup forDeleteRequests(Collection<ProjectDeleteRequest> list) {
        Builder b = builder();
        for (ProjectDeleteRequest r : list) b.project(r.getProjectId()).user(r.getRequestedById()).user(r.getReviewedById());
        return b.build();
    }

    public Lookup forTasks(Collection<ProjectTask> list) {
        Builder b = builder();
        for (ProjectTask t : list) b.project(t.getProjectId()).user(t.getAssigneeId()).user(t.getAssignedById());
        return b.build();
    }

    public Lookup forNotifications(Collection<Notification> list) {
        Builder b = builder();
        for (Notification n : list) b.project(n.getProjectId()).user(n.getActorId());
        return b.build();
    }
}
