import { useState } from "react";
import { Alert, Button, Form, Input, Select, Space } from "antd";
import { CheckOutlined, CloseOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData, useFilters } from "../../hooks";
import { options, requestStatuses } from "../../constants/labels";
import { date } from "../../utils/format";
import { DataTable, Editor, ErrorState, FilterToolbar, PageHeader, StatusBadge } from "../../components/common";

const code = (id: number) => `YC${String(id).padStart(3, "0")}`;

export function DeleteRequests() {
  const { params, page, size, setFilters, setPage } = useFilters();
  const { can } = useAuth();
  const allowed = can("DELETE_REQUEST") || can("DELETE_APPROVE");
  const approver = can("DELETE_APPROVE");
  const status = params.status || "";
  const query = useData("/delete-requests", { status, page, size }, allowed, { keepPrevious: true });
  const [decision, setDecision] = useState<Row | null>(null);
  if (!allowed)
    return <ErrorState title="Bạn không có quyền xem yêu cầu xóa" description="Liên hệ quản trị viên nếu bạn cần quyền này." />;

  const decide = (r: Row) =>
    approver && r.status === "PENDING" ? (
      <Space size={6} wrap>
        <Button size="small" type="primary" danger icon={<CheckOutlined />} onClick={() => setDecision({ ...r, accepted: true })}>
          Chấp thuận
        </Button>
        <Button size="small" icon={<CloseOutlined />} onClick={() => setDecision({ ...r, accepted: false })}>
          Từ chối
        </Button>
      </Space>
    ) : null;

  return (
    <>
      <PageHeader
        title={approver ? "Phê duyệt yêu cầu xóa" : "Yêu cầu xóa của tôi"}
        description="Theo dõi yêu cầu, lý do và kết quả xử lý."
      />
      <FilterToolbar
        values={params}
        onApply={setFilters}
        filterKeys={["status"]}
        renderFilters={(v, set) => (
          <Select
            allowClear
            value={v.status || undefined}
            placeholder="Tất cả trạng thái"
            aria-label="Lọc theo trạng thái"
            options={options(requestStatuses)}
            onChange={(x) => set("status", x)}
          />
        )}
      />
      <DataTable
        query={query}
        page={page}
        size={size}
        onPageChange={setPage}
        empty={
          status
            ? { filtered: true, title: "Không có yêu cầu ở trạng thái này.", action: <Button onClick={() => setFilters({ status: undefined })}>Xem tất cả</Button> }
            : { title: "Chưa có yêu cầu xóa nào." }
        }
        columns={[
          {
            title: "Dự án",
            dataIndex: "project_name",
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <strong>{v}</strong>
                <small>
                  {code(r.id)} · {r.project_code}
                </small>
              </span>
            ),
          },
          {
            title: "Người yêu cầu",
            dataIndex: "requester_name",
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <span>{v}</span>
                <small>{date(r.created_at, true)}</small>
              </span>
            ),
          },
          { title: "Lý do", dataIndex: "reason", width: 260, ellipsis: true },
          { title: "Trạng thái", dataIndex: "status", render: (v: string) => <StatusBadge value={v} /> },
          {
            title: "Ý kiến xử lý",
            dataIndex: "review_note",
            width: 240,
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <span>{v || "—"}</span>
                {r.reviewer_name && (
                  <small>
                    {r.reviewer_name} {r.reviewed_at && `· ${date(r.reviewed_at, true)}`}
                  </small>
                )}
              </span>
            ),
          },
          ...(approver
            ? [
                {
                  title: <span className="sr-only">Thao tác</span>,
                  key: "actions",
                  fixed: "right" as const,
                  width: 210,
                  render: (_: any, r: Row) => <div className="action-cell">{decide(r)}</div>,
                },
              ]
            : []),
        ]}
        renderCard={(r) => (
          <>
            <div className="data-card__head">
              <div className="data-card__main">
                <span className="data-card__title">{r.project_name}</span>
                <span className="data-card__sub">
                  {code(r.id)} · {r.project_code}
                </span>
              </div>
              <StatusBadge value={r.status} />
            </div>
            <dl className="data-card__meta">
              <dt>Người gửi</dt>
              <dd>
                {r.requester_name} · {date(r.created_at, true)}
              </dd>
              <dt>Lý do</dt>
              <dd>{r.reason}</dd>
              {r.review_note && (
                <>
                  <dt>Ý kiến</dt>
                  <dd>
                    {r.review_note}
                    {r.reviewer_name && <span className="muted block">{r.reviewer_name}</span>}
                  </dd>
                </>
              )}
            </dl>
            {decide(r) && <div className="data-card__actions">{decide(r)}</div>}
          </>
        )}
      />
      {decision && (
        <Editor
          title={decision.accepted ? "Chấp thuận xóa dự án" : "Từ chối yêu cầu xóa"}
          initial={{ accepted: decision.accepted }}
          path={`/delete-requests/${decision.id}/decision`}
          success={decision.accepted ? "Đã chấp thuận yêu cầu, dự án đã được xóa mềm." : "Đã từ chối yêu cầu xóa."}
          onClose={() => setDecision(null)}
          width={560}
        >
          <Alert
            showIcon
            type={decision.accepted ? "warning" : "info"}
            message={decision.project_name}
            description={
              decision.accepted
                ? "Dự án sẽ được xóa mềm và không xuất hiện trong danh sách/báo cáo thông thường."
                : "Dự án được giữ lại và nhân viên sẽ thấy ý kiến xử lý."
            }
            style={{ marginBottom: 16 }}
          />
          <p>
            <strong>Lý do yêu cầu: </strong>
            {decision.reason}
          </p>
          <Form.Item
            name="review_note"
            label="Ý kiến phê duyệt"
            rules={[{ required: !decision.accepted, message: "Cần nhập lý do từ chối" }, { max: 2000 }]}
          >
            <Input.TextArea rows={4} maxLength={2000} />
          </Form.Item>
        </Editor>
      )}
    </>
  );
}
