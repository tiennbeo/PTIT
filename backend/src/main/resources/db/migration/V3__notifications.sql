-- Thông báo trong ứng dụng: ADMIN cấu hình người nhận theo từng sự kiện.

-- Quy tắc theo sự kiện (bật/tắt) và các nhóm người nhận của sự kiện.
CREATE TABLE notification_rules
(
    event_code VARCHAR(40) PRIMARY KEY,
    enabled    BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_by BIGINT REFERENCES users,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT notification_rules_event_chk CHECK (event_code IN
        ('PROJECT_CREATED', 'PROJECT_MEMBER_ADDED', 'TASK_CREATED', 'PROJECT_REACHED_100', 'PROJECT_COMPLETED'))
);

CREATE TABLE notification_rule_recipients
(
    event_code      VARCHAR(40) NOT NULL REFERENCES notification_rules ON DELETE CASCADE,
    recipient_group VARCHAR(40) NOT NULL,
    PRIMARY KEY (event_code, recipient_group),
    CONSTRAINT notification_rule_recipients_group_chk CHECK (recipient_group IN
        ('TASK_ASSIGNEE', 'NEW_MEMBER', 'PROJECT_MEMBERS', 'TEAM_LEADER', 'WHOLE_TEAM', 'DEPT_LEADERS'))
);

-- Mỗi dòng là một thông báo của một người nhận.
-- dedup_key định danh lần phát sinh sự kiện (gắn với bản ghi nghiệp vụ ổn định); cùng người nhận + cùng khóa chỉ có một dòng.
CREATE TABLE notifications
(
    id           BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT       NOT NULL REFERENCES users,
    event_code   VARCHAR(40)  NOT NULL,
    actor_id     BIGINT REFERENCES users,
    project_id   BIGINT REFERENCES projects,
    task_id      BIGINT REFERENCES project_tasks,
    title        VARCHAR(200) NOT NULL,
    message      TEXT         NOT NULL,
    dedup_key    VARCHAR(120) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    read_at      TIMESTAMPTZ,
    CONSTRAINT notifications_dedup_uk UNIQUE (recipient_id, dedup_key),
    CONSTRAINT notifications_event_chk CHECK (event_code IN
        ('PROJECT_CREATED', 'PROJECT_MEMBER_ADDED', 'TASK_CREATED', 'PROJECT_REACHED_100', 'PROJECT_COMPLETED'))
);
-- Danh sách mới nhất của một người nhận.
CREATE INDEX notifications_recipient_latest_idx ON notifications (recipient_id, id DESC);
-- Đếm và lọc thông báo chưa đọc.
CREATE INDEX notifications_recipient_unread_idx ON notifications (recipient_id, id DESC) WHERE read_at IS NULL;
CREATE INDEX notifications_project_idx ON notifications (project_id);
CREATE INDEX notifications_task_idx ON notifications (task_id);

-- Cấu hình mặc định: tất cả sự kiện bật.
INSERT INTO notification_rules (event_code, enabled)
VALUES ('PROJECT_CREATED', TRUE),
       ('PROJECT_MEMBER_ADDED', TRUE),
       ('TASK_CREATED', TRUE),
       ('PROJECT_REACHED_100', TRUE),
       ('PROJECT_COMPLETED', TRUE)
ON CONFLICT (event_code) DO NOTHING;

INSERT INTO notification_rule_recipients (event_code, recipient_group)
VALUES ('PROJECT_CREATED', 'PROJECT_MEMBERS'),
       ('PROJECT_MEMBER_ADDED', 'NEW_MEMBER'),
       ('TASK_CREATED', 'TASK_ASSIGNEE'),
       ('TASK_CREATED', 'TEAM_LEADER'),
       ('PROJECT_REACHED_100', 'TEAM_LEADER'),
       ('PROJECT_REACHED_100', 'DEPT_LEADERS'),
       ('PROJECT_COMPLETED', 'PROJECT_MEMBERS')
ON CONFLICT DO NOTHING;

-- Quyền cấu hình thông báo, cấp cho ADMIN (DB có sẵn không chạy lại phần seed của DataInitializer).
INSERT INTO permissions (code, name)
VALUES ('NOTIFICATION_MANAGE', 'Cấu hình thông báo')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permissions (role, permission)
VALUES ('ADMIN', 'NOTIFICATION_MANAGE')
ON CONFLICT DO NOTHING;
