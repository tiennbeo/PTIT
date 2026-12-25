import type { Row } from "../types";
import type { Tone } from "../theme/tokens";

/** Nhãn tiếng Việt cho các mã trả về từ Backend. */
export const roles: Row = {
  ADMIN: "Quản trị hệ thống",
  LEADER: "Ban lãnh đạo",
  TEAM_LEADER: "Trưởng nhóm",
  EMPLOYEE: "Nhân viên",
};

export const statuses: Row = {
  NOT_STARTED: "Chưa bắt đầu",
  IN_PROGRESS: "Đang thực hiện",
  PENDING_REVIEW: "Chờ kiểm tra",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};

/** Trạng thái đầu việc; TODO = 0%, IN_PROGRESS = 1–99%, DONE = 100%. */
export const taskStatuses: Row = {
  TODO: "Chưa làm",
  IN_PROGRESS: "Đang thực hiện",
  DONE: "Hoàn thành",
};
export const taskStatusTones: Record<string, Tone> = {
  TODO: "slate",
  IN_PROGRESS: "blue",
  DONE: "green",
};
/** Trạng thái đầu việc tương ứng với phần trăm (khớp quy tắc ở backend). */
export const taskStatusFor = (progress: number) =>
  progress >= 100 ? "DONE" : progress <= 0 ? "TODO" : "IN_PROGRESS";
export const taskEvents: Row = {
  CREATED: "Tạo và giao việc",
  REASSIGNED: "Giao lại",
  PROGRESS_UPDATED: "Cập nhật tiến độ",
  REOPENED: "Mở lại đầu việc",
  COMMENTED: "Bình luận",
  ATTACHED: "Thêm tệp đính kèm",
};
export const priorities: Row = {
  LOW: "Thấp",
  MEDIUM: "Trung bình",
  HIGH: "Cao",
  URGENT: "Khẩn cấp",
};

export const requestStatuses: Row = {
  PENDING: "Chờ duyệt",
  APPROVED: "Đã chấp thuận",
  REJECTED: "Đã từ chối",
};

/** Tông màu badge (xem theme/tokens.ts → tones). Luôn hiển thị kèm nhãn văn bản. */
export const roleTones: Record<string, Tone> = {
  ADMIN: "blue",
  LEADER: "purple",
  TEAM_LEADER: "teal",
  EMPLOYEE: "slate",
};

export const statusTones: Record<string, Tone> = {
  NOT_STARTED: "slate",
  IN_PROGRESS: "blue",
  PENDING_REVIEW: "orange",
  COMPLETED: "green",
  CANCELLED: "gray",
  PENDING: "orange",
  APPROVED: "green",
  REJECTED: "red",
};

export const priorityTones: Record<string, Tone> = {
  LOW: "slate",
  MEDIUM: "cyan",
  HIGH: "orange",
  URGENT: "red",
};

/** Chuyển bảng nhãn thành options cho Select. */
export const options = (values: Row) =>
  Object.entries(values).map(([value, label]) => ({ value, label }));
