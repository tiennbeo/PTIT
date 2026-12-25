import { ReactNode } from "react";
import { App, Button } from "antd";
import type { ButtonProps } from "antd";
import { ExclamationCircleFilled } from "@ant-design/icons";
import { useAction } from "../../hooks";

export interface ConfirmOptions {
  title: ReactNode;
  content?: ReactNode;
  okText?: string;
  danger?: boolean;
  /** Thao tác gọi API; chỉ chạy khi người dùng xác nhận. */
  onConfirm: () => Promise<any>;
  /** Nội dung toast khi backend xác nhận thành công. */
  success?: string;
}

/**
 * ConfirmDialog dùng chung cho hành động nguy hiểm.
 * Lỗi đã được báo bằng toast (interceptor); hộp thoại giữ mở để người dùng thử lại hoặc hủy.
 */
export function useConfirmDialog() {
  const { modal } = App.useApp();
  const { run, busy } = useAction();
  const confirm = ({ title, content, okText = "Xác nhận", danger = false, onConfirm, success }: ConfirmOptions) =>
    modal.confirm({
      title,
      content,
      icon: <ExclamationCircleFilled style={{ color: danger ? "var(--pims-error)" : "var(--pims-warning)" }} />,
      okText,
      cancelText: "Hủy",
      okButtonProps: { danger },
      centered: true,
      className: "pims-confirm",
      onOk: async () => {
        if (!(await run(onConfirm, success))) throw new Error("Action failed");
      },
    });
  return { confirm, busy };
}

/** Nút hỏi xác nhận trước khi chạy thao tác. */
export function ConfirmAction({
  title,
  content,
  children,
  onConfirm,
  danger = false,
  success,
  buttonProps,
}: Omit<ConfirmOptions, "okText"> & { children: ReactNode; buttonProps?: ButtonProps }) {
  const { confirm, busy } = useConfirmDialog();
  return (
    <Button
      loading={busy}
      danger={danger}
      {...buttonProps}
      onClick={() => confirm({ title, content, danger, onConfirm, success })}
    >
      {children}
    </Button>
  );
}
