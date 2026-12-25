import { ReactNode, useEffect, useState } from "react";
import { Spin, Table } from "antd";
import type { TableProps } from "antd";
import type { Row } from "../../types";
import { pageSizes } from "../../theme/tokens";
import { useViewport } from "../../hooks/useViewport";
import { Pagination } from "./Pagination";
import { EmptyState, ErrorState } from "./EmptyState";
import { SkeletonTable } from "./loading/Skeletons";
import { APP_SCROLL_ID } from "../../constants/layout";

export interface EmptyConfig {
  title?: ReactNode;
  description?: ReactNode;
  action?: ReactNode;
  /** Rỗng do đang có bộ lọc/tìm kiếm. */
  filtered?: boolean;
}

type Common = {
  columns: TableProps<Row>["columns"];
  rowKey?: string;
  /** Mobile: hiển thị dạng thẻ thay cho bảng (thông tin quan trọng trước). */
  renderCard?: (row: Row) => ReactNode;
  empty?: EmptyConfig;
  /** Thêm thuộc tính cho antd Table (vd onChange để sắp xếp). */
  tableProps?: Omit<TableProps<Row>, "columns" | "dataSource" | "pagination">;
  /** false: không phân trang (danh sách nhỏ, cố định). */
  paginate?: boolean;
  className?: string;
};

type ServerMode = Common & {
  /** Kết quả useData với {items,totalElements} từ backend (phân trang phía server). */
  query: any;
  page: number;
  size: number;
  onPageChange: (page: number, size: number) => void;
  rows?: never;
};
type ClientMode = Common & {
  /** Toàn bộ dữ liệu (API không phân trang) → phân trang phía frontend. */
  rows: Row[];
  query?: never;
  page?: never;
  size?: never;
  onPageChange?: never;
};

/**
 * Bảng dữ liệu enterprise dùng chung.
 * - Phân biệt rõ: đang tải (Skeleton) / lỗi (ErrorState + Thử lại) / rỗng (EmptyState).
 * - Header bảng cố định khi cuộn vùng nội dung; thanh phân trang luôn ở đáy vùng nhìn thấy.
 * - Chỉ bảng cuộn ngang khi nhiều cột; cột "fixed: right" luôn hiển thị.
 */
export function DataTable(props: ServerMode | ClientMode) {
  const { columns, rowKey = "id", renderCard, empty, tableProps, paginate = true, className = "" } = props;
  const { isMobile, viewport } = useViewport();
  const [localPage, setLocalPage] = useState(0);
  const [localSize, setLocalSize] = useState<number>(pageSizes[viewport]);

  const server = "query" in props && props.query !== undefined;
  const query = server ? props.query : null;
  const page = server ? props.page! : localPage;
  const size = server ? props.size! : localSize;
  const all: Row[] = server ? query?.data?.items || [] : props.rows || [];
  const total: number = server ? query?.data?.totalElements || 0 : all.length;
  const rows = server || !paginate ? all : all.slice(page * size, (page + 1) * size);
  const onPage = (p: number, s: number) => {
    if (server) props.onPageChange!(p, s);
    else {
      setLocalPage(p);
      setLocalSize(s);
    }
    document.getElementById(APP_SCROLL_ID)?.scrollTo({ top: 0, behavior: "smooth" });
  };

  // Trang hiện tại vượt quá số trang (vd sau khi dữ liệu giảm): lùi về trang cuối hợp lệ.
  const pages = Math.max(1, Math.ceil(total / size));
  useEffect(() => {
    if (total > 0 && page >= pages) onPage(pages - 1, size);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [total, page, pages, size]);

  const pending = server && query.isPending;
  const failed = server && query.isError && !query.data;
  const refreshing = server && query.isFetching && query.isPlaceholderData;

  const emptyNode = (
    <EmptyState
      compact
      filtered={empty?.filtered}
      title={empty?.title ?? (empty?.filtered ? "Không tìm thấy dữ liệu phù hợp" : "Chưa có dữ liệu")}
      description={
        empty?.description ?? (empty?.filtered ? "Thử thay đổi từ khóa hoặc đặt lại bộ lọc." : undefined)
      }
      action={empty?.action}
    />
  );

  let body: ReactNode;
  if (pending) body = <SkeletonTable rows={Math.min(size, 8)} />;
  else if (failed) body = <ErrorState onRetry={() => query.refetch()} retrying={query.isFetching} />;
  else if (isMobile && renderCard)
    body = rows.length ? (
      <Spin spinning={!!refreshing} delay={200}>
        <ul className="data-cards" aria-busy={!!refreshing}>
          {rows.map((r) => (
            <li key={r[rowKey]} className="data-card">
              {renderCard(r)}
            </li>
          ))}
        </ul>
      </Spin>
    ) : (
      emptyNode
    );
  else
    body = (
      <Table<Row>
        rowKey={rowKey}
        dataSource={rows}
        columns={columns}
        pagination={false}
        loading={refreshing ? { spinning: true, delay: 200 } : false}
        scroll={{ x: "max-content" }}
        sticky={{ offsetHeader: 0, getContainer: () => document.getElementById(APP_SCROLL_ID) || window }}
        locale={{ emptyText: emptyNode }}
        {...tableProps}
      />
    );

  return (
    <section className={`data-table${isMobile && renderCard ? " is-cards" : ""} ${className}`.trim()}>
      <div className="data-table__body">{body}</div>
      {paginate && !pending && !failed && total > 0 && (
        <div className="data-table__footer">
          <Pagination page={page} size={size} total={total} onChange={onPage} compact={isMobile} disabled={!!refreshing} />
        </div>
      )}
    </section>
  );
}
