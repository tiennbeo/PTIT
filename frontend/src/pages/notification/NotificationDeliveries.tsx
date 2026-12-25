import { Alert, Button, DatePicker, Select } from "antd";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { useData, useFilters } from "../../hooks";
import { date } from "../../utils/format";
import { Badge, DataTable, FilterToolbar, PageHeader } from "../../components/common";

const CHANNELS = [
  { value: "EMAIL", label: "Email" },
  { value: "ZALO", label: "Zalo" },
];
const STATUSES = [
  { value: "SIMULATED", label: "Mô phỏng" },
  { value: "SKIPPED", label: "Bỏ qua" },
];
const EVENTS = [
  { value: "PROJECT_CREATED", label: "Tạo dự án" },
  { value: "PROJECT_MEMBER_ADDED", label: "Thành viên mới của dự án" },
  { value: "TASK_CREATED", label: "Giao đầu việc" },
  { value: "PROJECT_REACHED_100", label: "Dự án đạt 100%" },
  { value: "PROJECT_COMPLETED", label: "Xác nhận hoàn thành dự án" },
];
const FILTER_KEYS = ["channel", "event", "status", "from", "to"];
const RUN_KEY = "run";

const channelLabel = (v: string) => CHANNELS.find((c) => c.value === v)?.label || v;
const StatusBadge = ({ status }: { status: string }) => (
  <Badge tone={status === "SIMULATED" ? "blue" : "orange"}>{status === "SIMULATED" ? "Mô phỏng" : "Bỏ qua"}</Badge>
);

/** ADMIN: nhật ký Email/Zalo (mô phỏng). Bảng trên desktop/tablet, khối từng dòng trên mobile; phân trang phía server. */
export function NotificationDeliveries() {
  const { params, page, size, setFilters, setPage } = useFilters();
  const filters: Row = {};
  FILTER_KEYS.forEach((k) => params[k] && (filters[k] = params[k]));
  // Lọc theo lượt chạy job (liên kết từ Lịch sử chạy job).
  if (params[RUN_KEY]) filters[RUN_KEY] = params[RUN_KEY];
  const query = useData("/notification-deliveries", { ...filters, page, size }, true, { keepPrevious: true });
  const filtered = FILTER_KEYS.some((k) => params[k]) || !!params[RUN_KEY];

  const columns = [
    { title: "Thời gian", dataIndex: "created_at", width: 150, render: (v: string) => <span className="muted">{date(v, true)}</span> },
    { title: "Kênh", dataIndex: "channel", width: 90, render: (v: string) => <Badge tone="slate">{channelLabel(v)}</Badge> },
    {
      title: "Sự kiện",
      dataIndex: "event_label",
      render: (v: string, r: Row) => (
        <span className="cell-stack delivery-cell">
          <strong>{v}</strong>
          <small>{r.project_name}</small>
        </span>
      ),
    },
    { title: "Người nhận", dataIndex: "recipient_name", render: (v: string) => v || "—" },
    { title: "Đích (đã che)", dataIndex: "target_masked", render: (v: string) => v || "—" },
    {
      title: "Trạng thái",
      dataIndex: "status",
      width: 150,
      render: (v: string, r: Row) => (
        <span className="cell-stack delivery-cell">
          <StatusBadge status={v} />
          {r.skip_reason && <small className="danger">{r.skip_reason}</small>}
        </span>
      ),
    },
    { title: "Nội dung mô phỏng", dataIndex: "message", render: (v: string) => <span className="delivery-cell">{v}</span> },
  ];

  const card = (r: Row) => (
    <div className="delivery-card">
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.event_label}</span>
          <span className="data-card__sub">
            {channelLabel(r.channel)} · {date(r.created_at, true)}
          </span>
        </div>
        <StatusBadge status={r.status} />
      </div>
      {r.skip_reason && <p className="danger delivery-card__reason">{r.skip_reason}</p>}
      <dl className="data-card__meta">
        <dt>Người nhận</dt>
        <dd>{r.recipient_name || "—"}</dd>
        <dt>Đích</dt>
        <dd>{r.target_masked || "—"}</dd>
        <dt>Dự án</dt>
        <dd>{r.project_name || "—"}</dd>
        <dt>Nội dung</dt>
        <dd>{r.message}</dd>
      </dl>
    </div>
  );

  return (
    <>
      <PageHeader
        title="Nhật ký Email/Zalo"
        description="Lịch sử mô phỏng gửi thông báo qua Email và Zalo. Chưa có tin nhắn nào được gửi thật."
      />
      {params[RUN_KEY] && (
        <Alert
          className="info-banner"
          showIcon
          type="info"
          message={`Đang xem nhật ký của lượt chạy job #${params[RUN_KEY]}`}
          action={<Button size="small" onClick={() => setFilters({ [RUN_KEY]: undefined })}>Bỏ lọc</Button>}
        />
      )}
      <FilterToolbar
        values={params}
        onApply={setFilters}
        filterKeys={FILTER_KEYS}
        renderFilters={(v, set) => (
          <>
            <Select allowClear placeholder="Kênh" aria-label="Lọc theo kênh" value={v.channel || undefined} options={CHANNELS} onChange={(x) => set("channel", x)} />
            <Select allowClear placeholder="Sự kiện" aria-label="Lọc theo sự kiện" value={v.event || undefined} options={EVENTS} onChange={(x) => set("event", x)} />
            <Select allowClear placeholder="Trạng thái" aria-label="Lọc theo trạng thái" value={v.status || undefined} options={STATUSES} onChange={(x) => set("status", x)} />
            <DatePicker
              placeholder="Từ ngày"
              aria-label="Từ ngày"
              format="DD/MM/YYYY"
              inputReadOnly
              value={v.from ? dayjs(v.from) : null}
              onChange={(d) => set("from", d?.format("YYYY-MM-DD"))}
            />
            <DatePicker
              placeholder="Đến ngày"
              aria-label="Đến ngày"
              format="DD/MM/YYYY"
              inputReadOnly
              value={v.to ? dayjs(v.to) : null}
              onChange={(d) => set("to", d?.format("YYYY-MM-DD"))}
            />
          </>
        )}
      />
      <DataTable
        query={query}
        columns={columns}
        page={page}
        size={size}
        onPageChange={setPage}
        renderCard={card}
        empty={filtered ? { filtered: true, title: "Không có nhật ký phù hợp với bộ lọc." } : { title: "Chưa có nhật ký Email/Zalo. Bật kênh ở Cấu hình thông báo để bắt đầu ghi." }}
      />
    </>
  );
}
