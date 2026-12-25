import { useSearchParams } from "react-router-dom";
import type { Row } from "../types";
import { pageSizes } from "../theme/tokens";
import { useViewport } from "./useViewport";

const isEmpty = (v: any) => v === undefined || v === null || v === "";

/**
 * Bộ lọc và phân trang lưu trên URL (?q=...&page=...&size=...).
 * - Đổi bộ lọc hoặc số bản ghi mỗi trang thì về trang đầu.
 * - size mặc định theo màn hình: desktop/tablet 10, mobile 5.
 */
export function useFilters() {
  const [search, set] = useSearchParams();
  const { viewport } = useViewport();
  const params: Row = Object.fromEntries(search.entries());
  const page = Math.max(0, Number(params.page) || 0);
  const sizeParam = Number(params.size);
  const size = (pageSizes.options as readonly number[]).includes(sizeParam)
    ? sizeParam
    : pageSizes[viewport];

  /** Đổi nhiều khóa cùng lúc (vd áp dụng bộ lọc từ Drawer trên mobile). */
  const setFilters = (values: Row) => {
    const next = new URLSearchParams(search);
    Object.entries(values).forEach(([key, value]) => {
      if (isEmpty(value)) next.delete(key);
      else next.set(key, String(value));
    });
    if (!("page" in values)) next.delete("page");
    set(next, { replace: true });
  };
  const setFilter = (key: string, value: any) => setFilters({ [key]: value });
  const setPage = (p: number, s: number = size) =>
    s === size ? setFilters({ page: p || undefined }) : setFilters({ size: s, page: undefined });

  return { params, page, size, setFilter, setFilters, setPage };
}
