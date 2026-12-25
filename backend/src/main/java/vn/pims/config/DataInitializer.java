package vn.pims.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.*;
import vn.pims.repository.*;
import vn.pims.util.Input;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.time.OffsetDateTime;
import java.util.List;
import javax.persistence.EntityManager;


/**
 * Chạy mỗi lần khởi động, sau khi Flyway và Hibernate (ddl-auto=update) đã tạo/cập nhật bảng.
 * Bản ghi nào đã có thì bỏ qua, không ghi đè.
 * <p>
 * 1. Index / unique index mà JPA không mô tả được (kể cả index có điều kiện WHERE).
 * 2. Dữ liệu hệ thống (mọi profile): roles, permissions, role_permissions.
 * 3. Dữ liệu minh họa theo README (mọi profile trừ prod, tắt bằng DEMO_SEED=false):
 * 2 Phòng, 4 Nhóm, 15 tài khoản, 12 khách hàng, 22 dự án (4 đã xóa mềm),
 * lịch sử phân công/tiến độ và yêu cầu xóa ở đủ ba trạng thái.
 * <p>
 * Chạy trước BootstrapAdmin vì class đó cần bảng roles.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DataInitializer implements CommandLineRunner {

    /**
     * Tên giữ đúng tên PostgreSQL tự đặt khi chạy V1__schema.sql, để DB cũ không bị tạo trùng.
     */
    private static final String[] INDEXES = {
            "CREATE UNIQUE INDEX IF NOT EXISTS departments_name_key ON departments(name)",
            "CREATE UNIQUE INDEX IF NOT EXISTS teams_department_id_name_key ON teams(department_id,name)",
            "CREATE UNIQUE INDEX IF NOT EXISTS users_username_key ON users(username)",
            "CREATE UNIQUE INDEX IF NOT EXISTS users_email_key ON users(email)",
            "CREATE UNIQUE INDEX IF NOT EXISTS customers_code_key ON customers(code)",
            "CREATE UNIQUE INDEX IF NOT EXISTS projects_code_key ON projects(code)",
            "CREATE UNIQUE INDEX IF NOT EXISTS refresh_tokens_token_hash_key ON refresh_tokens(token_hash)",
            "CREATE UNIQUE INDEX IF NOT EXISTS one_active_team_leader ON users(team_id) WHERE role='TEAM_LEADER' AND active",
            "CREATE UNIQUE INDEX IF NOT EXISTS one_pending_request ON project_delete_requests(project_id) WHERE status='PENDING'",
            "CREATE INDEX IF NOT EXISTS projects_scope_idx ON projects(department_id,team_id,assignee_id) WHERE deleted_at IS NULL",
            "CREATE INDEX IF NOT EXISTS projects_due_idx ON projects(due_date) WHERE deleted_at IS NULL",
            "CREATE INDEX IF NOT EXISTS progress_project_idx ON project_progress_updates(project_id,created_at DESC)",
            "CREATE INDEX IF NOT EXISTS customer_department_idx ON customers(department_id)",
            "CREATE INDEX IF NOT EXISTS audit_date_idx ON audit_logs(created_at DESC)",
            "CREATE INDEX IF NOT EXISTS refresh_user_idx ON refresh_tokens(user_id)",
            "CREATE INDEX IF NOT EXISTS request_project_idx ON project_delete_requests(project_id)",
    };

    private static final String ROLES =
            "INSERT INTO roles(code,name) VALUES " +
                    "('ADMIN','Quản trị hệ thống'),('LEADER','Ban lãnh đạo'),('TEAM_LEADER','Trưởng nhóm'),('EMPLOYEE','Nhân viên') " +
                    "ON CONFLICT (code) DO NOTHING";

    private static final String PERMISSIONS =
            "INSERT INTO permissions(code,name) VALUES " +
                    "('USER_MANAGE','Quản lý tài khoản'),('ORG_MANAGE','Quản lý Phòng và Nhóm'),('PERMISSION_MANAGE','Phân quyền'),('AUDIT_VIEW','Xem Audit Log')," +
                    "('PROJECT_VIEW','Xem dự án theo phạm vi'),('PROJECT_CREATE_DEPT','Tạo/sửa dự án Phòng'),('PROJECT_CREATE_TEAM','Tạo/sửa dự án Nhóm')," +
                    "('PROJECT_ASSIGN','Phân công nhân viên'),('PROJECT_PROGRESS','Cập nhật tiến độ cá nhân'),('PROJECT_REVIEW','Kiểm tra hoàn thành')," +
                    "('CUSTOMER_MANAGE','Quản lý khách hàng theo phạm vi'),('DELETE_REQUEST','Gửi yêu cầu xóa'),('DELETE_APPROVE','Phê duyệt xóa'),('REPORT_VIEW','Xem và xuất báo cáo'),('NOTIFICATION_MANAGE','Cấu hình thông báo'),('NOTIFICATION_LOG_VIEW','Xem nhật ký Email/Zalo'),('JOB_MANAGE','Quản lý job theo lịch') " +
                    "ON CONFLICT (code) DO NOTHING";

    private static final String[] ROLE_PERMISSIONS = {
            "INSERT INTO role_permissions(role,permission) SELECT 'ADMIN',code FROM permissions WHERE code IN ('USER_MANAGE','ORG_MANAGE','PERMISSION_MANAGE','AUDIT_VIEW','NOTIFICATION_MANAGE','NOTIFICATION_LOG_VIEW','JOB_MANAGE')",
            "INSERT INTO role_permissions(role,permission) SELECT 'LEADER',code FROM permissions WHERE code IN ('PROJECT_VIEW','PROJECT_CREATE_DEPT','REPORT_VIEW')",
            "INSERT INTO role_permissions(role,permission) SELECT 'TEAM_LEADER',code FROM permissions WHERE code IN ('PROJECT_VIEW','PROJECT_CREATE_TEAM','PROJECT_ASSIGN','PROJECT_REVIEW','DELETE_APPROVE','REPORT_VIEW')",
            "INSERT INTO role_permissions(role,permission) SELECT 'EMPLOYEE',code FROM permissions WHERE code IN ('PROJECT_VIEW','PROJECT_PROGRESS','CUSTOMER_MANAGE','DELETE_REQUEST')",
    };

    // ---- Dữ liệu minh họa (khớp bảng "Tài khoản minh họa" trong README) ----
    private static final String[] DEPARTMENTS = {"Phòng Công nghệ", "Phòng Giải pháp"};
    private static final String[] LEADER_NAMES = {"Nguyễn Hoàng Minh", "Đỗ Thanh Bình"};
    private static final String[] TEAMS = {"Phát triển Web", "Ứng dụng", "Hạ tầng", "Tư vấn"};
    private static final String[] CUSTOMERS = {"Công ty An Phát", "Công ty Bình Minh", "Công ty Thành Công"};
    private static final String[] PROJECTS = {
            "Website thương mại điện tử",
            "Ứng dụng quản lý kho",
            "Cổng thông tin nội bộ",
            "Hệ thống nhân sự",
            "Ứng dụng chăm sóc khách hàng",
    };
    private static final String[] PROJECT_STATUS = {"NOT_STARTED", "IN_PROGRESS", "PENDING_REVIEW", "COMPLETED", "IN_PROGRESS"};
    private static final int[] PROJECT_PROGRESS = {0, 45, 100, 100, 70};

    private final EntityManager em;
    private final DepartmentRepository departments;
    private final TeamRepository teams;
    private final UserRepository users;
    private final RoleRepository roles;
    private final CustomerRepository customers;
    private final ProjectRepository projects;
    private final ProjectAssignmentRepository assignments;
    private final ProjectProgressUpdateRepository progressUpdates;
    private final ProjectDeleteRequestRepository deleteRequests;
    private final AuditLogRepository auditLogs;
    private final PasswordEncoder encoder;
    private final Environment env;
    private final boolean demoSeed;
    private final String demoPassword;
    private String demoHash;

    public DataInitializer(
            EntityManager em,
            DepartmentRepository departments,
            TeamRepository teams,
            UserRepository users,
            RoleRepository roles,
            CustomerRepository customers,
            ProjectRepository projects,
            ProjectAssignmentRepository assignments,
            ProjectProgressUpdateRepository progressUpdates,
            ProjectDeleteRequestRepository deleteRequests,
            AuditLogRepository auditLogs,
            PasswordEncoder encoder,
            Environment env,
            @Value("${app.demo-seed:true}") boolean demoSeed,
            @Value("${app.demo-password:}") String demoPassword
    ) {
        this.em = em;
        this.departments = departments;
        this.teams = teams;
        this.users = users;
        this.roles = roles;
        this.customers = customers;
        this.projects = projects;
        this.assignments = assignments;
        this.progressUpdates = progressUpdates;
        this.deleteRequests = deleteRequests;
        this.auditLogs = auditLogs;
        this.encoder = encoder;
        this.env = env;
        this.demoSeed = demoSeed;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (String sql : INDEXES) exec(sql);
        exec(ROLES);
        exec(PERMISSIONS);
        // Phân quyền có thể được sửa qua màn hình Phân quyền, nên chỉ gán mặc định khi bảng còn trống.
        // Nếu chèn lại mỗi lần khởi động, quyền đã bị gỡ sẽ tự xuất hiện lại.
        Number grants = (Number) em.createNativeQuery("SELECT count(*) FROM role_permissions").getSingleResult();
        if (grants.longValue() == 0) {
            for (String sql : ROLE_PERMISSIONS) exec(sql);
        }
        // Chạy mặc định với mọi profile, trừ prod (mật khẩu demo ai cũng biết).
        // Muốn tắt: DEMO_SEED=false.
        if (demoSeed && !env.acceptsProfiles(Profiles.of("prod"))) seedDemo();
    }

    private void seedDemo() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        User admin = user("admin", "Quản trị hệ thống", "ADMIN", null, null);
        int index = 0;
        for (int d = 1; d <= 2; d++) {
            Department dept = department(DEPARTMENTS[d - 1]);
            user("leader" + d, LEADER_NAMES[d - 1], "LEADER", dept, null);
            List<Customer> customerList = new ArrayList<>();
            for (int t = 1; t <= 2; t++) {
                index++;
                Team team = team(dept, "Nhóm " + TEAMS[index - 1]);
                User lead = user("lead" + index, "Trưởng nhóm " + index, "TEAM_LEADER", dept, team);
                User nv1 = user("nv" + (index * 2 - 1), "Nguyễn Minh Anh " + index, "EMPLOYEE", dept, team);
                User nv2 = user("nv" + (index * 2), "Lê Thu Hà " + index, "EMPLOYEE", dept, team);
                for (int c = 0; c < 3; c++) {
                    customerList.add(customer(dept, c % 2 == 0 ? nv1 : nv2, index, c));
                }
                for (int n = 0; n < 5; n++) {
                    Customer customer = customerList.get(customerList.size() - 3 + (n % 3));
                    teamProject(today, dept, team, lead, n % 2 == 0 ? nv1 : nv2, customer, index, n);
                }
            }
            departmentProject(today, dept, customerList.get(0), admin, d);
        }
        if (auditLogs.countByAction("SEED_DEMO") == 0) {
            AuditLog l = new AuditLog();
            l.setActorId(admin.getId());
            l.setAction("SEED_DEMO");
            l.setEntityType("SYSTEM");
            l.setDetails("Đã khởi tạo dữ liệu minh họa cho 2 Phòng");
            auditLogs.save(l);
        }
    }

    private Department department(String name) {
        return departments.findByName(name).orElseGet(() -> {
            Department d = new Department();
            d.setName(name);
            return departments.saveAndFlush(d);
        });
    }

    private Team team(Department dept, String name) {
        return teams.findByDepartmentIdAndName(dept.getId(), name).orElseGet(() -> {
            Team t = new Team();
            t.setName(name);
            t.setDepartmentId(dept.getId());
            return teams.saveAndFlush(t);
        });
    }

    /**
     * Tài khoản đã có (theo username) thì giữ nguyên, kể cả mật khẩu.
     */
    private User user(String username, String name, String role, Department dept, Team team) {
        return users.findByUsername(username).orElseGet(() -> {
            User u = new User();
            u.setUsername(username);
            u.setFullName(name);
            u.setEmail(username + "@example.com");
            u.setPasswordHash(demoHash());
            u.setRoleCode(roles.findById(role).orElseThrow(() -> new IllegalStateException("Thiếu vai trò " + role)).getCode());
            u.setDepartmentId(dept == null ? null : dept.getId());
            u.setTeamId(team == null ? null : team.getId());
            return users.saveAndFlush(u);
        });
    }

    private Customer customer(Department dept, User owner, int index, int c) {
        String name = CUSTOMERS[c] + " " + index;
        return customers.findByDepartmentIdAndName(dept.getId(), name).orElseGet(() -> {
            Customer x = new Customer();
            x.setName(name);
            x.setContactName("Khách hàng " + index + "-" + c);
            x.setPhone("090" + index + "12345" + c);
            x.setEmail("kh" + index + c + "@example.com");
            x.setAddress("Hà Nội");
            x.setDepartmentId(dept.getId());
            x.setCreatedById(owner.getId());
            return customers.saveAndFlush(x);
        });
    }

    /**
     * Dự án đã có (theo Phòng + tên) thì bỏ qua cả lịch sử phân công/tiến độ/yêu cầu xóa đi kèm.
     */
    private void teamProject(LocalDate today, Department dept, Team team, User lead, User assignee, Customer customer, int index, int n) {
        String name = PROJECTS[n] + " – Nhóm " + index;
        if (projects.existsByDepartmentIdAndName(dept.getId(), name)) return;
        String status = PROJECT_STATUS[n];
        int progress = PROJECT_PROGRESS[n];
        Project p = new Project();
        p.setName(name);
        p.setDescription("Dự án minh họa cho quy trình quản lý thông tin và tiến độ.");
        p.setCustomerId(customer.getId());
        p.setDepartmentId(dept.getId());
        p.setTeamId(team.getId());
        p.setAssigneeId(assignee.getId());
        p.setStartDate(today.minusDays(20 + n));
        p.setDueDate(n == 1 ? today.minusDays(2) : today.plusDays(10 + n));
        p.setPriority(n == 1 ? "HIGH" : "MEDIUM");
        p.setStatus(status);
        p.setProgress(progress);
        p.setCreatedById(lead.getId());
        p = projects.saveAndFlush(p);
        ProjectAssignment h = new ProjectAssignment();
        h.setProjectId(p.getId());
        h.setAssigneeId(assignee.getId());
        h.setTeamId(team.getId());
        h.setAssignedById(lead.getId());
        h.setNote("Phân công ban đầu");
        assignments.save(h);
        if (progress > 0) {
            ProjectProgressUpdate u = new ProjectProgressUpdate();
            u.setProjectId(p.getId());
            u.setProgress(progress);
            u.setStatus(status);
            u.setContent("Cập nhật dữ liệu minh họa");
            u.setCreatedById(assignee.getId());
            progressUpdates.save(u);
        }
        if (n == 0) request(p, assignee, "Thông tin dự án bị tạo trùng, đề nghị kiểm tra", "PENDING", null, null);
        if (n == 1) request(p, assignee, "Đề nghị bỏ dự án thử nghiệm", "REJECTED", lead, "Dự án vẫn đang triển khai");
        if (n == 4) {
            request(p, assignee, "Bản ghi bị tạo trùng", "APPROVED", lead, "Đồng ý xóa bản ghi trùng");
            p.setDeletedAt(OffsetDateTime.now());
            p.setDeletedById(lead.getId());
            p.setDeleteReason("Bản ghi bị tạo trùng");
            projects.save(p);
        }
    }

    private void request(Project p, User requester, String reason, String status, User reviewer, String note) {
        ProjectDeleteRequest r = new ProjectDeleteRequest();
        r.setProjectId(p.getId());
        r.setRequestedById(requester.getId());
        r.setReason(reason);
        r.setStatus(status);
        if (reviewer != null) {
            r.setReviewedById(reviewer.getId());
            r.setReviewNote(note);
            r.setReviewedAt(OffsetDateTime.now());
        }
        deleteRequests.save(r);
    }

    /**
     * Dự án cấp Phòng, chưa giao Nhóm.
     */
    private void departmentProject(LocalDate today, Department dept, Customer customer, User admin, int d) {
        String name = "Dự án mới cấp Phòng " + d;
        if (projects.existsByDepartmentIdAndName(dept.getId(), name)) return;
        Project p = new Project();
        p.setName(name);
        p.setDescription("Chờ giao Nhóm phụ trách");
        p.setCustomerId(customer.getId());
        p.setDepartmentId(dept.getId());
        p.setStartDate(today);
        p.setDueDate(today.plusDays(30));
        p.setCreatedById(admin.getId());
        projects.save(p);
    }

    /**
     * Chỉ băm (và kiểm tra) mật khẩu khi thật sự cần tạo tài khoản mới.
     */
    private String demoHash() {
        if (demoHash == null) {
            Input.password(demoPassword);
            demoHash = encoder.encode(demoPassword);
        }
        return demoHash;
    }

    private void exec(String sql) {
        em.createNativeQuery(sql).executeUpdate();
    }
}
