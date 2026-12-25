import { ReactNode } from "react";
import type { Tone } from "../../theme/tokens";
import {
  requestStatuses,
  roleTones,
  roles,
  statusTones,
  statuses,
  taskStatusTones,
  taskStatuses,
} from "../../constants/labels";

/** Badge dạng pill: chấm màu + nhãn văn bản (không chỉ dựa vào màu). */
export function Badge({ tone = "slate", children }: { tone?: Tone; children: ReactNode }) {
  return (
    <span className={`pims-badge pims-badge--${tone}`}>
      <span className="pims-badge__dot" aria-hidden="true" />
      {children}
    </span>
  );
}

/** Trạng thái dự án hoặc yêu cầu xóa. */
export function StatusBadge({ value }: { value: string }) {
  return (
    <Badge tone={statusTones[value] || "slate"}>
      {statuses[value] || requestStatuses[value] || value}
    </Badge>
  );
}

/** Trạng thái đầu việc (TODO / IN_PROGRESS / DONE). */
export function TaskStatusBadge({ value }: { value: string }) {
  return <Badge tone={taskStatusTones[value] || "slate"}>{taskStatuses[value] || value}</Badge>;
}
/** Trạng thái hoạt động của tài khoản / Nhóm. */
export function ActiveBadge({
  active,
  activeLabel = "Hoạt động",
  inactiveLabel = "Vô hiệu hóa",
}: {
  active: boolean;
  activeLabel?: string;
  inactiveLabel?: string;
}) {
  return <Badge tone={active ? "green" : "gray"}>{active ? activeLabel : inactiveLabel}</Badge>;
}

export function RoleBadge({ role }: { role: string }) {
  return <Badge tone={roleTones[role] || "slate"}>{roles[role] || role}</Badge>;
}

/** Giữ tên cũ để các trang đang dùng không phải đổi. */
export const Status = StatusBadge;
