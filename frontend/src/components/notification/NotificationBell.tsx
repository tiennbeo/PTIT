import { useState, useSyncExternalStore } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Badge, Button, Drawer, Popover, Spin } from "antd";
import { BellOutlined, CheckOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { get } from "../../api/client";
import { useAuth } from "../../contexts/AuthContext";
import { useData } from "../../hooks";
import { breakpoints } from "../../theme/tokens";
import { EmptyState, ErrorState } from "../common";
import { NotificationItem } from "./NotificationItem";
import { useNotificationActions } from "./useNotificationActions";

/** Chu kỳ cập nhật số chưa đọc khi ứng dụng đang mở (ms). Query còn tự làm mới khi quay lại tab. */
const POLL_MS = 30_000;

/**
 * Dùng Drawer thay cho dropdown khi màn hình quá hẹp (mobile < 768 px) hoặc quá thấp
 * (điện thoại xoay ngang, chiều cao < 500 px: dropdown chỉ còn vài dòng).
 */
const COMPACT_QUERY = `(max-width: ${breakpoints.tablet - 0.02}px), (max-height: 499.98px)`;
function subscribeCompact(cb: () => void) {
  const list = window.matchMedia(COMPACT_QUERY);
  list.addEventListener("change", cb);
  return () => list.removeEventListener("change", cb);
}
function useCompactNotifications() {
  return useSyncExternalStore(
    subscribeCompact,
    () => window.matchMedia(COMPACT_QUERY).matches,
    () => false,
  );
}

/** Chuông thông báo ở header: số chưa đọc, vài thông báo gần nhất, đánh dấu tất cả đã đọc. */
export function NotificationBell() {
  const { can } = useAuth();
  const enabled = can("PROJECT_VIEW");
  const compact = useCompactNotifications();
  const [open, setOpen] = useState(false);
  const { open: openNotification, markAll } = useNotificationActions();
  const count = useQuery({
    queryKey: ["/notifications/unread-count"],
    queryFn: () => get("/notifications/unread-count"),
    enabled,
    refetchInterval: POLL_MS,
  });
  const recent = useData("/notifications", { page: 0, size: 8 }, enabled && open);
  if (!enabled) return null;
  const unread: number = count.data?.count ?? 0;
  const items: Row[] = recent.data?.items || [];
  const close = () => setOpen(false);

  const markAllButton = (
    <Button
      type="link"
      className="notification-markall"
      disabled={unread === 0}
      icon={compact ? <CheckOutlined /> : undefined}
      aria-label="Đánh dấu tất cả thông báo đã đọc"
      onClick={markAll}
    >
      {/* Drawer hẹp (320 px): nhãn ngắn để không đẩy nút đóng ra ngoài màn hình. */}
      {compact ? "Đọc tất cả" : "Đánh dấu tất cả đã đọc"}
    </Button>
  );
  const seeAll = (
    <Link to="/notifications" onClick={close} className="notification-seeall">
      Xem tất cả thông báo
    </Link>
  );
  const list = (
    <div className="notification-panel__list">
      {recent.isPending ? (
        <div className="notification-panel__state">
          <Spin />
        </div>
      ) : recent.isError && !recent.data ? (
        <ErrorState title="Không tải được thông báo" onRetry={() => recent.refetch()} retrying={recent.isFetching} />
      ) : items.length === 0 ? (
        <EmptyState compact title="Bạn chưa có thông báo nào." />
      ) : (
        <ul className="notification-list">
          {items.map((n) => (
            <li key={n.id}>
              <NotificationItem item={n} onClick={() => openNotification(n, close)} />
            </li>
          ))}
        </ul>
      )}
    </div>
  );

  const bell = (
    <Button
      type="text"
      className="app-header__bell"
      aria-label={unread > 0 ? `Thông báo, ${unread} chưa đọc` : "Thông báo"}
      aria-haspopup="dialog"
      aria-expanded={open}
      onClick={compact ? () => setOpen(true) : undefined}
      icon={
        <Badge count={unread} overflowCount={99} size="small">
          <BellOutlined style={{ fontSize: 20 }} />
        </Badge>
      }
    />
  );

  // Mobile / màn hình thấp: Drawer từ phải, tiêu đề + "Đánh dấu tất cả" cố định phía trên, "Xem tất cả" cố định phía dưới.
  if (compact)
    return (
      <>
        {bell}
        <Drawer
          open={open}
          onClose={close}
          placement="right"
          width="min(420px, 100vw)"
          title="Thông báo"
          rootClassName="notification-drawer"
          extra={markAllButton}
          footer={<div className="notification-drawer__foot">{seeAll}</div>}
          destroyOnClose
        >
          {list}
        </Drawer>
      </>
    );

  // Tablet/desktop: dropdown dưới chuông, cuộn trong danh sách.
  const content = (
    <div className="notification-popover" role="region" aria-label="Thông báo gần đây">
      <div className="notification-popover__head">
        <strong>Thông báo</strong>
        {markAllButton}
      </div>
      {list}
      <div className="notification-popover__foot">{seeAll}</div>
    </div>
  );
  return (
    <Popover content={content} trigger="click" placement="bottomRight" open={open} onOpenChange={setOpen} arrow={false} overlayClassName="notification-overlay">
      {bell}
    </Popover>
  );
}
