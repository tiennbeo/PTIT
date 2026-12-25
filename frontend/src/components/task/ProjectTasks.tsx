import { useState } from "react";
import { Link } from "react-router-dom";
import { Button, Card, DatePicker, Form, Input, Progress, Select } from "antd";
import { PlusOutlined } from "@ant-design/icons";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { useData, useViewport } from "../../hooks";
import { pageSizes } from "../../theme/tokens";
import { DataTable, DueLabel, Editor, QueryState, TaskStatusBadge } from "../common";

/** Form Giao việc: chỉ liệt kê nhân viên đang hoạt động trong Nhóm (backend kiểm tra lại). */
function TaskEditor({ project, onClose }: { project: Row; onClose: () => void }) {
  const assignees = useData(`/projects/${project.id}/task-assignees`);
  return (
    <Editor
      title="Giao việc"
      initial={{ title: "", description: "", assignee_id: undefined, due_date: undefined }}
      path={`/projects/${project.id}/tasks`}
      success="Đã giao việc thành công."
      onClose={onClose}
      transform={(v) => ({ ...v, due_date: v.due_date ? v.due_date.format("YYYY-MM-DD") : null })}
    >
      <Form.Item name="title" label="Tiêu đề" rules={[{ required: true, whitespace: true }, { max: 200 }]}>
        <Input placeholder="Ví dụ: Thiết kế giao diện trang chủ" maxLength={200} />
      </Form.Item>
      <Form.Item name="description" label="Mô tả" rules={[{ max: 5000 }]}>
        <Input.TextArea rows={4} showCount maxLength={5000} />
      </Form.Item>
      <Form.Item name="assignee_id" label="Nhân viên thực hiện" rules={[{ required: true, message: "Chọn nhân viên" }]}>
        <Select
          showSearch
          optionFilterProp="label"
          loading={assignees.isPending}
          placeholder="Chọn nhân viên trong Nhóm"
          notFoundContent="Nhóm chưa có nhân viên đang hoạt động"
          options={(assignees.data || []).map((u: Row) => ({ value: u.id, label: u.full_name }))}
        />
      </Form.Item>
      <Form.Item name="due_date" label="Hạn hoàn thành">
        <DatePicker
          format="DD/MM/YYYY"
          style={{ width: "100%" }}
          disabledDate={(d) => d.isBefore(dayjs(), "day")}
        />
      </Form.Item>
    </Editor>
  );
}

/** Mục "Công việc" trong chi tiết dự án: checklist, số việc hoàn thành và thanh tiến độ chỉ đọc. */
export function ProjectTasks({ project }: { project: Row }) {
  const { viewport } = useViewport();
  const [paging, setPaging] = useState<{ page: number; size: number }>({ page: 0, size: pageSizes[viewport] });
  const query = useData(`/projects/${project.id}/tasks`, paging, true, { keepPrevious: true });
  const [adding, setAdding] = useState(false);
  const data: Row = query.data || {};
  const total = data.total || 0;

  const columns = [
    {
      title: "Công việc",
      dataIndex: "title",
      render: (v: string, r: Row) => (
        <Link to={`/tasks/${r.id}`}>
          <strong>{v}</strong>
        </Link>
      ),
    },
    { title: "Người phụ trách", dataIndex: "assignee_name" },
    {
      title: "Hạn",
      dataIndex: "due_date",
      render: (_: string, r: Row) => <DueLabel row={r} />,
    },
    { title: "Trạng thái", dataIndex: "status", render: (v: string) => <TaskStatusBadge value={v} /> },
    {
      title: "Tiến độ",
      dataIndex: "progress",
      render: (v: number) => <Progress className="progress-cell" percent={v} size="small" format={(n) => `${n}%`} />,
    },
  ];

  const card = (r: Row) => (
    <Link to={`/tasks/${r.id}`} className="data-card__link">
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.title}</span>
          <span className="data-card__sub">{r.assignee_name}</span>
        </div>
        <TaskStatusBadge value={r.status} />
      </div>
      <Progress percent={r.progress} size="small" format={(n) => `${n}%`} />
    </Link>
  );

  return (
    <>
      <Card
        title="Công việc"
        extra={
          data.can_assign && (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => setAdding(true)}>
              Giao việc
            </Button>
          )
        }
      >
        <QueryState query={query}>
          <div className="task-summary">
            <span>
              <strong>
                {data.done || 0}/{total}
              </strong>{" "}
              việc hoàn thành
            </span>
            <Progress
              percent={project.progress || 0}
              aria-label={`Tiến độ dự án ${project.progress || 0}%`}
              format={(n) => `${n}%`}
            />
          </div>
          {total === 0 && (
            <p className="muted">
              Dự án chưa có đầu việc nên đang giữ tiến độ đã lưu. Khi có đầu việc đầu tiên, tiến độ được tính theo số việc
              hoàn thành.
            </p>
          )}
          <DataTable
            rowKey="id"
            query={query}
            page={paging.page}
            size={paging.size}
            onPageChange={(page, size) => setPaging({ page, size })}
            columns={columns}
            renderCard={card}
            empty={{ title: "Dự án chưa có đầu việc nào." }}
          />
        </QueryState>
      </Card>
      {adding && <TaskEditor project={project} onClose={() => setAdding(false)} />}
    </>
  );
}
