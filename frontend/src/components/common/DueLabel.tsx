import type { Row } from "../../types";
import { date } from "../../utils/format";

/** Nhãn số ngày còn lại do backend tính theo ngày lịch Asia/Ho_Chi_Minh (days_remaining, due_state). */
export function dueText(row: Row): string | null {
  if (row.due_state === "NONE") return "Chưa có hạn";
  if (row.days_remaining === null || row.days_remaining === undefined) return null;
  const d = Number(row.days_remaining);
  if (d > 0) return `Còn ${d} ngày`;
  if (d === 0) return "Đến hạn hôm nay";
  return `Quá hạn ${-d} ngày`;
}

/**
 * Ngày hạn gốc và nhãn "Còn X ngày" / "Đến hạn hôm nay" / "Quá hạn X ngày" / "Chưa có hạn".
 * Dự án/đầu việc đã hoàn thành, hủy hoặc đã xóa mềm chỉ hiện ngày hạn, không có nhãn cảnh báo.
 * Ngày và nhãn cùng màu theo trạng thái, xuống dòng tự nhiên trên màn hình hẹp.
 */
export function DueLabel({ row, field = "due_date" }: { row: Row; field?: string }) {
  const text = dueText(row);
  const state = row.due_state as string | null | undefined;
  const tone =
    state === "OVERDUE"
      ? "due--overdue"
      : state === "TODAY"
        ? "due--today"
        : state === "UPCOMING" && Number(row.days_remaining) <= 3
          ? "due--soon"
          : "";
  const hasDate = !!row[field];
  return (
    <span className={`due ${tone}`.trim()}>
      {(hasDate || state === null || state === undefined) && <span className="due__date">{date(row[field])}</span>}
      {text && <span className="due__label">{text}</span>}
    </span>
  );
}
