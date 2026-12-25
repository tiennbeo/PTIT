/**
 * Notification Service dùng chung cho toàn bộ frontend.
 *
 *   notify.success("Tạo dự án thành công");
 *   notify.error("Không thể lưu dữ liệu", { title: "Lưu thất bại", duration: 8000 });
 *   notify.warning("Dự án sắp đến hạn");
 *   notify.info("Bạn có thông báo mới");
 *
 * Không phụ thuộc React context, nên gọi được cả từ Axios interceptor lẫn component.
 * <ToastViewport /> (đặt ở main.tsx) đọc store này để hiển thị.
 */

export type ToastType = "success" | "error" | "warning" | "info";

export interface ToastOptions {
  /** Tiêu đề; mặc định theo loại thông báo. */
  title?: string;
  /** Thời gian hiển thị (ms). */
  duration?: number;
  /**
   * Khóa chống trùng lặp. Thông báo cùng id đang hiển thị sẽ được làm mới
   * (đếm lại thời gian) thay vì hiện thêm. Mặc định: loại + tiêu đề + nội dung.
   */
  id?: string;
}

export interface ToastItem {
  /** Khóa React, duy nhất cho mỗi lần hiển thị. */
  key: number;
  /** Khóa chống trùng lặp. */
  id: string;
  type: ToastType;
  title: string;
  message: string;
  duration: number;
  /** Tăng mỗi khi thông báo trùng được gửi lại, để chạy lại thanh thời gian. */
  version: number;
  /** Đang chạy hiệu ứng đóng. */
  leaving: boolean;
}

export const MAX_VISIBLE_TOASTS = 3;

const DEFAULT_TITLES: Record<ToastType, string> = {
  success: "Thành công",
  error: "Thao tác thất bại",
  warning: "Cảnh báo",
  info: "Thông báo",
};

const DEFAULT_DURATIONS: Record<ToastType, number> = {
  success: 5000,
  info: 5000,
  warning: 6000,
  error: 7000,
};

let items: ToastItem[] = [];
let seq = 0;
const listeners = new Set<() => void>();

function emit(next: ToastItem[]) {
  items = next;
  listeners.forEach((listener) => listener());
}

function show(type: ToastType, message: string, options: ToastOptions = {}) {
  const title = options.title ?? DEFAULT_TITLES[type];
  const id = options.id ?? `${type}|${title}|${message}`;
  const duration = options.duration ?? DEFAULT_DURATIONS[type];

  const existing = items.find((t) => t.id === id && !t.leaving);
  if (existing) {
    emit(
      items.map((t) =>
        t === existing
          ? { ...t, type, title, message, duration, version: t.version + 1 }
          : t,
      ),
    );
    return id;
  }

  let next = [
    ...items,
    { key: ++seq, id, type, title, message, duration, version: 0, leaving: false },
  ];
  // Giữ tối đa 3 thông báo: đóng (có hiệu ứng) các thông báo cũ nhất.
  const visible = next.filter((t) => !t.leaving);
  const overflow = visible.length - MAX_VISIBLE_TOASTS;
  if (overflow > 0) {
    const old = new Set(visible.slice(0, overflow).map((t) => t.key));
    next = next.map((t) => (old.has(t.key) ? { ...t, leaving: true } : t));
  }
  emit(next);
  return id;
}

/** API nội bộ cho <ToastViewport />. */
export const toastStore = {
  subscribe(listener: () => void) {
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  },
  getSnapshot: () => items,
  /** Bắt đầu hiệu ứng đóng. */
  leave(key: number) {
    if (items.some((t) => t.key === key && !t.leaving))
      emit(items.map((t) => (t.key === key ? { ...t, leaving: true } : t)));
  },
  /** Gỡ hẳn sau khi hiệu ứng đóng kết thúc. */
  remove(key: number) {
    emit(items.filter((t) => t.key !== key));
  },
};

export const notify = {
  success: (message: string, options?: ToastOptions) =>
    show("success", message, options),
  error: (message: string, options?: ToastOptions) =>
    show("error", message, options),
  warning: (message: string, options?: ToastOptions) =>
    show("warning", message, options),
  info: (message: string, options?: ToastOptions) =>
    show("info", message, options),
  /** Đóng thông báo theo id; không truyền id thì đóng tất cả. */
  dismiss(id?: string) {
    if (items.some((t) => !t.leaving && (id === undefined || t.id === id)))
      emit(
        items.map((t) =>
          id === undefined || t.id === id ? { ...t, leaving: true } : t,
        ),
      );
  },
};
