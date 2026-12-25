import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { get } from "../api/client";
import type { Row } from "../types";

/**
 * GET dữ liệu qua React Query, cache theo path + params.
 * Mỗi bộ params là một khóa cache riêng, nên phản hồi cũ (vd khi đang gõ tìm kiếm)
 * không ghi đè kết quả của bộ lọc mới nhất.
 *
 * keepPrevious: giữ dữ liệu trang trước khi chuyển trang/bộ lọc của danh sách,
 * tránh bảng nhấp nháy về Skeleton. Không dùng cho trang chi tiết.
 */
export function useData(
  path: string,
  params?: Row,
  enabled = true,
  options: { keepPrevious?: boolean } = {},
) {
  return useQuery({
    queryKey: [path, params],
    queryFn: () => get(path, params),
    enabled,
    placeholderData: options.keepPrevious ? keepPreviousData : undefined,
  });
}
