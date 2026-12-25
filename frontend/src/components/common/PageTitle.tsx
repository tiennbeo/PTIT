import { ReactNode } from "react";

/** Đầu trang nghiệp vụ: tiêu đề, mô tả ngắn và nút hành động chính. */
export function PageHeader({
  title,
  description,
  extra,
  back,
}: {
  title: ReactNode;
  description?: ReactNode;
  extra?: ReactNode;
  /** Nút quay lại (hiển thị phía trên tiêu đề). */
  back?: ReactNode;
}) {
  return (
    <div className="page-header">
      <div className="page-header__text">
        {back && <div className="page-header__back">{back}</div>}
        <h1 className="page-header__title">{title}</h1>
        {description && <p className="page-header__desc">{description}</p>}
      </div>
      {extra && <div className="page-header__actions">{extra}</div>}
    </div>
  );
}

/** Tên cũ, giữ để tương thích. */
export const PageTitle = PageHeader;
