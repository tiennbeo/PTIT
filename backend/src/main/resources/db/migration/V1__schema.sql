CREATE TABLE departments
(
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE
);
CREATE TABLE teams
(
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    department_id BIGINT       NOT NULL REFERENCES departments,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    UNIQUE (department_id, name)
);
CREATE TABLE roles
(
    code VARCHAR(30) PRIMARY KEY,
    name VARCHAR(80) NOT NULL
);
CREATE TABLE permissions
(
    code VARCHAR(50) PRIMARY KEY,
    name VARCHAR(120) NOT NULL
);
CREATE TABLE role_permissions
(
    role       VARCHAR(30) REFERENCES roles,
    permission VARCHAR(50) REFERENCES permissions,
    PRIMARY KEY (role, permission)
);
CREATE TABLE users
(
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(60)  NOT NULL UNIQUE,
    full_name     VARCHAR(150) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(30)  NOT NULL REFERENCES roles,
    department_id BIGINT REFERENCES departments,
    team_id       BIGINT REFERENCES teams,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    token_version INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (role = 'ADMIN' OR department_id IS NOT NULL),
    CHECK (role NOT IN ('TEAM_LEADER', 'EMPLOYEE') OR team_id IS NOT NULL)
);
CREATE
UNIQUE INDEX one_active_team_leader ON users(team_id) WHERE role='TEAM_LEADER' AND active;
CREATE TABLE customers
(
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(30)  NOT NULL UNIQUE DEFAULT ('KH' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 12))),
    name          VARCHAR(180) NOT NULL,
    contact_name  VARCHAR(150) NOT NULL,
    phone         VARCHAR(30),
    email         VARCHAR(150),
    address       TEXT,
    notes         TEXT,
    department_id BIGINT       NOT NULL REFERENCES departments,
    created_by    BIGINT       NOT NULL REFERENCES users,
    created_at    TIMESTAMPTZ  NOT NULL        DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL        DEFAULT now(),
    version       BIGINT       NOT NULL        DEFAULT 0
);
CREATE TABLE projects
(
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(30)  NOT NULL UNIQUE DEFAULT ('DA' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 12))),
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    customer_id   BIGINT       NOT NULL REFERENCES customers,
    department_id BIGINT       NOT NULL REFERENCES departments,
    team_id       BIGINT REFERENCES teams,
    assignee_id   BIGINT REFERENCES users,
    start_date    DATE         NOT NULL,
    due_date      DATE         NOT NULL,
    priority      VARCHAR(20)  NOT NULL        DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    status        VARCHAR(30)  NOT NULL        DEFAULT 'NOT_STARTED' CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS',
                                                                                       'PENDING_REVIEW', 'COMPLETED',
                                                                                       'CANCELLED')),
    progress      INT          NOT NULL        DEFAULT 0 CHECK (progress BETWEEN 0 AND 100),
    created_by    BIGINT       NOT NULL REFERENCES users,
    created_at    TIMESTAMPTZ  NOT NULL        DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL        DEFAULT now(),
    deleted_at    TIMESTAMPTZ,
    deleted_by    BIGINT REFERENCES users,
    delete_reason TEXT,
    version       BIGINT       NOT NULL        DEFAULT 0,
    CHECK (start_date <= due_date),
    CHECK (assignee_id IS NULL OR team_id IS NOT NULL),
    CHECK ((status = 'NOT_STARTED' AND progress = 0) OR (status = 'IN_PROGRESS' AND progress BETWEEN 1 AND 99) OR
           (status IN ('PENDING_REVIEW', 'COMPLETED') AND progress = 100) OR status = 'CANCELLED')
);
CREATE TABLE project_assignments
(
    id          BIGSERIAL PRIMARY KEY,
    project_id  BIGINT      NOT NULL REFERENCES projects,
    assignee_id BIGINT REFERENCES users,
    team_id     BIGINT REFERENCES teams,
    assigned_by BIGINT      NOT NULL REFERENCES users,
    note        TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE project_progress_updates
(
    id         BIGSERIAL PRIMARY KEY,
    project_id BIGINT      NOT NULL REFERENCES projects,
    progress   INT         NOT NULL CHECK (progress BETWEEN 0 AND 100),
    status     VARCHAR(30) NOT NULL,
    content    TEXT        NOT NULL,
    created_by BIGINT      NOT NULL REFERENCES users,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE project_delete_requests
(
    id           BIGSERIAL PRIMARY KEY,
    project_id   BIGINT      NOT NULL REFERENCES projects,
    requested_by BIGINT      NOT NULL REFERENCES users,
    reason       TEXT        NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by  BIGINT REFERENCES users,
    review_note  TEXT,
    reviewed_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE
UNIQUE INDEX one_pending_request ON project_delete_requests(project_id) WHERE status='PENDING';
CREATE TABLE audit_logs
(
    id          BIGSERIAL PRIMARY KEY,
    actor_id    BIGINT REFERENCES users,
    action      VARCHAR(80) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   BIGINT,
    details     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE refresh_tokens
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE
INDEX projects_scope_idx ON projects(department_id,team_id,assignee_id) WHERE deleted_at IS NULL;
CREATE
INDEX projects_due_idx ON projects(due_date) WHERE deleted_at IS NULL;
CREATE
INDEX progress_project_idx ON project_progress_updates(project_id,created_at DESC);
CREATE
INDEX customer_department_idx ON customers(department_id);
CREATE
INDEX audit_date_idx ON audit_logs(created_at DESC);
CREATE
INDEX refresh_user_idx ON refresh_tokens(user_id);
CREATE
INDEX request_project_idx ON project_delete_requests(project_id);
INSERT INTO roles
VALUES ('ADMIN', 'Quản trị hệ thống'),
       ('LEADER', 'Ban lãnh đạo'),
       ('TEAM_LEADER', 'Trưởng nhóm'),
       ('EMPLOYEE', 'Nhân viên');
INSERT INTO permissions
VALUES ('USER_MANAGE', 'Quản lý tài khoản'),
       ('ORG_MANAGE', 'Quản lý Phòng và Nhóm'),
       ('PERMISSION_MANAGE', 'Phân quyền'),
       ('AUDIT_VIEW', 'Xem Audit Log'),
       ('PROJECT_VIEW', 'Xem dự án theo phạm vi'),
       ('PROJECT_CREATE_DEPT', 'Tạo/sửa dự án Phòng'),
       ('PROJECT_CREATE_TEAM', 'Tạo/sửa dự án Nhóm'),
       ('PROJECT_ASSIGN', 'Phân công nhân viên'),
       ('PROJECT_PROGRESS', 'Cập nhật tiến độ cá nhân'),
       ('PROJECT_REVIEW', 'Kiểm tra hoàn thành'),
       ('CUSTOMER_MANAGE', 'Quản lý khách hàng theo phạm vi'),
       ('DELETE_REQUEST', 'Gửi yêu cầu xóa'),
       ('DELETE_APPROVE', 'Phê duyệt xóa'),
       ('REPORT_VIEW', 'Xem và xuất báo cáo');
INSERT INTO role_permissions
SELECT 'ADMIN', code
FROM permissions
WHERE code IN ('USER_MANAGE', 'ORG_MANAGE', 'PERMISSION_MANAGE', 'AUDIT_VIEW');
INSERT INTO role_permissions
SELECT 'LEADER', code
FROM permissions
WHERE code IN ('PROJECT_VIEW', 'PROJECT_CREATE_DEPT', 'REPORT_VIEW');
INSERT INTO role_permissions
SELECT 'TEAM_LEADER', code
FROM permissions
WHERE code IN
      ('PROJECT_VIEW', 'PROJECT_CREATE_TEAM', 'PROJECT_ASSIGN', 'PROJECT_REVIEW', 'DELETE_APPROVE', 'REPORT_VIEW');
INSERT INTO role_permissions
SELECT 'EMPLOYEE', code
FROM permissions
WHERE code IN ('PROJECT_VIEW', 'PROJECT_PROGRESS', 'CUSTOMER_MANAGE', 'DELETE_REQUEST');
