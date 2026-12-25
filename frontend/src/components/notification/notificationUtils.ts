import type { Row } from "../../types";

/** Đích mở khi bấm thông báo: đầu việc nếu thông báo dẫn về đầu việc, ngược lại là dự án. */
export const notificationPath = (n: Row) => (n.task_id ? `/tasks/${n.task_id}` : `/projects/${n.project_id}`);
