import { useState } from "react";
import { Link } from "react-router-dom";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { Button, DatePicker, Descriptions, Modal, Select } from "antd";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { get } from "../../api/client";
import { useData, useFilters } from "../../hooks";
import { date } from "../../utils/format";
import { DataTable, FilterToolbar, PageHeader } from "../../components/common";
import { RUN_STATUSES, RunStatus, TRIGGERS, duration, resultText, triggerLabel } from "./jobUtils";

const FILTER_KEYS = ["job", "status", "trigger", "from", "to"];

/** ADMIN: lịch sử chạy job, lọc theo job, trạng thái, cách kích hoạt, ngày; phân trang phía server. */
export function JobRuns() {
  const { params, page, size, setFilters, setPage } = useFilters();
  const filters: Row = {};
  FILTER_KEYS.forEach((k) => params[k] && (filters[k] = params[k]));
  const jobs = useData("/jobs");
  const query = useQuery({
    queryKey: ["/job-runs", { ...filters, page, size }],
    queryFn: () => get("/job-runs", { ...filters, page, size }),
    placeholderData: keepPreviousData,
    // Có lượt đang chạy thì làm mới để thấy kết quả khi kết thúc.
    refetchInterval: (q) => ((q.state.data as Row | undefined)?.items?.some((r: Row) => r.status === "RUNNING") ? 4000 : false),
  });
  const [detail, setDetail] = useState<Row | null>(null);
  const filtered = FILTER_KEYS.some((k) => params[k]);

  const columns = [
    {
      title: "Job",
      dataIndex: "job_name",
      render: (v: string, r: Row) => (
        <span className="cell-stack">
          <strong>{v}</strong>
          <small>
            {r.job_code} · {r.handler_class}
          </small>
        </span>
      ),
    },
    {
      title: "Kích hoạt",
      dataIndex: "trigger_type",
      render: (v: string, r: Row) => (
        <span className="cell-stack">
          <span>{triggerLabel(v)}</span>
          {r.triggered_by_name && <small>{r.triggered_by_name}</small>}
        </span>
      ),
    },
    { title: "Bắt đầu", dataIndex: "started_at", width: 150, render: (v: string) => date(v, true) },
    { title: "Kết thúc", dataIndex: "finished_at", width: 150, render: (v: string) => (v ? date(v, true) : "—") },
    { title: "Thời lượng", dataIndex: "duration_seconds", render: (v: number) => duration(v) },
    { title: "Trạng thái", dataIndex: "status", render: (v: string) => <RunStatus status={v} /> },
    {
      title: "Kết quả",
      dataIndex: "message",
      render: (_: string, r: Row) => <span className="job-run-result">{resultText(r)}</span>,
    },
    {
      title: <span className="sr-only">Thao tác</span>,
      key: "actions",
      fixed: "right" as const,
      render: (_: any, r: Row) => (
        <Button size="small" onClick={() => setDetail(r)}>
          Chi tiết
        </Button>
      ),
    },
  ];

  const card = (r: Row) => (
    <div>
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.job_name}</span>
          <span className="data-card__sub">
            {triggerLabel(r.trigger_type)}
            {r.triggered_by_name ? ` · ${r.triggered_by_name}` : ""} · {date(r.started_at, true)}
          </span>
        </div>
        <RunStatus status={r.status} />
      </div>
      <dl className="data-card__meta">
        <dt>Class</dt>
        <dd>{r.handler_class}</dd>
        <dt>Thời lượng</dt>
        <dd>{duration(r.duration_seconds)}</dd>
        <dt>Kết quả</dt>
        <dd>{resultText(r)}</dd>
        {r.error_message && (
          <>
            <dt>Lỗi</dt>
            <dd className="danger">{r.error_message}</dd>
          </>
        )}
      </dl>
      <Button onClick={() => setDetail(r)}>Chi tiết</Button>
    </div>
  );

  return (
    <>
      <PageHeader
        title="Lịch sử chạy job"
        description="Mỗi lượt chạy tự động hoặc thủ công và kết quả theo đối tượng được quét và theo từng kênh thông báo."
        extra={
          <Link to="/jobs">
            <Button>Quản lý job</Button>
          </Link>
        }
      />
      <FilterToolbar
        values={params}
        onApply={setFilters}
        filterKeys={FILTER_KEYS}
        renderFilters={(v, set) => (
          <>
            <Select
              allowClear
              placeholder="Job"
              aria-label="Lọc theo job"
              value={v.job ? Number(v.job) : undefined}
              options={(jobs.data || []).map((j: Row) => ({ value: j.id, label: j.name }))}
              onChange={(x) => set("job", x)}
            />
            <Select allowClear placeholder="Trạng thái" aria-label="Lọc theo trạng thái" value={v.status || undefined} options={RUN_STATUSES} onChange={(x) => set("status", x)} />
            <Select allowClear placeholder="Cách kích hoạt" aria-label="Lọc theo cách kích hoạt" value={v.trigger || undefined} options={TRIGGERS} onChange={(x) => set("trigger", x)} />
            <DatePicker placeholder="Từ ngày" aria-label="Từ ngày" format="DD/MM/YYYY" inputReadOnly value={v.from ? dayjs(v.from) : null} onChange={(d) => set("from", d?.format("YYYY-MM-DD"))} />
            <DatePicker placeholder="Đến ngày" aria-label="Đến ngày" format="DD/MM/YYYY" inputReadOnly value={v.to ? dayjs(v.to) : null} onChange={(d) => set("to", d?.format("YYYY-MM-DD"))} />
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
        empty={filtered ? { filtered: true, title: "Không có lượt chạy phù hợp với bộ lọc." } : { title: "Chưa có lượt chạy nào." }}
      />
      <Modal title={detail ? `Lượt chạy #${detail.id}` : ""} open={!!detail} onCancel={() => setDetail(null)} footer={<Button onClick={() => setDetail(null)}>Đóng</Button>} width={560} centered>
        {detail && (
          <Descriptions
            column={1}
            size="small"
            items={[
              { key: "job", label: "Job", children: `${detail.job_name} (${detail.job_code})` },
              { key: "class", label: "Class đã thực thi", children: detail.handler_class },
              { key: "status", label: "Trạng thái", children: <RunStatus status={detail.status} /> },
              { key: "trigger", label: "Kích hoạt", children: `${triggerLabel(detail.trigger_type)}${detail.triggered_by_name ? ` bởi ${detail.triggered_by_name}` : ""}` },
              { key: "start", label: "Bắt đầu", children: date(detail.started_at, true) },
              { key: "end", label: "Kết thúc", children: detail.finished_at ? date(detail.finished_at, true) : "Đang chạy" },
              { key: "dur", label: "Thời lượng", children: duration(detail.duration_seconds) },
              { key: "scan", label: "Đối tượng được quét", children: `${detail.scanned_projects} dự án, ${detail.scanned_tasks} đầu việc` },
              { key: "elig", label: "Đối tượng khớp mốc nhắc", children: detail.eligible_count },
              { key: "app", label: "Thông báo chuông đã tạo", children: detail.in_app_created },
              { key: "email", label: "Email", children: `${detail.email_simulated} mô phỏng, ${detail.email_skipped} bỏ qua` },
              { key: "zalo", label: "Zalo", children: `${detail.zalo_simulated} mô phỏng, ${detail.zalo_skipped} bỏ qua` },
              { key: "err", label: "Đối tượng lỗi", children: detail.error_count },
              { key: "msg", label: "Tóm tắt", children: detail.message || "—" },
              ...(detail.error_message ? [{ key: "error", label: "Lỗi", children: <span className="danger">{detail.error_message}</span> }] : []),
              {
                key: "log",
                label: "Nhật ký Email/Zalo",
                children: <Link to={`/notification-deliveries?run=${detail.id}`}>Xem nhật ký của lượt này</Link>,
              },
            ]}
          />
        )}
      </Modal>
    </>
  );
}
