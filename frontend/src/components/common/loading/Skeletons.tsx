import { Skeleton } from "antd";

/** Skeleton bảng: giữ khung tương tự bảng thật để không nhảy bố cục khi dữ liệu về. */
export function SkeletonTable({ rows = 6 }: { rows?: number }) {
  return (
    <div className="skeleton-table" role="status" aria-live="polite" aria-busy="true">
      <span className="sr-only">Đang tải dữ liệu</span>
      <div className="skeleton-table__head" />
      {Array.from({ length: rows }, (_, i) => (
        <div className="skeleton-table__row" key={i}>
          <Skeleton.Avatar active size={32} />
          <Skeleton.Input active size="small" className="skeleton-table__main" />
          <Skeleton.Input active size="small" className="skeleton-table__cell" />
          <Skeleton.Button active size="small" className="skeleton-table__pill" />
        </div>
      ))}
    </div>
  );
}

/** Tên cũ, giữ để tương thích. */
export const TableSkeleton = SkeletonTable;

/** Skeleton cho Dashboard: 4 thẻ số liệu và 2 khối biểu đồ. */
export function DashboardSkeleton() {
  return (
    <div className="dashboard-skeleton" role="status" aria-live="polite" aria-busy="true">
      <span className="sr-only">Đang tải báo cáo</span>
      <div className="stat-grid">
        {[0, 1, 2, 3].map((i) => (
          <div key={i} className="stat-card">
            <Skeleton active avatar={{ shape: "square", size: 40 }} title={{ width: "60%" }} paragraph={{ rows: 1, width: "40%" }} />
          </div>
        ))}
      </div>
      <div className="dashboard-grid">
        <div className="panel">
          <Skeleton active title={{ width: "45%" }} paragraph={false} />
          <div className="chart-skeleton">
            <Skeleton.Avatar active size={180} shape="circle" />
          </div>
        </div>
        <div className="panel">
          <Skeleton active title={{ width: "40%" }} paragraph={{ rows: 7 }} />
        </div>
      </div>
    </div>
  );
}
