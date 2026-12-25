import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Alert, Button, Card, Checkbox, Descriptions, Form, Input, Progress, Select, Tabs } from "antd";
import { ArrowLeftOutlined, DeleteOutlined, EditOutlined, StopOutlined, UserSwitchOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData } from "../../hooks";
import { priorities, priorityTones } from "../../constants/labels";
import { date } from "../../utils/format";
import { ActionMenu, Badge, DueLabel, Editor, PageHeader, QueryState, StatusBadge } from "../../components/common";
import type { ActionItem } from "../../components/common";
import { AssignmentHistory, ProgressHistory, ProjectEditor } from "../../components/project";
import { ProjectTasks } from "../../components/task/ProjectTasks";

export function ProjectDetail() {
  const { id } = useParams();
  const query = useData(`/projects/${id}`);
  const org = useData("/options");
  const checklist = useData(`/projects/${id}/tasks`, { page: 0, size: 100 });
  const { user, can } = useAuth();
  const [action, setAction] = useState<string | null>(null);
  const navigate = useNavigate();
  const p: Row = query.data?.project || {};
  const editable = can("PROJECT_CREATE_DEPT") || can("PROJECT_CREATE_TEAM");
  const opened = !["COMPLETED", "CANCELLED"].includes(p.status);
  const own = p.assignee_id === user?.id;
  const actionPath: Row = {
    assign: `/projects/${id}/assign`,
    review: `/projects/${id}/review`,
    request: `/projects/${id}/delete-requests`,
    cancel: `/projects/${id}/cancel`,
  };
  const titles: Row = {
    assign:
      user?.role === "LEADER" ? "Giao dự án cho Nhóm" : "Phân công nhân viên",
    review: "Kiểm tra hoàn thành",
    request: "Gửi yêu cầu xóa dự án",
    cancel: "Hủy dự án",
  };
  /** Nội dung toast khi backend xác nhận thao tác thành công. */
  const successes: Row = {
    assign:
      user?.role === "LEADER"
        ? "Đã giao dự án cho Nhóm."
        : "Phân công nhân viên thành công.",
    review: "Đã lưu kết quả kiểm tra hoàn thành.",
    request: "Đã gửi yêu cầu xóa dự án, chờ Trưởng nhóm phê duyệt.",
    cancel: "Đã hủy dự án.",
  };
  const initial: Row = {
    version: p.version,
    team_id: p.team_id,
    assignee_id: p.assignee_id,
    accepted: true,
    reopen_task_ids: [],
  };
  const secondary: ActionItem[] = [
    {
      key: "cancel",
      label: "Hủy dự án",
      icon: <StopOutlined />,
      danger: true,
      hidden: !(opened && editable),
      onClick: () => setAction("cancel"),
    },
    {
      key: "request",
      label: "Gửi yêu cầu xóa",
      icon: <DeleteOutlined />,
      danger: true,
      hidden: !(own && can("DELETE_REQUEST")),
      onClick: () => setAction("request"),
    },
  ];
  return (
    <>
      <QueryState query={query}>
        <PageHeader
          back={
            <Button type="text" icon={<ArrowLeftOutlined />} onClick={() => navigate("/projects")}>
              Danh sách dự án
            </Button>
          }
          title={p.name || "Chi tiết dự án"}
          description={
            <>
              {p.code} · {p.customer_name}
            </>
          }
          extra={
            <>
              {editable && p.status !== "CANCELLED" && (
                <Button icon={<EditOutlined />} onClick={() => setAction("edit")}>
                  Sửa thông tin
                </Button>
              )}
              {opened && (can("PROJECT_ASSIGN") || can("PROJECT_CREATE_DEPT")) && (
                <Button type="primary" icon={<UserSwitchOutlined />} onClick={() => setAction("assign")}>
                  {user?.role === "LEADER" ? "Giao Nhóm" : "Phân công"}
                </Button>
              )}
              <ActionMenu items={secondary} label="Thao tác khác với dự án" />
            </>
          }
        />
        <div className="detail-grid">
          <Card title="Thông tin dự án">
            <Descriptions
              column={{ xs: 1, sm: 2 }}
              size="small"
              items={[
                { key: "status", label: "Trạng thái", children: <StatusBadge value={p.status} /> },
                {
                  key: "priority",
                  label: "Ưu tiên",
                  children: <Badge tone={priorityTones[p.priority]}>{priorities[p.priority]}</Badge>,
                },
                { key: "dept", label: "Phòng", children: p.department_name },
                { key: "team", label: "Nhóm", children: p.team_name || "Chưa giao Nhóm" },
                { key: "assignee", label: "Người phụ trách", children: p.assignee_name || "Chưa phân công" },
                { key: "customer", label: "Khách hàng", children: p.customer_name },
                { key: "start", label: "Ngày bắt đầu", children: date(p.start_date) },
                {
                  key: "due",
                  label: "Hạn hoàn thành",
                  children: <DueLabel row={p} />,
                },
                { key: "description", label: "Mô tả", children: <span className="prewrap">{p.description || "Chưa có mô tả"}</span>, span: 2 },
              ]}
            />
          </Card>
          <Card title="Tiến độ thực hiện">
            <div className="progress-panel">
              <Progress type="circle" percent={p.progress || 0} size={140} status={p.overdue ? "exception" : undefined} format={(v) => `${v}%`} />
              <StatusBadge value={p.status} />
              <small className="muted">Tiến độ được tính tự động từ các đầu việc.</small>
              {can("PROJECT_REVIEW") && p.status === "PENDING_REVIEW" && (
                <Button type="primary" onClick={() => setAction("review")}>
                  Kiểm tra & xác nhận
                </Button>
              )}
            </div>
          </Card>
        </div>
        <ProjectTasks project={p} />
        <Card>
          <Tabs
            items={[
              {
                key: "history",
                label: "Lịch sử tiến độ",
                children: <ProgressHistory projectId={p.id} />,
              },
              {
                key: "assignments",
                label: "Lịch sử phân công",
                children: <AssignmentHistory projectId={p.id} />,
              },
            ]}
          />
        </Card>
      </QueryState>
      {action === "edit" && <ProjectEditor project={p} onClose={() => setAction(null)} />}
      {action && action !== "edit" && (
        <Editor
          title={titles[action]}
          initial={initial}
          path={actionPath[action]}
          success={successes[action]}
          onClose={() => setAction(null)}
          width={560}
        >
          {action === "assign" && (
            <>
              {user?.role === "LEADER" ? (
                <Form.Item
                  name="team_id"
                  label="Nhóm phụ trách"
                  rules={[{ required: true }]}
                >
                  <Select
                    options={org.data?.teams
                      .filter((t: Row) => t.active)
                      .map((t: Row) => ({ value: t.id, label: t.name }))}
                  />
                </Form.Item>
              ) : (
                <Form.Item
                  name="assignee_id"
                  label="Nhân viên phụ trách"
                  rules={[{ required: true }]}
                >
                  <Select
                    options={org.data?.users
                      .filter(
                        (u: Row) =>
                          u.team_id === p.team_id &&
                          u.role === "EMPLOYEE" &&
                          u.active,
                      )
                      .map((u: Row) => ({ value: u.id, label: u.full_name }))}
                  />
                </Form.Item>
              )}
              <Form.Item name="note" label="Ghi chú" rules={[{ max: 2000 }]}>
                <Input.TextArea rows={3} />
              </Form.Item>
            </>
          )}
          {action === "review" && (
            <>
              <Form.Item name="accepted" label="Kết quả kiểm tra">
                <Select
                  options={[
                    { value: true, label: "Xác nhận hoàn thành" },
                    { value: false, label: "Trả lại để tiếp tục xử lý" },
                  ]}
                />
              </Form.Item>
              <Form.Item noStyle shouldUpdate>
                {({ getFieldValue }) =>
                  !getFieldValue("accepted") && (
                    <Form.Item
                      name="reopen_task_ids"
                      label="Đầu việc cần mở lại"
                      extra="Hệ thống tự tính lại tiến độ dự án sau khi mở lại."
                      rules={[{ required: true, type: "array", min: 1, message: "Chọn ít nhất một đầu việc" }]}
                    >
                      <Checkbox.Group className="review-tasks">
                        {(checklist.data?.items || [])
                          .filter((t: Row) => t.status === "DONE")
                          .map((t: Row) => (
                            <Checkbox key={t.id} value={t.id}>
                              {t.title} · {t.assignee_name}
                            </Checkbox>
                          ))}
                      </Checkbox.Group>
                    </Form.Item>
                  )
                }
              </Form.Item>
            </>
          )}
          {["review", "cancel"].includes(action) && (
            <Form.Item
              name="content"
              label={
                action === "cancel"
                  ? "Lý do hủy"
                  : "Nội dung cập nhật / ý kiến kiểm tra"
              }
              rules={[{ required: true }, { max: 3000 }]}
            >
              <Input.TextArea rows={4} showCount maxLength={3000} />
            </Form.Item>
          )}
          {action === "request" && (
            <>
              <Alert
                type="warning"
                showIcon
                message="Dự án tiếp tục hoạt động trong khi chờ duyệt. Khi Trưởng nhóm chấp thuận, dự án sẽ được xóa mềm."
                style={{ marginBottom: 16 }}
              />
              <Form.Item
                name="reason"
                label="Lý do đề nghị xóa"
                rules={[{ required: true }, { max: 2000 }]}
              >
                <Input.TextArea rows={4} maxLength={2000} />
              </Form.Item>
            </>
          )}
        </Editor>
      )}
    </>
  );
}
