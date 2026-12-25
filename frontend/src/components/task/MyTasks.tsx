import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Progress, Segmented } from "antd";
import type { Row } from "../../types";
import { useData, useViewport } from "../../hooks";
import { pageSizes } from "../../theme/tokens";
import { date } from "../../utils/format";
import { DataTable, DueLabel, TaskStatusBadge } from "../common";

const SCOPES = [
  { value: "open", label: "Chưa hoàn thành" },
  { value: "done", label: "Đã hoàn thành" },
];

/** Mục "Công việc được giao" trên trang chủ Nhân viên. */
export function MyTasks() {
  const { viewport } = useViewport();
  const navigate = useNavigate();
  const [scope, setScope] = useState("open");
  const [page, setPage] = useState(0);
  const [size, setSize] = useState<number>(pageSizes[viewport]);
  const query = useData("/tasks/mine", { scope, page, size }, true, { keepPrevious: true });

  const columns = [
    {
      title: "Công việc",
      dataIndex: "title",
      render: (v: string, r: Row) => (
        <span className="cell-stack project-name">
          <Link to={`/tasks/${r.id}`}>
            <strong>{v}</strong>
          </Link>
          <small>{r.project_name}</small>
        </span>
      ),
    },
    { title: "Người giao", dataIndex: "assigned_by_name" },
    { title: "Ngày giao", dataIndex: "assigned_at", render: (v: string) => date(v) },
    {
      title: "Hạn hoàn thành",
      dataIndex: "due_date",
      render: (_: string, r: Row) => <DueLabel row={r} />,
    },
    { title: "Trạng thái", dataIndex: "status", render: (v: string) => <TaskStatusBadge value={v} /> },
    {
      title: "Tiến độ",
      dataIndex: "progress",
      render: (v: number) => (
        <Progress className="progress-cell" percent={v} size="small" format={(n) => `${n}%`} aria-label={`Tiến độ ${v}%`} />
      ),
    },
  ];

  const card = (r: Row) => (
    <Link to={`/tasks/${r.id}`} className="data-card__link">
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.title}</span>
          <span className="data-card__sub">{r.project_name}</span>
        </div>
        <TaskStatusBadge value={r.status} />
      </div>
      <Progress percent={r.progress} size="small" format={(n) => `${n}%`} />
      <dl className="data-card__meta">
        <dt>Người giao</dt>
        <dd>{r.assigned_by_name}</dd>
        <dt>Ngày giao</dt>
        <dd>{date(r.assigned_at)}</dd>
        <dt>Hạn</dt>
        <dd>
          <DueLabel row={r} />
        </dd>
      </dl>
    </Link>
  );

  return (
    <section aria-label="Công việc được giao" className="task-section">
      <div className="task-section__head">
        <h2 className="section-title">Công việc được giao</h2>
        <Segmented
          value={scope}
          options={SCOPES}
          onChange={(v) => {
            setScope(String(v));
            setPage(0);
          }}
        />
      </div>
      <DataTable
        query={query}
        columns={columns}
        page={page}
        size={size}
        onPageChange={(p, s) => {
          setPage(p);
          setSize(s);
        }}
        renderCard={card}
        tableProps={{ onRow: (r) => ({ onDoubleClick: () => navigate(`/tasks/${r.id}`) }) }}
        empty={{
          title: scope === "open" ? "Bạn chưa có công việc nào cần xử lý." : "Chưa có công việc nào đã hoàn thành.",
        }}
      />
    </section>
  );
}
