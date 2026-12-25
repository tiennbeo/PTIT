import axios from "axios";

/** Thông báo mặc định theo HTTP status khi backend không trả message dùng được. */
export const STATUS_MESSAGES: Record<number, string> = {
  400: "Dữ liệu yêu cầu không hợp lệ.",
  401: "Thông tin xác thực không hợp lệ hoặc phiên hết hạn.",
  403: "Bạn không có quyền thực hiện thao tác này.",
  404: "Không tìm thấy dữ liệu yêu cầu.",
  409: "Dữ liệu bị trùng lặp hoặc xảy ra xung đột.",
  422: "Dữ liệu nhập không hợp lệ.",
  429: "Quá nhiều yêu cầu. Vui lòng thử lại sau.",
  500: "Hệ thống xảy ra lỗi. Vui lòng thử lại sau.",
  502: "Máy chủ hiện không khả dụng.",
  503: "Máy chủ hiện không khả dụng.",
  504: "Máy chủ phản hồi quá thời gian cho phép.",
};
export const NETWORK_MESSAGE =
  "Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng.";
export const TIMEOUT_MESSAGE =
  "Yêu cầu xử lý quá thời gian cho phép. Vui lòng thử lại.";
const FALLBACK_MESSAGE = "Có lỗi xảy ra. Vui lòng thử lại.";

/**
 * Dấu hiệu nội dung kỹ thuật không được đưa lên giao diện:
 * stack trace, exception Java, câu lệnh SQL, HTML trang lỗi của proxy...
 */
const UNSAFE_TEXT =
  /exception|\bat [\w$.]+\(|\b(java|javax|jakarta)\.|org\.(springframework|hibernate|postgresql|apache)|\bsql\b|jdbc|select\s.+\sfrom\s|insert\s+into\s|update\s+\w+\s+set\s|delete\s+from\s|stack\s?trace|nullpointer|syntax error|<\/?[a-z][^>]*>/i;

/** Lấy message do backend trả về nếu là chuỗi ngắn, thân thiện và không lộ thông tin nội bộ. */
export function safeServerMessage(data: unknown): string | undefined {
  const message = (data as { message?: unknown } | null | undefined)?.message;
  if (typeof message !== "string") return undefined;
  const text = message.trim();
  if (!text || text.length > 300 || UNSAFE_TEXT.test(text)) return undefined;
  return text;
}

export function isTimeoutError(error: unknown) {
  return (
    axios.isAxiosError(error) &&
    (error.code === "ECONNABORTED" || error.code === "ETIMEDOUT")
  );
}

/** Nội dung lỗi hiển thị cho người dùng, dùng chung cho interceptor và component. */
export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    if (isTimeoutError(error)) return TIMEOUT_MESSAGE;
    const res = error.response;
    if (!res) return NETWORK_MESSAGE;
    return (
      safeServerMessage(res.data) ??
      STATUS_MESSAGES[res.status] ??
      (res.status >= 500 ? STATUS_MESSAGES[500] : FALLBACK_MESSAGE)
    );
  }
  // Lỗi phát sinh trong code frontend: không đưa chi tiết kỹ thuật lên giao diện.
  return FALLBACK_MESSAGE;
}

/** Đánh dấu lỗi đã được báo bằng toast, để component không báo lần nữa. */
const notified = new WeakSet<object>();
export function markNotified(error: unknown) {
  if (error && typeof error === "object") notified.add(error);
}
export function wasNotified(error: unknown) {
  return !!error && typeof error === "object" && notified.has(error);
}
