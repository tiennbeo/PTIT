-- Gỡ FOREIGN KEY: các liên kết theo ID do tầng ứng dụng (service) kiểm tra.
-- Giữ nguyên bảng, cột, kiểu dữ liệu, dữ liệu, PRIMARY KEY, NOT NULL, CHECK, UNIQUE và index.
-- Mọi FK trong V1-V3 đều là NO ACTION (chặn xóa/sửa bản ghi được tham chiếu), riêng
-- notification_rule_recipients.event_code là ON DELETE CASCADE (không có luồng nào xóa notification_rules).
-- Ứng dụng không có luồng xóa cứng bản ghi được tham chiếu (dự án chỉ xóa mềm); các luồng khóa/chuyển
-- Nhóm đều được kiểm tra trong service (LinkGuard, OrganizationService, ProjectService, TaskService).

-- 1. Tên constraint do PostgreSQL tự đặt cho cú pháp "REFERENCES" của V1-V3: <bảng>_<cột>_fkey.
ALTER TABLE teams DROP CONSTRAINT IF EXISTS teams_department_id_fkey;
ALTER TABLE role_permissions DROP CONSTRAINT IF EXISTS role_permissions_role_fkey;
ALTER TABLE role_permissions DROP CONSTRAINT IF EXISTS role_permissions_permission_fkey;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_fkey;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_department_id_fkey;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_team_id_fkey;
ALTER TABLE customers DROP CONSTRAINT IF EXISTS customers_department_id_fkey;
ALTER TABLE customers DROP CONSTRAINT IF EXISTS customers_created_by_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_customer_id_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_department_id_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_team_id_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_assignee_id_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_created_by_fkey;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_deleted_by_fkey;
ALTER TABLE project_assignments DROP CONSTRAINT IF EXISTS project_assignments_project_id_fkey;
ALTER TABLE project_assignments DROP CONSTRAINT IF EXISTS project_assignments_assignee_id_fkey;
ALTER TABLE project_assignments DROP CONSTRAINT IF EXISTS project_assignments_team_id_fkey;
ALTER TABLE project_assignments DROP CONSTRAINT IF EXISTS project_assignments_assigned_by_fkey;
ALTER TABLE project_progress_updates DROP CONSTRAINT IF EXISTS project_progress_updates_project_id_fkey;
ALTER TABLE project_progress_updates DROP CONSTRAINT IF EXISTS project_progress_updates_created_by_fkey;
ALTER TABLE project_delete_requests DROP CONSTRAINT IF EXISTS project_delete_requests_project_id_fkey;
ALTER TABLE project_delete_requests DROP CONSTRAINT IF EXISTS project_delete_requests_requested_by_fkey;
ALTER TABLE project_delete_requests DROP CONSTRAINT IF EXISTS project_delete_requests_reviewed_by_fkey;
ALTER TABLE audit_logs DROP CONSTRAINT IF EXISTS audit_logs_actor_id_fkey;
ALTER TABLE refresh_tokens DROP CONSTRAINT IF EXISTS refresh_tokens_user_id_fkey;
ALTER TABLE project_tasks DROP CONSTRAINT IF EXISTS project_tasks_project_id_fkey;
ALTER TABLE project_tasks DROP CONSTRAINT IF EXISTS project_tasks_assignee_id_fkey;
ALTER TABLE project_tasks DROP CONSTRAINT IF EXISTS project_tasks_assigned_by_fkey;
ALTER TABLE project_task_events DROP CONSTRAINT IF EXISTS project_task_events_task_id_fkey;
ALTER TABLE project_task_events DROP CONSTRAINT IF EXISTS project_task_events_actor_id_fkey;
ALTER TABLE project_task_events DROP CONSTRAINT IF EXISTS project_task_events_old_assignee_id_fkey;
ALTER TABLE project_task_events DROP CONSTRAINT IF EXISTS project_task_events_new_assignee_id_fkey;
ALTER TABLE project_task_comments DROP CONSTRAINT IF EXISTS project_task_comments_task_id_fkey;
ALTER TABLE project_task_comments DROP CONSTRAINT IF EXISTS project_task_comments_author_id_fkey;
ALTER TABLE project_task_attachments DROP CONSTRAINT IF EXISTS project_task_attachments_task_id_fkey;
ALTER TABLE project_task_attachments DROP CONSTRAINT IF EXISTS project_task_attachments_uploaded_by_fkey;
ALTER TABLE notification_rules DROP CONSTRAINT IF EXISTS notification_rules_updated_by_fkey;
ALTER TABLE notification_rule_recipients DROP CONSTRAINT IF EXISTS notification_rule_recipients_event_code_fkey;
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_recipient_id_fkey;
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_actor_id_fkey;
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_project_id_fkey;
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_task_id_fkey;

-- 2. DB cũ do Hibernate tạo (chưa có flyway_schema_history) có thể mang FK với tên khác (FK...):
--    gỡ nốt mọi FK còn lại trên các bảng của PIMs.
DO $$
DECLARE
    c RECORD;
BEGIN
    FOR c IN
        SELECT rel.relname AS table_name, con.conname AS constraint_name
        FROM pg_constraint con
                 JOIN pg_class rel ON rel.oid = con.conrelid
                 JOIN pg_namespace ns ON ns.oid = rel.relnamespace
        WHERE con.contype = 'f'
          AND ns.nspname = current_schema()
          AND rel.relname IN ('audit_logs', 'customers', 'notification_rule_recipients', 'notification_rules', 'notifications', 'project_assignments', 'project_delete_requests', 'project_progress_updates', 'project_task_attachments', 'project_task_comments', 'project_task_events', 'project_tasks', 'projects', 'refresh_tokens', 'role_permissions', 'teams', 'users')
    LOOP
        EXECUTE format('ALTER TABLE %I DROP CONSTRAINT %I', c.table_name, c.constraint_name);
    END LOOP;
END
$$;

-- 3. Index cho các truy vấn kiểm tra liên kết (trước đây một phần dựa vào FK/khóa ngoại).
CREATE INDEX IF NOT EXISTS users_team_idx ON users (team_id);
CREATE INDEX IF NOT EXISTS users_department_idx ON users (department_id);
CREATE INDEX IF NOT EXISTS projects_customer_idx ON projects (customer_id);
CREATE INDEX IF NOT EXISTS project_assignments_project_idx ON project_assignments (project_id, id DESC);
CREATE INDEX IF NOT EXISTS project_tasks_open_assignee_idx ON project_tasks (assignee_id) WHERE status <> 'DONE';
