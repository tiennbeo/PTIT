package vn.pims.service;

import vn.pims.entity.Project;

import java.util.Collections;
import java.util.Map;

/**
 * Tên và thông tin hiển thị của các đối tượng được tham chiếu bằng ID, nạp theo lô (một truy vấn mỗi loại)
 * để dựng danh sách mà không phát sinh truy vấn cho từng dòng. Xem {@link Lookups}.
 */
public final class Lookup {
    private final Map<Long, String> users, teams, departments, customers;
    private final Map<Long, Project> projects;

    Lookup(
            Map<Long, String> users,
            Map<Long, String> teams,
            Map<Long, String> departments,
            Map<Long, String> customers,
            Map<Long, Project> projects
    ) {
        this.users = users;
        this.teams = teams;
        this.departments = departments;
        this.customers = customers;
        this.projects = projects;
    }

    public static Lookup empty() {
        return new Lookup(Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap());
    }

    /** Họ tên tài khoản (null nếu không có ID hoặc bản ghi không còn). */
    public String user(Long id) {
        return id == null ? null : users.get(id);
    }

    public String team(Long id) {
        return id == null ? null : teams.get(id);
    }

    public String department(Long id) {
        return id == null ? null : departments.get(id);
    }

    public String customer(Long id) {
        return id == null ? null : customers.get(id);
    }

    public Project project(Long id) {
        return id == null ? null : projects.get(id);
    }
}
