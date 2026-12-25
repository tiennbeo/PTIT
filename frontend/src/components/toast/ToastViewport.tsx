import { CSSProperties, useSyncExternalStore } from "react";
import {
  CheckCircleFilled,
  CloseCircleFilled,
  CloseOutlined,
  InfoCircleFilled,
  WarningFilled,
} from "@ant-design/icons";
import { toastStore, ToastItem, ToastType } from "../../services/notify";
import "./Toast.css";

const ICONS: Record<ToastType, JSX.Element> = {
  success: <CheckCircleFilled />,
  error: <CloseCircleFilled />,
  warning: <WarningFilled />,
  info: <InfoCircleFilled />,
};

function Toast({ toast }: { toast: ToastItem }) {
  const close = () => toastStore.leave(toast.key);
  const urgent = toast.type === "error" || toast.type === "warning";
  return (
    <div
      className={`pims-toast pims-toast--${toast.type}${toast.leaving ? " is-leaving" : ""}`}
      role={urgent ? "alert" : "status"}
      aria-live={urgent ? "assertive" : "polite"}
      aria-atomic="true"
      style={{ "--toast-duration": `${toast.duration}ms` } as CSSProperties}
      onKeyDown={(e) => {
        if (e.key === "Escape") close();
      }}
      onAnimationEnd={(e) => {
        // Chỉ xử lý hiệu ứng đóng của chính khối thông báo, bỏ qua thanh tiến trình.
        if (e.target === e.currentTarget && toast.leaving)
          toastStore.remove(toast.key);
      }}
    >
      <span className="pims-toast__icon" aria-hidden="true">
        {ICONS[toast.type]}
      </span>
      <div className="pims-toast__body">
        <p className="pims-toast__title">{toast.title}</p>
        <p className="pims-toast__message">{toast.message}</p>
      </div>
      <button
        type="button"
        className="pims-toast__close"
        aria-label="Đóng thông báo"
        onClick={close}
      >
        <CloseOutlined />
      </button>
      {/* Thanh thời gian chạy bằng CSS; hover/focus tạm dừng, chạy hết thì tự đóng.
          key=version: thông báo trùng gửi lại sẽ chạy lại từ đầu. */}
      <span
        key={toast.version}
        className="pims-toast__progress"
        aria-hidden="true"
        onAnimationEnd={(e) => {
          e.stopPropagation();
          close();
        }}
      />
    </div>
  );
}

/** Vùng hiển thị thông báo, đặt một lần ở cấp cao nhất của ứng dụng. */
export function ToastViewport() {
  const toasts = useSyncExternalStore(
    toastStore.subscribe,
    toastStore.getSnapshot,
  );
  return (
    <section className="pims-toast-viewport" aria-label="Thông báo">
      {toasts.map((t) => (
        <Toast key={t.key} toast={t} />
      ))}
    </section>
  );
}
