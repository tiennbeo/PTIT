import { ReactNode } from "react";
import { Button } from "antd";
import {
  DisconnectOutlined,
  InboxOutlined,
  ReloadOutlined,
  SearchOutlined,
} from "@ant-design/icons";

/** Không có dữ liệu (khác với đang tải và lỗi tải). */
export function EmptyState({
  title = "Chưa có dữ liệu",
  description,
  action,
  filtered = false,
  compact = false,
}: {
  title?: ReactNode;
  description?: ReactNode;
  action?: ReactNode;
  /** true: rỗng do bộ lọc/tìm kiếm → icon kính lúp. */
  filtered?: boolean;
  compact?: boolean;
}) {
  return (
    <div className={`state-block${compact ? " is-compact" : ""}`} role="status">
      <span className="state-block__icon" aria-hidden="true">
        {filtered ? <SearchOutlined /> : <InboxOutlined />}
      </span>
      <p className="state-block__title">{title}</p>
      {description && <p className="state-block__desc">{description}</p>}
      {action && <div className="state-block__action">{action}</div>}
    </div>
  );
}

/** Lỗi tải dữ liệu: thông báo thân thiện + Thử lại. Chi tiết lỗi đã được báo bằng toast. */
export function ErrorState({
  title = "Không tải được dữ liệu",
  description = "Vui lòng kiểm tra kết nối và thử lại.",
  onRetry,
  retrying = false,
}: {
  title?: ReactNode;
  description?: ReactNode;
  onRetry?: () => void;
  retrying?: boolean;
}) {
  return (
    <div className="state-block is-error" role="alert">
      <span className="state-block__icon" aria-hidden="true">
        <DisconnectOutlined />
      </span>
      <p className="state-block__title">{title}</p>
      <p className="state-block__desc">{description}</p>
      {onRetry && (
        <div className="state-block__action">
          <Button icon={<ReloadOutlined />} onClick={onRetry} loading={retrying}>
            Thử lại
          </Button>
        </div>
      )}
    </div>
  );
}
