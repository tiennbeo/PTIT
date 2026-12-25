package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.*;
import vn.pims.model.Actor;
import vn.pims.repository.*;
import vn.pims.repository.spec.AuditSpecs;
import vn.pims.repository.spec.UserSpecs;
import vn.pims.util.Input;
import vn.pims.util.Paging;

import java.util.*;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

@Service
@RequiredArgsConstructor
public class OrganizationService {
    private final DepartmentRepository departments;
    private final TeamRepository teams;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final RefreshTokenRepository tokens;
    private final ProjectRepository projects;
    private final AuditLogRepository logs;
    private final Audit audit;
    private final PasswordEncoder encoder;
    private final LinkGuard links;
    private final Lookups lookups;
    private final RolePermissionRepository rolePermissions;


    private static Pageable pageable(int page, int size, Sort sort) {
        return PageRequest.of(Paging.page(page), Paging.size(size), sort);
    }

    /** Danh mục cho các ô chọn (không phân trang: số lượng nhỏ, cố định theo phạm vi). */
    @Transactional(readOnly = true)
    public Object options(Actor a) {
        boolean admin = a.role.equals("ADMIN");
        List<Map<String, Object>> deptRows = departments.findAll(Sort.by("id")).stream()
                .filter(d -> admin || d.getId() == a.departmentId)
                .map(d -> params("id", d.getId(), "name", d.getName()))
                .collect(Collectors.toList());
        List<Map<String, Object>> teamRows = teams.findAll(Sort.by("id")).stream()
                .filter(t -> admin || t.getDepartmentId() == a.departmentId)
                .map(t -> params("id", t.getId(), "name", t.getName(), "department_id", t.getDepartmentId(), "active", t.getActive()))
                .collect(Collectors.toList());
        Sort byName = Sort.by("fullName");
        List<User> scoped = admin
                ? users.findAll(byName)
                : a.role.equals("LEADER")
                ? users.findByDepartmentId(a.departmentId, byName)
                : users.findByTeamId(a.teamId, byName);
        List<Map<String, Object>> userRows = scoped.stream()
                .map(u -> params(
                        "id", u.getId(),
                        "full_name", u.getFullName(),
                        "role", u.getRoleCode(),
                        "team_id", u.getTeamId(),
                        "department_id", u.getDepartmentId(),
                        "active", u.getActive()
                ))
                .collect(Collectors.toList());
        return params("departments", deptRows, "teams", teamRows, "users", userRows);
    }

    /** Danh sách tài khoản: tìm theo tên đăng nhập hoặc họ tên, phân trang phía server. */
    @Transactional(readOnly = true)
    public Object users(Actor a, String q, int page, int size) {
        a.need("USER_MANAGE");
        Page<User> result = users.findAll(UserSpecs.search(q), pageable(page, size, Sort.by("id")));
        Lookup names = lookups.forUsers(result.getContent());
        return Paging.result(result.getContent().stream().map(u -> Views.user(u, names)).collect(Collectors.toList()), result.getTotalElements(), page, size);
    }

    /** Màn hình Phòng & Nhóm: danh sách Nhóm kèm Phòng, Trưởng nhóm, số thành viên. */
    @Transactional(readOnly = true)
    public Object teamPage(Actor a, String q, int page, int size) {
        a.need("ORG_MANAGE");
        Page<Team> result = teams.findAll(UserSpecs.teams(null, q), pageable(page, size, Sort.by("id")));
        List<Long> ids = result.getContent().stream().map(Team::getId).collect(Collectors.toList());
        Map<Long, String> leaders = new HashMap<>();
        Map<Long, Long> counts = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] r : users.leadersOf(ids)) leaders.put((Long) r[0], (String) r[1]);
            for (Object[] r : users.memberCounts(ids)) counts.put((Long) r[0], (Long) r[1]);
        }
        Lookups.Builder nb = lookups.builder();
        result.getContent().forEach(t -> nb.department(t.getDepartmentId()));
        Lookup depts = nb.build();
        List<Map<String, Object>> items = result.getContent().stream()
                .map(t -> params(
                        "id", t.getId(),
                        "name", t.getName(),
                        "department_id", t.getDepartmentId(),
                        "department_name", depts.department(t.getDepartmentId()),
                        "active", t.getActive(),
                        "leader_name", leaders.get(t.getId()),
                        "member_count", counts.getOrDefault(t.getId(), 0L)
                ))
                .collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public Object departmentPage(Actor a, String q, int page, int size) {
        a.need("ORG_MANAGE");
        Page<Department> result = departments.findAll(UserSpecs.departments(q), pageable(page, size, Sort.by("id")));
        List<Long> ids = result.getContent().stream().map(Department::getId).collect(Collectors.toList());
        Map<Long, Long> counts = new HashMap<>();
        if (!ids.isEmpty()) for (Object[] r : teams.countByDepartments(ids)) counts.put((Long) r[0], (Long) r[1]);
        List<Map<String, Object>> items = result.getContent().stream()
                .map(d -> params("id", d.getId(), "name", d.getName(), "team_count", counts.getOrDefault(d.getId(), 0L)))
                .collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public Object memberPage(Actor a, String q, int page, int size) {
        a.need("ORG_MANAGE");
        Page<User> result = users.findAll(UserSpecs.search(q), pageable(page, size, Sort.by("fullName", "id")));
        Lookup names = lookups.forUsers(result.getContent());
        List<Map<String, Object>> items = result.getContent().stream()
                .map(u -> params(
                        "id", u.getId(),
                        "full_name", u.getFullName(),
                        "role", u.getRoleCode(),
                        "team_id", u.getTeamId(),
                        "team_name", names.team(u.getTeamId()),
                        "active", u.getActive()
                ))
                .collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    @Transactional
    public Object saveUser(Actor a, Long userId, Map<String, Object> b) {
        a.need("USER_MANAGE");
        users.lockUserChanges();
        String role = Input.text(b, "role", 30, true);
        require(
                Arrays.asList("ADMIN", "LEADER", "TEAM_LEADER", "EMPLOYEE").contains(role),
                400,
                "Vai trò không hợp lệ"
        );
        long dept = Input.number(b, "department_id"), team = Input.number(b, "team_id");
        if (role.equals("ADMIN")) {
            dept = 0;
            team = 0;
        } else {
            // Liên kết bắt buộc: Phòng phải tồn tại; Nhóm (nếu có) phải đang hoạt động và thuộc đúng Phòng đó.
            links.department(dept);
            if (role.equals("LEADER")) team = 0;
            else links.activeTeam(team, dept);
        }
        boolean active = !Boolean.FALSE.equals(b.get("active"));
        String name = Input.text(b, "full_name", 150, true), email = Input.text(b, "email", 150, true);
        Input.email(email);
        // Định danh Zalo (tùy chọn, tách riêng với email/số điện thoại): không gửi lên thì giữ giá trị cũ, gửi rỗng/null thì gỡ.
        boolean zaloGiven = b.containsKey("zalo_id");
        String zalo = zaloGiven ? Input.text(b, "zalo_id", 64, false) : null;
        if (zalo != null && !zalo.isEmpty()) require(
                zalo.matches("[A-Za-z0-9_.-]{1,64}"),
                400,
                "Định danh Zalo chỉ gồm chữ, số, _, dấu chấm hoặc gạch ngang"
        );
        links.role(role); // liên kết bắt buộc users.role -> roles.code phải tồn tại
        User u;
        if (userId == null) {
            String username = Input.text(b, "username", 60, true);
            require(
                    username.matches("[a-zA-Z0-9_.-]{3,60}"),
                    400,
                    "Tên đăng nhập từ 3 ký tự, chỉ gồm chữ, số, _, dấu chấm hoặc gạch ngang"
            );
            String pass = Input.text(b, "password", 72, true);
            Input.password(pass);
            u = new User();
            u.setUsername(username);
            u.setPasswordHash(encoder.encode(pass));
        } else {
            u = found(users.lockById(userId));
            require(
                    u.getId() != a.id || (role.equals("ADMIN") && active),
                    400,
                    "Không thể tự khóa hoặc đổi vai trò quản trị của mình"
            );
            boolean moved =
                    zero(u.getTeamId()) != team ||
                            zero(u.getDepartmentId()) != dept ||
                            !u.getRoleCode().equals(role) ||
                            !active;
            // Khóa/đổi vai trò/chuyển Nhóm: dự án và đầu việc đang mở phải được bàn giao trước (bản ghi tài khoản đã khóa ghi).
            if (moved) links.requireReleasable(u.getId());
            if (
                    u.getRoleCode().equals("ADMIN") &&
                            Boolean.TRUE.equals(u.getActive()) &&
                            (!role.equals("ADMIN") || !active)
            ) require(
                    users.countByRoleCodeAndActiveTrue("ADMIN") > 1,
                    409,
                    "Phải giữ ít nhất một quản trị đang hoạt động"
            );
            u.setTokenVersion(u.getTokenVersion() + 1);
        }
        u.setFullName(name);
        u.setEmail(email);
        if (zaloGiven) u.setZaloId(zalo.isEmpty() ? null : zalo);
        if (role.equals("TEAM_LEADER") && active) require(
                users.countActiveTeamLeaders(team, u.getId() == null ? 0L : u.getId()) == 0,
                409,
                "Nhóm đã có Trưởng nhóm đang hoạt động"
        );
        u.setRoleCode(role);
        u.setDepartmentId(dept == 0 ? null : dept);
        u.setTeamId(team == 0 ? null : team);
        u.setActive(active);
        u = users.saveAndFlush(u);
        if (userId != null) tokens.deleteByUser(u.getId());
        audit.log(
                a,
                userId == null ? "CREATE_USER" : "UPDATE_USER",
                "USER",
                u.getId(),
                "Vai trò: " + role
        );
        return params("id", u.getId());
    }

    private static long zero(Long id) {
        return id == null ? 0 : id;
    }

    @Transactional
    public void resetPassword(Actor a, long id, Map<String, Object> b) {
        a.need("USER_MANAGE");
        String pass = Input.text(b, "password", 72, true);
        Input.password(pass);
        User u = users.findById(id).orElseThrow(() -> new vn.pims.exception.ApiError(404, "Không tìm thấy tài khoản"));
        u.setPasswordHash(encoder.encode(pass));
        u.setTokenVersion(u.getTokenVersion() + 1);
        users.saveAndFlush(u);
        tokens.deleteByUser(id);
        audit.log(a, "RESET_PASSWORD", "USER", id, "");
    }

    @Transactional
    public Object department(Actor a, Map<String, Object> b) {
        a.need("ORG_MANAGE");
        Department d = new Department();
        d.setName(Input.text(b, "name", 150, true));
        d = departments.saveAndFlush(d);
        audit.log(a, "CREATE_DEPARTMENT", "DEPARTMENT", d.getId(), "");
        return params("id", d.getId());
    }

    @Transactional
    public Object team(Actor a, Long teamId, Map<String, Object> b) {
        a.need("ORG_MANAGE");
        String name = Input.text(b, "name", 150, true);
        long dept = Input.number(b, "department_id");
        Department department = links.department(dept);
        boolean active = !Boolean.FALSE.equals(b.get("active"));
        Team t;
        if (teamId == null) {
            t = new Team();
        } else {
            t = found(teams.lockById(teamId));
            if (t.getDepartmentId() != dept || !active) links.requireTeamUnused(teamId);
        }
        t.setName(name);
        t.setDepartmentId(department.getId());
        t.setActive(active);
        t = teams.saveAndFlush(t);
        audit.log(a, "SAVE_TEAM", "TEAM", t.getId(), name);
        return params("id", t.getId());
    }

    @Transactional(readOnly = true)
    public Object permissions(Actor a) {
        a.need("PERMISSION_MANAGE");
        return params(
                "roles",
                roles.findAll(Sort.by("code")).stream()
                        .map(r -> params("code", r.getCode(), "name", r.getName()))
                        .collect(Collectors.toList()),
                "permissions",
                permissions.findAll(Sort.by("code")).stream()
                        .map(p -> params("code", p.getCode(), "name", p.getName()))
                        .collect(Collectors.toList()),
                "grants",
                rolePermissions.findAll(Sort.by("roleCode", "permissionCode")).stream()
                        .map(g -> params("role", g.getRoleCode(), "permission", g.getPermissionCode()))
                        .collect(Collectors.toList())
        );
    }

    @Transactional
    public void permissions(Actor a, String role, Map<String, Object> b) {
        a.need("PERMISSION_MANAGE");
        found(roles.lockByCode(role));
        Object raw = b.get("permissions");
        require(raw instanceof List, 400, "Danh sách quyền không hợp lệ");
        List<?> values = (List<?>) raw;
        if (role.equals("ADMIN")) require(
                values.containsAll(Arrays.asList("USER_MANAGE", "ORG_MANAGE", "PERMISSION_MANAGE", "AUDIT_VIEW")),
                400,
                "Phải giữ các quyền quản trị thiết yếu"
        );
        Set<String> codes = new HashSet<>();
        for (Object value : values) {
            require(value instanceof String, 400, "Quyền không hợp lệ");
            codes.add((String) value);
        }
        // Liên kết vai trò - quyền: mỗi quyền phải tồn tại; thay toàn bộ liên kết của vai trò (đã khóa hàng vai trò).
        require(permissions.findAllById(codes).size() == codes.size(), 400, "Quyền không tồn tại");
        rolePermissions.deleteByRole(role);
        List<RolePermission> granted = new ArrayList<>();
        for (String code : codes) {
            RolePermission rp = new RolePermission();
            rp.setRoleCode(role);
            rp.setPermissionCode(code);
            granted.add(rp);
        }
        rolePermissions.saveAll(granted);
        rolePermissions.flush();
        audit.log(a, "UPDATE_PERMISSIONS", "ROLE", 0, role + ": " + values);
    }

    /** Nhật ký hệ thống: tìm theo hành động, loại đối tượng, người thao tác; phân trang phía server. */
    @Transactional(readOnly = true)
    public Object logs(Actor a, String q, int page, int size) {
        a.need("AUDIT_VIEW");
        Page<AuditLog> result = logs.findAll(AuditSpecs.search(q), pageable(page, size, Sort.by(Sort.Direction.DESC, "id")));
        Lookup names = lookups.forAuditLogs(result.getContent());
        return Paging.result(result.getContent().stream().map(l -> Views.auditLog(l, names)).collect(Collectors.toList()), result.getTotalElements(), page, size);
    }
}
