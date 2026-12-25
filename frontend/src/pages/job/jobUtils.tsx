import type { Row } from "../../types";
import { Badge } from "../../components/common";

const STATUS: Record<string, { label: string; tone: "blue" | "green" | "orange" | "red" }> = {
  RUNNING: { label: "Đang chạy", tone: "blue" },
  SUCCESS: { label: "Thành công", tone: "green" },
  PARTIAL_SUCCESS: { label: "Thành công một phần", tone: "orange" },
  FAILED: { label: "Lỗi", tone: "red" },
};
export const RUN_STATUSES = Object.entries(STATUS).map(([value, v]) => ({ value, label: v.label }));
export const TRIGGERS = [
  { value: "SCHEDULED", label: "Tự động" },
  { value: "MANUAL", label: "Thủ công" },
];

export function RunStatus({ status }: { status: string }) {
  const s = STATUS[status] || { label: status, tone: "blue" as const };
  return <Badge tone={s.tone}>{s.label}</Badge>;
}

export const triggerLabel = (v: string) => TRIGGERS.find((t) => t.value === v)?.label || v;

/** "12 giây", "2 phút 3 giây". */
export function duration(seconds?: number | null) {
  if (seconds === null || seconds === undefined) return "—";
  if (seconds < 60) return `${seconds} giây`;
  return `${Math.floor(seconds / 60)} phút ${seconds % 60} giây`;
}

/** Tóm tắt số liệu: tách đối tượng được quét với thông báo theo từng kênh. */
export function resultText(r: Row) {
  return (
    `Quét ${r.scanned_projects} dự án, ${r.scanned_tasks} đầu việc; khớp mốc nhắc ${r.eligible_count}. ` +
    `Chuông ${r.in_app_created}; Email ${r.email_simulated} mô phỏng, ${r.email_skipped} bỏ qua; ` +
    `Zalo ${r.zalo_simulated} mô phỏng, ${r.zalo_skipped} bỏ qua` +
    (r.error_count ? `; ${r.error_count} đối tượng lỗi` : "") +
    "."
  );
}
