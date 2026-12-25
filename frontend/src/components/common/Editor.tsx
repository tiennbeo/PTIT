import { ReactNode } from "react";
import { Form, Modal } from "antd";
import { save } from "../../api/client";
import { useAction } from "../../hooks/useAction";
import { useViewport } from "../../hooks/useViewport";
import type { Row } from "../../types";

/** Modal chứa Form; bấm Lưu sẽ gửi (POST/PUT) tới path rồi đóng. */
export function Editor({
  title,
  initial,
  children,
  onClose,
  path,
  method = "post",
  transform,
  success,
  width = 640,
}: {
  title: string;
  initial: Row;
  children: ReactNode;
  onClose: () => void;
  path: string;
  method?: "post" | "put";
  transform?: (v: Row) => Row;
  /** Nội dung toast khi backend lưu thành công; mặc định "Đã lưu thành công". */
  success?: string;
  /** Chiều rộng trên desktop. */
  width?: number;
}) {
  const [form] = Form.useForm();
  const { busy, run } = useAction();
  const { isMobile } = useViewport();
  return (
    <Modal
      title={title}
      open
      onCancel={onClose}
      onOk={() => form.submit()}
      confirmLoading={busy}
      okText="Lưu thông tin"
      cancelText="Hủy"
      destroyOnClose
      width={isMobile ? "100%" : width}
      centered={!isMobile}
      // Mobile: dạng bottom sheet; thân modal tự cuộn, nút Lưu/Hủy luôn hiển thị.
      className={`pims-modal${isMobile ? " is-sheet" : ""}`}
      maskClosable={!busy}
      keyboard={!busy}
    >
      <Form
        form={form}
        layout="vertical"
        initialValues={initial}
        onFinish={async (values) => {
          if (
            await run(
              () =>
                save(
                  path,
                  transform
                    ? transform({ ...initial, ...values })
                    : { ...initial, ...values },
                  method,
                ),
              success,
            )
          )
            onClose();
        }}
      >
        {children}
      </Form>
    </Modal>
  );
}
