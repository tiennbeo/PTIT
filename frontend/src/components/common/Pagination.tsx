import { Button, Pagination as AntPagination, Select } from "antd";
import { LeftOutlined, RightOutlined } from "@ant-design/icons";
import { pageSizes } from "../../theme/tokens";

/**
 * Phân trang dùng chung (page bắt đầu từ 0).
 * Desktop: tổng bản ghi + nút trang + chọn số bản ghi mỗi trang.
 * Mobile (compact): Trang trước | 1 / 10 | Trang sau.
 */
export function Pagination({
  page,
  size,
  total,
  onChange,
  compact = false,
  disabled = false,
}: {
  page: number;
  size: number;
  total: number;
  onChange: (page: number, size: number) => void;
  compact?: boolean;
  disabled?: boolean;
}) {
  const pages = Math.max(1, Math.ceil(total / size));
  const from = total === 0 ? 0 : page * size + 1;
  const to = Math.min(total, (page + 1) * size);
  const sizeSelect = (
    <Select
      size="middle"
      value={size}
      disabled={disabled}
      aria-label="Số bản ghi mỗi trang"
      onChange={(s) => onChange(0, s)}
      options={pageSizes.options.map((s) => ({ value: s, label: `${s} / trang` }))}
      className="pager__size"
      popupMatchSelectWidth={false}
    />
  );

  if (compact)
    return (
      <nav className="pager pager--compact" aria-label="Phân trang">
        <Button
          icon={<LeftOutlined />}
          disabled={disabled || page <= 0}
          onClick={() => onChange(page - 1, size)}
          aria-label="Trang trước"
        />
        <span className="pager__status" aria-live="polite">
          <strong>
            {page + 1} / {pages}
          </strong>
          <small>{total} bản ghi</small>
        </span>
        <Button
          icon={<RightOutlined />}
          disabled={disabled || page + 1 >= pages}
          onClick={() => onChange(page + 1, size)}
          aria-label="Trang sau"
        />
      </nav>
    );

  return (
    <nav className="pager" aria-label="Phân trang">
      <span className="pager__total" aria-live="polite">
        {total === 0 ? "0 bản ghi" : `${from}–${to} trong ${total} bản ghi`}
      </span>
      <div className="pager__controls">
        <AntPagination
          current={page + 1}
          pageSize={size}
          total={total}
          disabled={disabled}
          showSizeChanger={false}
          showLessItems
          onChange={(p) => onChange(p - 1, size)}
        />
        {sizeSelect}
      </div>
    </nav>
  );
}
