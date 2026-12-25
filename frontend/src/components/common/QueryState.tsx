import { ReactNode } from "react";
import { CrystalLoader } from "./loading/CrystalLoader";
import { ErrorState } from "./EmptyState";

/**
 * Hiển thị đang tải / lỗi (có nút thử lại) / nội dung cho một query.
 * Chi tiết lỗi đã được báo bằng toast; ở đây chỉ giữ trạng thái trang để thử lại.
 */
export function QueryState({
  query,
  children,
  loading,
}: {
  query: any;
  children: ReactNode;
  /** Nội dung khi đang tải lần đầu; mặc định Inline Crystal Loading. Bảng/Dashboard truyền Skeleton. */
  loading?: ReactNode;
}) {
  if (query.isPending) return <>{loading ?? <CrystalLoader variant="inline" />}</>;
  if (query.error && !query.data)
    return <ErrorState onRetry={() => query.refetch()} retrying={query.isFetching} />;
  return <>{children}</>;
}
