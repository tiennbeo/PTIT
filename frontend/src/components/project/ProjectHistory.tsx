import { useState } from "react";
import { Space, Timeline } from "antd";
import type { Row } from "../../types";
import { useData, useViewport } from "../../hooks";
import { pageSizes } from "../../theme/tokens";
import { date } from "../../utils/format";
import { DataTable, EmptyState, Pagination, QueryState, StatusBadge } from "../common";

function usePaging() {
  const { viewport } = useViewport();
  const [state, setState] = useState<{ page: number; size: number }>({ page: 0, size: pageSizes[viewport] });
  return { ...state, onChange: (page: number, size: number) => setState({ page, size }) };
}

/** Lịch sử tiến độ của dự án (phân trang phía server). */
export function ProgressHistory({ projectId }: { projectId: number | string }) {
  const { page, size, onChange } = usePaging();
  const { isMobile } = useViewport();
  const query = useData(`/projects/${projectId}/updates`, { page, size }, true, { keepPrevious: true });
  const items: Row[] = query.data?.items || [];
  return (
    <QueryState query={query}>
      {items.length ? (
        <>
          <Timeline
            items={items.map((u) => ({
              color: u.status === "COMPLETED" ? "green" : "blue",
              children: (
                <div>
                  <Space>
                    <strong>{u.progress}%</strong>
                    <StatusBadge value={u.status} />
                  </Space>
                  <p className="prewrap">{u.content}</p>
                  <small className="muted">
                    {u.author_name} · {date(u.created_at, true)}
                  </small>
                </div>
              ),
            }))}
          />
          <Pagination page={page} size={size} total={query.data?.totalElements || 0} onChange={onChange} compact={isMobile} disabled={query.isPlaceholderData} />
        </>
      ) : (
        <EmptyState compact title="Chưa có cập nhật tiến độ" />
      )}
    </QueryState>
  );
}

/** Lịch sử phân công của dự án (phân trang phía server). */
export function AssignmentHistory({ projectId }: { projectId: number | string }) {
  const { page, size, onChange } = usePaging();
  const query = useData(`/projects/${projectId}/assignments`, { page, size }, true, { keepPrevious: true });
  return (
    <DataTable
      rowKey="id"
      query={query}
      page={page}
      size={size}
      onPageChange={onChange}
      empty={{ title: "Chưa có lịch sử phân công" }}
      renderCard={(h: Row) => (
        <>
          <span className="data-card__title">{h.assignee_name || "Chờ phân công"}</span>
          <span className="data-card__sub">
            {h.team_name} · {date(h.created_at, true)} · giao bởi {h.assigned_by_name}
          </span>
          {h.note && <p className="muted" style={{ margin: "6px 0 0" }}>{h.note}</p>}
        </>
      )}
      columns={[
        { title: "Thời gian", dataIndex: "created_at", render: (v: string) => date(v, true) },
        { title: "Nhóm", dataIndex: "team_name" },
        { title: "Người phụ trách", dataIndex: "assignee_name", render: (v: string) => v || "Chờ phân công" },
        { title: "Người giao", dataIndex: "assigned_by_name" },
        { title: "Ghi chú", dataIndex: "note", render: (v: string) => v || "—" },
      ]}
    />
  );
}
