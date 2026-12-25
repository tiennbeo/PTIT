-- Nhắc hạn / cảnh báo quá hạn (dự án và đầu việc) và hạ tầng job theo lịch. Liên kết theo ID, không dùng FOREIGN KEY (xem V4).

-- 1. Sự kiện mới: nới CHECK mã sự kiện của quy tắc và thông báo chuông.
ALTER TABLE notification_rules DROP CONSTRAINT IF EXISTS notification_rules_event_chk;
ALTER TABLE notification_rules
    ADD CONSTRAINT notification_rules_event_chk CHECK (event_code IN
        ('PROJECT_CREATED', 'PROJECT_MEMBER_ADDED', 'TASK_CREATED', 'PROJECT_REACHED_100', 'PROJECT_COMPLETED',
         'PROJECT_DUE_SOON', 'PROJECT_DUE_TODAY', 'PROJECT_OVERDUE',
         'TASK_DUE_SOON', 'TASK_DUE_TODAY', 'TASK_OVERDUE'));
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_event_chk;
ALTER TABLE notifications
    ADD CONSTRAINT notifications_event_chk CHECK (event_code IN
        ('PROJECT_CREATED', 'PROJECT_MEMBER_ADDED', 'TASK_CREATED', 'PROJECT_REACHED_100', 'PROJECT_COMPLETED',
         'PROJECT_DUE_SOON', 'PROJECT_DUE_TODAY', 'PROJECT_OVERDUE',
         'TASK_DUE_SOON', 'TASK_DUE_TODAY', 'TASK_OVERDUE'));

-- Số ngày nhắc trước hạn (chỉ có ý nghĩa với *_DUE_SOON). Mặc định 2 ngày.
ALTER TABLE notification_rules
    ADD COLUMN IF NOT EXISTS lead_days INT NOT NULL DEFAULT 2;
ALTER TABLE notification_rules
    ADD CONSTRAINT notification_rules_lead_days_chk CHECK (lead_days BETWEEN 1 AND 30);

-- Cấu hình mặc định: bật, kênh IN_APP, người nhận gợi ý. Quy tắc dự án và đầu việc độc lập.
INSERT INTO notification_rules (event_code, enabled, lead_days)
VALUES ('PROJECT_DUE_SOON', TRUE, 2),
       ('PROJECT_DUE_TODAY', TRUE, 2),
       ('PROJECT_OVERDUE', TRUE, 2),
       ('TASK_DUE_SOON', TRUE, 2),
       ('TASK_DUE_TODAY', TRUE, 2),
       ('TASK_OVERDUE', TRUE, 2)
ON CONFLICT (event_code) DO NOTHING;
INSERT INTO notification_rule_recipients (event_code, recipient_group)
VALUES ('PROJECT_DUE_SOON', 'TEAM_LEADER'),
       ('PROJECT_DUE_TODAY', 'TEAM_LEADER'),
       ('PROJECT_OVERDUE', 'TEAM_LEADER'),
       ('PROJECT_OVERDUE', 'DEPT_LEADERS'),
       ('TASK_DUE_SOON', 'TASK_ASSIGNEE'),
       ('TASK_DUE_TODAY', 'TASK_ASSIGNEE'),
       ('TASK_OVERDUE', 'TASK_ASSIGNEE'),
       ('TASK_OVERDUE', 'TEAM_LEADER')
ON CONFLICT DO NOTHING;
INSERT INTO notification_rule_channels (event_code, channel)
VALUES ('PROJECT_DUE_SOON', 'IN_APP'),
       ('PROJECT_DUE_TODAY', 'IN_APP'),
       ('PROJECT_OVERDUE', 'IN_APP'),
       ('TASK_DUE_SOON', 'IN_APP'),
       ('TASK_DUE_TODAY', 'IN_APP'),
       ('TASK_OVERDUE', 'IN_APP')
ON CONFLICT DO NOTHING;

-- 2. Nhật ký Email/Zalo: lượt chạy job đã tạo ra dòng đó (null: do thao tác nghiệp vụ).
ALTER TABLE notification_deliveries
    ADD COLUMN IF NOT EXISTS job_run_id BIGINT;
CREATE INDEX IF NOT EXISTS notification_deliveries_run_idx ON notification_deliveries (job_run_id) WHERE job_run_id IS NOT NULL;

-- 3. Job theo lịch. handler do backend đăng ký theo mã (code); không lưu tên class.
CREATE TABLE scheduled_jobs
(
    id                BIGSERIAL PRIMARY KEY,
    code              VARCHAR(50)  NOT NULL UNIQUE,
    name              VARCHAR(150) NOT NULL,
    description       VARCHAR(300),
    enabled           BOOLEAN      NOT NULL DEFAULT TRUE,
    run_time          TIME         NOT NULL DEFAULT TIME '08:00',
    timezone          VARCHAR(50)  NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    -- null khi tạm dừng; app tự tính khi bật/đổi giờ (và khi còn null mà job đang bật).
    next_run_at       TIMESTAMPTZ,
    -- Chỉ cảnh báo quá hạn cho hạn từ ngày này trở đi: không gửi hàng loạt cho dữ liệu quá hạn trước ngày kích hoạt.
    overdue_from_date DATE         NOT NULL,
    updated_by        BIGINT,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
INSERT INTO scheduled_jobs (code, name, description, enabled, run_time, timezone, overdue_from_date)
VALUES ('DUE_DATE_REMINDER', 'Nhắc hạn và cảnh báo quá hạn',
        'Quét hạn của dự án và đầu việc, gửi nhắc trước hạn, đến hạn hôm nay và cảnh báo quá hạn theo cấu hình thông báo.',
        TRUE, TIME '08:00', 'Asia/Ho_Chi_Minh', (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date)
ON CONFLICT (code) DO NOTHING;

-- Lịch sử chạy job. Số liệu có cấu trúc: đối tượng được quét khác với thông báo theo kênh.
CREATE TABLE scheduled_job_runs
(
    id                BIGSERIAL PRIMARY KEY,
    job_id            BIGINT       NOT NULL,
    job_code          VARCHAR(50)  NOT NULL,
    job_name          VARCHAR(150) NOT NULL,
    handler_class     VARCHAR(150) NOT NULL,
    trigger_type      VARCHAR(10)  NOT NULL,
    triggered_by      BIGINT,
    status            VARCHAR(20)  NOT NULL,
    runner            VARCHAR(120),
    started_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    heartbeat_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    finished_at       TIMESTAMPTZ,
    message           VARCHAR(500),
    error_message     VARCHAR(300),
    scanned_projects  INT          NOT NULL DEFAULT 0,
    scanned_tasks     INT          NOT NULL DEFAULT 0,
    eligible_count    INT          NOT NULL DEFAULT 0,
    in_app_created    INT          NOT NULL DEFAULT 0,
    email_simulated   INT          NOT NULL DEFAULT 0,
    email_skipped     INT          NOT NULL DEFAULT 0,
    zalo_simulated    INT          NOT NULL DEFAULT 0,
    zalo_skipped      INT          NOT NULL DEFAULT 0,
    error_count       INT          NOT NULL DEFAULT 0,
    CONSTRAINT scheduled_job_runs_trigger_chk CHECK (trigger_type IN ('SCHEDULED', 'MANUAL')),
    CONSTRAINT scheduled_job_runs_status_chk CHECK (status IN ('RUNNING', 'SUCCESS', 'PARTIAL_SUCCESS', 'FAILED'))
);
-- Mỗi job chỉ có tối đa một lượt RUNNING: đây là khóa nguyên tử giữa nhiều instance và nhiều yêu cầu đồng thời.
CREATE UNIQUE INDEX scheduled_job_runs_one_running_uk ON scheduled_job_runs (job_id) WHERE status = 'RUNNING';
CREATE INDEX scheduled_job_runs_latest_idx ON scheduled_job_runs (id DESC);
CREATE INDEX scheduled_job_runs_job_idx ON scheduled_job_runs (job_id, id DESC);
CREATE INDEX scheduled_job_runs_filter_idx ON scheduled_job_runs (status, trigger_type, started_at DESC);

-- Index phục vụ quét hạn theo ngày.
CREATE INDEX IF NOT EXISTS projects_due_scan_idx ON projects (due_date) WHERE deleted_at IS NULL AND status NOT IN ('COMPLETED', 'CANCELLED');
CREATE INDEX IF NOT EXISTS project_tasks_due_scan_idx ON project_tasks (due_date) WHERE due_date IS NOT NULL AND status <> 'DONE';

-- Quyền quản lý job, cấp cho ADMIN.
INSERT INTO permissions (code, name)
VALUES ('JOB_MANAGE', 'Quản lý job theo lịch')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permissions (role, permission)
VALUES ('ADMIN', 'JOB_MANAGE')
ON CONFLICT DO NOTHING;
