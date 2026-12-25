import { useQueryClient } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import { save } from "../../api/client";
import type { Row } from "../../types";
import { notificationPath } from "./notificationUtils";

/**
 * Thao tác đọc thông báo. Sau khi backend xác nhận, làm mới mọi query (bộ đếm, danh sách, chi tiết)
 * để giao diện khớp dữ liệu. Lỗi API đã được interceptor báo bằng toast.
 */
export function useNotificationActions() {
  const cache = useQueryClient();
  const navigate = useNavigate();
  const refresh = () => cache.invalidateQueries({ queryKey: ["/notifications"] }).then(() => cache.invalidateQueries({ queryKey: ["/notifications/unread-count"] }));

  /** Đánh dấu đã đọc (nếu chưa) rồi mở dự án/đầu việc. Nếu liên kết không còn truy cập được, trang đích tự xử lý lỗi. */
  const open = async (n: Row, after?: () => void) => {
    try {
      if (!n.read) await save(`/notifications/${n.id}/read`, {});
      await refresh();
    } catch {
      // Lỗi đã được thông báo; vẫn cho mở liên kết.
    }
    after?.();
    navigate(notificationPath(n));
  };

  const markAll = async () => {
    try {
      await save("/notifications/read-all", {});
      await refresh();
      return true;
    } catch {
      return false;
    }
  };
  return { open, markAll };
}
