import { Button } from "antd";
import type { Row } from "../../types";
import { useData, useFilters } from "../../hooks";
import { date } from "../../utils/format";
import { Badge, DataTable, FilterToolbar, PageHeader } from "../../components/common";

export function AuditLogs() {
  const { params, page, size, setFilters, setPage } = useFilters();
  const q = params.q || "";
  const query = useData("/audit-logs", { q, page, size }, true, { keepPrevious: true });
  return (
    <>
      <PageHeader title="Nhật ký hệ thống" description="Lịch sử thao tác được lưu tự động và chỉ cho phép xem." />
      <FilterToolbar
        values={params}
        onApply={setFilters}
        search={{ value: q, placeholder: "Người thao tác, hành động hoặc loại dữ liệu", onSearch: (v) => setFilters({ q: v }) }}
      />
      <DataTable
        query={query}
        page={page}
        size={size}
        onPageChange={setPage}
        empty={
          q
            ? { filtered: true, title: "Không tìm thấy nhật ký phù hợp.", action: <Button onClick={() => setFilters({ q: undefined })}>Xóa từ khóa</Button> }
            : { title: "Chưa có nhật ký thao tác." }
        }
        columns={[
          { title: "Thời gian", dataIndex: "created_at", width: 150, render: (v: string) => <span className="muted">{date(v, true)}</span> },
          { title: "Người thao tác", dataIndex: "actor_name", render: (v: string) => v || "Hệ thống" },
          { title: "Hành động", dataIndex: "action", render: (v: string) => <Badge tone="blue">{v}</Badge> },
          {
            title: "Đối tượng",
            dataIndex: "entity_type",
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <span>{v}</span>
                {r.entity_id != null && <small>ID {r.entity_id}</small>}
              </span>
            ),
          },
          { title: "Nội dung", dataIndex: "details", ellipsis: true, width: 320, render: (v: string) => v || "—" },
        ]}
        renderCard={(r) => (
          <>
            <div className="data-card__head">
              <div className="data-card__main">
                <Badge tone="blue">{r.action}</Badge>
                <span className="data-card__sub" style={{ marginTop: 6 }}>
                  {date(r.created_at, true)} · {r.actor_name || "Hệ thống"}
                </span>
              </div>
            </div>
            <dl className="data-card__meta">
              <dt>Đối tượng</dt>
              <dd>
                {r.entity_type}
                {r.entity_id != null && ` #${r.entity_id}`}
              </dd>
              {r.details && (
                <>
                  <dt>Nội dung</dt>
                  <dd>{r.details}</dd>
                </>
              )}
            </dl>
          </>
        )}
      />
    </>
  );
}
