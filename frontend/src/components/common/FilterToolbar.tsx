import { ReactNode, useEffect, useRef, useState } from "react";
import { Badge, Button, Drawer, Input } from "antd";
import { FilterOutlined, ReloadOutlined, SearchOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useDebouncedValue } from "../../hooks/useDebouncedValue";
import { useViewport } from "../../hooks/useViewport";

/** Ô tìm kiếm có debounce: chỉ gọi onSearch khi ngừng gõ ~350ms hoặc nhấn Enter. */
export function SearchInput({
  value = "",
  onSearch,
  placeholder,
  label = "Tìm kiếm",
}: {
  value?: string;
  onSearch: (v: string) => void;
  placeholder?: string;
  label?: string;
}) {
  const [text, setText] = useState(value);
  const debounced = useDebouncedValue(text.trim(), 350);
  const last = useRef(value);
  // Đồng bộ khi URL đổi từ bên ngoài (vd nút Đặt lại).
  useEffect(() => {
    if (value !== last.current) {
      last.current = value;
      setText(value);
    }
  }, [value]);
  useEffect(() => {
    if (debounced !== last.current) {
      last.current = debounced;
      onSearch(debounced);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [debounced]);
  return (
    <Input
      className="filter-toolbar__search"
      allowClear
      prefix={<SearchOutlined aria-hidden="true" />}
      placeholder={placeholder}
      aria-label={label}
      value={text}
      onChange={(e) => setText(e.target.value)}
      onPressEnter={() => {
        const v = text.trim();
        if (v !== last.current) {
          last.current = v;
          onSearch(v);
        }
      }}
    />
  );
}

/**
 * Thanh tìm kiếm + bộ lọc dùng chung.
 * Desktop/tablet: bộ lọc nằm cùng hàng (tự xuống dòng).
 * Mobile: ô tìm kiếm + nút "Bộ lọc" mở Drawer dưới, có Áp dụng / Đặt lại.
 *
 * renderFilters(values, set): vẽ các bộ lọc theo values; set(key, value) đổi một bộ lọc.
 * Trên desktop set áp dụng ngay; trong Drawer mobile set chỉ sửa bản nháp đến khi bấm Áp dụng.
 */
export function FilterToolbar({
  search,
  filterKeys = [],
  values,
  onApply,
  renderFilters,
  extra,
}: {
  search?: { value?: string; placeholder?: string; onSearch: (v: string) => void };
  /** Các khóa bộ lọc (không gồm tìm kiếm) để đếm và đặt lại. */
  filterKeys?: string[];
  values: Row;
  /** Áp dụng nhiều bộ lọc cùng lúc (về trang đầu). */
  onApply: (values: Row) => void;
  renderFilters?: (values: Row, set: (key: string, value: any) => void) => ReactNode;
  /** Nội dung phụ bên phải (vd chuyển chế độ xem). */
  extra?: ReactNode;
}) {
  const { isMobile } = useViewport();
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState<Row>({});
  const active = filterKeys.filter((k) => values[k] !== undefined && values[k] !== "").length;
  const hasFilters = !!renderFilters && filterKeys.length > 0;
  const clear = () => Object.fromEntries(filterKeys.map((k) => [k, undefined]));
  const resetAll = () => onApply({ ...clear(), ...(search ? { q: undefined } : {}) });

  const searchBox = search && (
    <SearchInput value={search.value} placeholder={search.placeholder} onSearch={search.onSearch} />
  );

  if (isMobile)
    return (
      <div className="filter-toolbar is-mobile">
        <div className="filter-toolbar__row">
          {searchBox}
          {hasFilters && (
            <Badge count={active} size="small" color="var(--pims-royal)">
              <Button
                icon={<FilterOutlined />}
                className="filter-toolbar__open"
                onClick={() => {
                  setDraft(Object.fromEntries(filterKeys.map((k) => [k, values[k]])));
                  setOpen(true);
                }}
                aria-label={`Bộ lọc${active ? ` (${active} đang áp dụng)` : ""}`}
              >
                Lọc
              </Button>
            </Badge>
          )}
        </div>
        {extra && <div className="filter-toolbar__extra">{extra}</div>}
        {hasFilters && (
          <Drawer
            open={open}
            onClose={() => setOpen(false)}
            placement="bottom"
            height="auto"
            title="Bộ lọc"
            rootClassName="filter-sheet"
            footer={
              <div className="filter-sheet__footer">
                <Button onClick={() => setDraft(clear())} icon={<ReloadOutlined />}>
                  Đặt lại
                </Button>
                <Button
                  type="primary"
                  onClick={() => {
                    onApply(draft);
                    setOpen(false);
                  }}
                >
                  Áp dụng
                </Button>
              </div>
            }
          >
            <div className="filter-sheet__fields">
              {renderFilters!(draft, (k, v) => setDraft((d) => ({ ...d, [k]: v })))}
            </div>
          </Drawer>
        )}
      </div>
    );

  return (
    <div className="filter-toolbar">
      <div className="filter-toolbar__row">
        {searchBox}
        {renderFilters?.(values, (k, v) => onApply({ [k]: v }))}
        {(active > 0 || (search?.value ?? "") !== "") && (
          <Button type="text" icon={<ReloadOutlined />} onClick={resetAll} className="filter-toolbar__reset">
            Đặt lại
          </Button>
        )}
        {extra && <div className="filter-toolbar__extra">{extra}</div>}
      </div>
    </div>
  );
}
