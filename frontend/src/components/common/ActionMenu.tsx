import { ReactNode } from "react";
import { Button, Dropdown } from "antd";
import { MoreOutlined } from "@ant-design/icons";
import { ConfirmOptions, useConfirmDialog } from "./ConfirmAction";

export interface ActionItem {
  key: string;
  label: ReactNode;
  icon?: ReactNode;
  danger?: boolean;
  disabled?: boolean;
  /** Ẩn mục khi không có quyền (không hiển thị thao tác không được phép). */
  hidden?: boolean;
  onClick?: () => void;
  /** Hành động nguy hiểm: hỏi xác nhận trước rồi mới gọi API. */
  confirm?: ConfirmOptions;
}

/** Menu ba chấm chứa các thao tác phụ của một dòng dữ liệu. */
export function ActionMenu({ items, label = "Thao tác khác" }: { items: ActionItem[]; label?: string }) {
  const { confirm } = useConfirmDialog();
  const visible = items.filter((i) => !i.hidden);
  if (!visible.length) return null;
  return (
    <Dropdown
      trigger={["click"]}
      placement="bottomRight"
      menu={{
        items: visible.map((i) => ({
          key: i.key,
          label: i.label,
          icon: i.icon,
          danger: i.danger,
          disabled: i.disabled,
        })),
        onClick: ({ key, domEvent }) => {
          domEvent.stopPropagation();
          const item = visible.find((i) => i.key === key);
          if (!item) return;
          if (item.confirm) confirm({ danger: item.danger, ...item.confirm });
          else item.onClick?.();
        },
      }}
    >
      <Button
        type="text"
        className="action-menu__trigger"
        icon={<MoreOutlined />}
        aria-label={label}
        onClick={(e) => e.stopPropagation()}
      />
    </Dropdown>
  );
}
