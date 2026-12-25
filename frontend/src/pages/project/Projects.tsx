import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Alert, Button, Progress, Segmented, Tooltip } from "antd";
import type { TableProps } from "antd";
import { AppstoreOutlined, EyeOutlined, PlusOutlined, UnorderedListOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData, useFilters } from "../../hooks";
import { priorityTones, priorities, statuses } from "../../constants/labels";
import { date } from "../../utils/format";
import { Badge, DataTable, DueLabel, EmptyState, PageHeader, QueryState, StatusBadge, SkeletonTable } from "../../components/common";
import { ProjectEditor, ProjectFilters } from "../../components/project";
import { MyTasks } from "../../components/task/MyTasks";

/** Cột cho phép sắp xếp: khớp danh sách backend chấp nhận (ProjectService.list). */
const SORTABLE: Record<string, string> = { name: "name", progress: "progress", due_date: "due_date" };
const FILTER_KEYS = ["q", "status", "team_id", "overdue"];

export function Projects() {
  const { params, page, size, setFilter, setFilters, setPage } = useFilters();
  const { can, user } = useAuth();
  const [edit, setEdit] = useState<Row | null>(null);
  const board = params.view === "board";
  const sort = SORTABLE[params.sort] ? params.sort : undefined;
  const direction = params.direction === "asc" ? "asc" : params.direction === "desc" ? "desc" : undefined;
  // Chỉ gửi các khóa backend hiểu (không gửi view/size thừa).
  const api: Row = {};
  FILTER_KEYS.forEach((k) => params[k] && (api[k] = params[k]));
  if (sort) {
    api.sort = sort;
    api.direction = direction || "asc";
  }
  const query = useData("/projects", { ...api, page: board ? 0 : page, size: board ? 100 : size }, true, { keepPrevious: !board });
  const navigate = useNavigate();
  const filtered = FILTER_KEYS.some((k) => params[k]);
  const canCreate = can("PROJECT_CREATE_DEPT") || can("PROJECT_CREATE_TEAM");

  const sortOrder = (key: string) =>
    sort === key ? (direction === "desc" ? ("descend" as const) : ("ascend" as const)) : null;
  const onTableChange: TableProps<Row>["onChange"] = (_p, _f, sorter) => {
    const s = Array.isArray(sorter) ? sorter[0] : sorter;
    const key = s?.order ? String(s.field) : undefined;
    setFilters({ sort: key, direction: key ? (s.order === "descend" ? "desc" : "asc") : undefined });
  };

  const columns = [
    {
      title: "Dự án",
      dataIndex: "name",
      sorter: true,
      sortOrder: sortOrder("name"),
      render: (v: string, r: Row) => (
        <span className="cell-stack project-name">
          <Link to={`/projects/${r.id}`}>
            <strong>{v}</strong>
          </Link>
          <small>
            {r.code} · {r.customer_name}
          </small>
        </span>
      ),
    },
    {
      title: "Nhóm / Phụ trách",
      render: (_: any, r: Row) => (
        <span className="cell-stack">
          <span>{r.team_name || "Chưa giao Nhóm"}</span>
          <small>{r.assignee_name || "Chưa phân công"}</small>
        </span>
      ),
    },
    {
      title: "Tiến độ",
      dataIndex: "progress",
      sorter: true,
      sortOrder: sortOrder("progress"),
      render: (v: number, r: Row) => (
        <Progress
          className="progress-cell"
          percent={v}
          size="small"
          status={r.overdue ? "exception" : undefined}
          format={(v) => `${v}%`}
          aria-label={`Tiến độ ${v}%`}
        />
      ),
    },
    {
      title: "Hạn hoàn thành",
      dataIndex: "due_date",
      sorter: true,
      sortOrder: sortOrder("due_date"),
      render: (_: string, r: Row) => <DueLabel row={r} />,
    },
    {
      title: "Ưu tiên",
      dataIndex: "priority",
      render: (v: string) => <Badge tone={priorityTones[v]}>{priorities[v]}</Badge>,
    },
    { title: "Trạng thái", dataIndex: "status", render: (v: string) => <StatusBadge value={v} /> },
    {
      title: <span className="sr-only">Thao tác</span>,
      key: "actions",
      fixed: "right" as const,
      width: 64,
      render: (_: any, r: Row) => (
        <div className="action-cell">
          <Tooltip title="Xem chi tiết">
            <Button type="text" className="icon-action" icon={<EyeOutlined />} onClick={() => navigate(`/projects/${r.id}`)} aria-label={`Xem chi tiết ${r.name}`} />
          </Tooltip>
        </div>
      ),
    },
  ];

  const card = (r: Row) => (
    <Link to={`/projects/${r.id}`} className="data-card__link">
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.name}</span>
          <span className="data-card__sub">
            {r.code} · {r.customer_name}
          </span>
        </div>
        <StatusBadge value={r.status} />
      </div>
      <Progress percent={r.progress} size="small" status={r.overdue ? "exception" : undefined}
          format={(v) => `${v}%`} />
      <dl className="data-card__meta">
        <dt>Phụ trách</dt>
        <dd>{r.assignee_name || r.team_name || "Chưa phân công"}</dd>
        <dt>Hạn</dt>
        <dd>
          <DueLabel row={r} />
        </dd>
      </dl>
    </Link>
  );

  const viewSwitch = (
    <div className="view-switch">
      <span className="muted">{query.data?.totalElements ?? 0} dự án</span>
      <Segmented
        value={board ? "board" : "list"}
        options={[
          { value: "list", label: "Danh sách", icon: <UnorderedListOutlined /> },
          { value: "board", label: "Bảng tiến độ", icon: <AppstoreOutlined /> },
        ]}
        onChange={(v) => setFilter("view", v === "list" ? undefined : v)}
      />
    </div>
  );

  return (
    <>
      <PageHeader
        title={user?.role === "EMPLOYEE" ? "Dự án của tôi" : user?.role === "LEADER" ? "Quản lý dự án Phòng" : "Dự án Nhóm"}
        description="Theo dõi thông tin, người phụ trách và tiến độ dự án."
        extra={
          canCreate && (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => setEdit({})}>
              Tạo dự án
            </Button>
          )
        }
      />
      {user?.role === "EMPLOYEE" && (
        <>
          <MyTasks />
          <h2 className="section-title">Danh sách dự án</h2>
        </>
      )}
      <ProjectFilters params={params} setFilters={setFilters} extra={viewSwitch} />
      {board ? (
        <QueryState query={query} loading={<div className="panel"><SkeletonTable rows={5} /></div>}>
          {query.data?.items.length ? (
            <div className="kanban" role="list" aria-label="Bảng tiến độ theo trạng thái">
              {Object.entries(statuses).map(([status]) => {
                const items = query.data.items.filter((r: Row) => r.status === status);
                return (
                  <section key={status} className="kanban-column" role="listitem" aria-label={statuses[status]}>
                    <div className="kanban-title">
                      <StatusBadge value={status} />
                      <span className="muted">{items.length}</span>
                    </div>
                    {items.length === 0 ? (
                      <EmptyState compact title="Chưa có dự án" />
                    ) : (
                      items.map((r: Row) => (
                        <button key={r.id} type="button" onClick={() => navigate(`/projects/${r.id}`)} className="kanban-card">
                          <small className="muted">{r.code}</small>
                          <h4>{r.name}</h4>
                          <Progress percent={r.progress} size="small" status={r.overdue ? "exception" : undefined}
          format={(v) => `${v}%`} />
                          <div className="kanban-card__meta">
                            <span>{r.assignee_name || "Chưa phân công"}</span>
                            <DueLabel row={r} />
                          </div>
                        </button>
                      ))
                    )}
                  </section>
                );
              })}
            </div>
          ) : (
            <div className="panel">
              <EmptyState filtered={filtered} title={filtered ? "Không tìm thấy dự án phù hợp." : "Chưa có dự án nào."} />
            </div>
          )}
          {query.data?.totalElements > 100 && (
            <Alert
              type="info"
              showIcon
              message="Bảng tiến độ hiển thị tối đa 100 dự án. Dùng bộ lọc hoặc chuyển sang Danh sách để xem tiếp."
            />
          )}
        </QueryState>
      ) : (
        <DataTable
          query={query}
          columns={columns}
          page={page}
          size={size}
          onPageChange={setPage}
          renderCard={card}
          tableProps={{ onChange: onTableChange, showSorterTooltip: { title: "Bấm để sắp xếp" } }}
          empty={
            filtered
              ? {
                  filtered: true,
                  title: "Không tìm thấy dự án phù hợp.",
                  action: <Button onClick={() => setFilters(Object.fromEntries(FILTER_KEYS.map((k) => [k, undefined])))}>Đặt lại bộ lọc</Button>,
                }
              : {
                  title: "Chưa có dự án nào.",
                  action: canCreate && (
                    <Button type="primary" icon={<PlusOutlined />} onClick={() => setEdit({})}>
                      Tạo dự án
                    </Button>
                  ),
                }
          }
        />
      )}
      {edit && <ProjectEditor project={edit} onClose={() => setEdit(null)} />}
    </>
  );
}
