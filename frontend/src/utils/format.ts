import dayjs from "dayjs";
import utc from "dayjs/plugin/utc";
import timezone from "dayjs/plugin/timezone";

dayjs.extend(utc);
dayjs.extend(timezone);

/** Ngày dạng DD/MM/YYYY; time=true thì kèm giờ theo Asia/Ho_Chi_Minh. */
export const date = (v: any, time = false) =>
  v
    ? time
      ? dayjs(v).tz("Asia/Ho_Chi_Minh").format("DD/MM/YYYY HH:mm")
      : dayjs(v).format("DD/MM/YYYY")
    : "—";

/** Chữ cái đại diện từ họ tên (chữ cái đầu của từ cuối – tên gọi tiếng Việt). */
export function initials(name?: string) {
  // Bỏ các từ chỉ gồm số (vd "Trưởng nhóm 1") để chữ đại diện có nghĩa.
  const parts = (name || "").trim().split(/\s+/).filter((w) => w && !/^\d+$/.test(w));
  return (parts[parts.length - 1]?.[0] || name?.trim()[0] || "?").toUpperCase();
}
