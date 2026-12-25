-- Giao việc và theo dõi tiến độ theo đầu việc (checklist dự án).
CREATE TABLE project_tasks
(
    id           BIGSERIAL PRIMARY KEY,
    project_id   BIGINT       NOT NULL REFERENCES projects,
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    assignee_id  BIGINT       NOT NULL REFERENCES users,
    assigned_by  BIGINT       NOT NULL REFERENCES users,
    assigned_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    due_date     DATE,
    status       VARCHAR(20)  NOT NULL DEFAULT 'TODO',
    progress     INT          NOT NULL DEFAULT 0,
    completed_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT project_tasks_title_chk CHECK (length(btrim(title)) > 0),
    CONSTRAINT project_tasks_status_chk CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
    CONSTRAINT project_tasks_progress_chk CHECK (progress BETWEEN 0 AND 100),
    CONSTRAINT project_tasks_status_progress_chk CHECK (
            (status = 'TODO' AND progress = 0) OR
            (status = 'IN_PROGRESS' AND progress BETWEEN 1 AND 99) OR
            (status = 'DONE' AND progress = 100)),
    CONSTRAINT project_tasks_completed_chk CHECK ((status = 'DONE') = (completed_at IS NOT NULL))
);
CREATE INDEX project_tasks_project_idx ON project_tasks (project_id, id);
CREATE INDEX project_tasks_assignee_idx ON project_tasks (assignee_id, status, due_date);
CREATE INDEX project_tasks_assignee_time_idx ON project_tasks (assignee_id, assigned_at DESC);

CREATE TABLE project_task_events
(
    id              BIGSERIAL PRIMARY KEY,
    task_id         BIGINT      NOT NULL REFERENCES project_tasks,
    actor_id        BIGINT      NOT NULL REFERENCES users,
    action          VARCHAR(30) NOT NULL,
    old_status      VARCHAR(20),
    new_status      VARCHAR(20),
    old_progress    INT,
    new_progress    INT,
    old_assignee_id BIGINT REFERENCES users,
    new_assignee_id BIGINT REFERENCES users,
    note            TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT project_task_events_action_chk CHECK (action IN
                                                     ('CREATED', 'REASSIGNED', 'PROGRESS_UPDATED', 'REOPENED',
                                                      'COMMENTED', 'ATTACHED'))
);
CREATE INDEX project_task_events_task_idx ON project_task_events (task_id, id);

CREATE TABLE project_task_comments
(
    id         BIGSERIAL PRIMARY KEY,
    task_id    BIGINT      NOT NULL REFERENCES project_tasks,
    author_id  BIGINT      NOT NULL REFERENCES users,
    content    TEXT        NOT NULL CHECK (length(btrim(content)) > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX project_task_comments_task_idx ON project_task_comments (task_id, id);

CREATE TABLE project_task_attachments
(
    id            BIGSERIAL PRIMARY KEY,
    task_id       BIGINT       NOT NULL REFERENCES project_tasks,
    uploaded_by   BIGINT       NOT NULL REFERENCES users,
    original_name VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(80)  NOT NULL UNIQUE,
    content_type  VARCHAR(120) NOT NULL,
    size_bytes    BIGINT       NOT NULL CHECK (size_bytes > 0),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX project_task_attachments_task_idx ON project_task_attachments (task_id, id);
