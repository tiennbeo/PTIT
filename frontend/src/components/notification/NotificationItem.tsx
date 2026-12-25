import type { Row } from "../../types";
import { date } from "../../utils/format";

/** Một thông báo (dùng trong chuông và danh sách): chấm xanh khi chưa đọc, nội dung xuống dòng, dự án và thời gian. */
export function NotificationItem({ item, onClick }: { item: Row; onClick: () => void }) {
  return (
    <button type="button" className={`notification-item${item.read ? "" : " is-unread"}`} onClick={onClick}>
      <span className="notification-item__dot" aria-hidden="true" />
      <span className="notification-item__body">
        <span className="notification-item__title">
          {item.title}
          {!item.read && <span className="sr-only"> (chưa đọc)</span>}
        </span>
        <span className="notification-item__message">{item.message}</span>
        <span className="notification-item__meta">
          <span className="notification-item__project">{item.project_name}</span>
          <time className="notification-item__time" dateTime={item.created_at}>
            {date(item.created_at, true)}
          </time>
        </span>
      </span>
    </button>
  );
}
