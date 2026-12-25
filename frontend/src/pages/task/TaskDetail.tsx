import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { Alert, Button, Card, Descriptions, Form, Input, InputNumber, List, Progress, Select, Slider, Tabs, Timeline, Upload } from "antd";
import { ArrowLeftOutlined, DownloadOutlined, EditOutlined, RedoOutlined, SwapOutlined, UploadOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { downloadFile, save, upload } from "../../api/client";
import { useAction, useData } from "../../hooks";
import { taskEvents, taskStatusFor, taskStatuses } from "../../constants/labels";
import { notify } from "../../services/notify";
import { date } from "../../utils/format";
import { DueLabel, EmptyState, Editor, PageHeader, QueryState, StatusBadge, TaskStatusBadge } from "../../components/common";

const MAX_FILE = 10 * 1024 * 1024;

const fileSize = (n: number) => (n >= 1048576 ? `${(n / 1048576).toFixed(1)} MB` : `${Math.max(1, Math.round(n / 1024))} KB`);

/** Thanh trượt + ô số; trạng thái hiển thị tương ứng theo quy tắc 0 / 1–99 / 100. */
function ProgressField({ value = 0, onChange }: { value?: number; onChange?: (v: number) => void }) {
  return (
    <div className="progress-field">
      <Slider min={0} max={100} value={value} onChange={onChange} style={{ flex: 1 }} />
      <InputNumber min={0} max={100} precision={0} value={value} onChange={(v) => onChange?.(v ?? 0)} addonAfter="%" />
    </div>
  );
}

function Events({ items }: { items: Row[] }) {
  if (!items.length) return <EmptyState compact title="Chưa có hoạt động" />;
  const text = (e: Row) => {
    switch (e.action) {
      case "CREATED":
        return <>tạo và giao việc cho <strong>{e.new_assignee_name}</strong></>;
      case "REASSIGNED":
        return (
          <>
            giao lại từ <strong>{e.old_assignee_name}</strong> sang <strong>{e.new_assignee_name}</strong>
          </>
        );
      case "PROGRESS_UPDATED":
        return (
          <>
            cập nhật tiến độ <strong>{e.old_progress}%</strong> → <strong>{e.new_progress}%</strong> (
            {taskStatuses[e.old_status]} → {taskStatuses[e.new_status]})
          </>
        );
      case "REOPENED":
        return (
          <>
            mở lại đầu việc, tiến độ <strong>{e.old_progress}%</strong> → <strong>{e.new_progress}%</strong>
          </>
        );
      case "COMMENTED":
        return <>thêm bình luận</>;
      case "ATTACHED":
        return <>thêm tệp đính kèm <strong>{e.note}</strong></>;
      default:
        return taskEvents[e.action] || e.action;
    }
  };
  return (
    <Timeline
      items={items.map((e) => ({
        color: e.action === "REOPENED" ? "orange" : e.action === "CREATED" ? "green" : "blue",
        children: (
          <div>
            <div>
              <strong>{e.actor_name}</strong> {text(e)}
            </div>
            {e.note && !["COMMENTED", "ATTACHED", "CREATED"].includes(e.action) && <p className="prewrap muted">{e.note}</p>}
            <small className="muted">{date(e.created_at, true)}</small>
          </div>
        ),
      }))}
    />
  );
}

export function TaskDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const query = useData(`/tasks/${id}`);
  const { busy, run } = useAction();
  const [action, setAction] = useState<string | null>(null);
  const [comment, setComment] = useState("");
  const d: Row = query.data || {};
  const t: Row = d.task || {};
  const assignees = useData(`/projects/${t.project_id}/task-assignees`, undefined, !!(action === "reassign" && t.project_id));

  const beforeUpload = (file: File) => {
    if (file.size > MAX_FILE) {
      notify.error("Tệp vượt quá dung lượng tối đa 10 MB.");
      return Upload.LIST_IGNORE;
    }
    run(() => upload(`/tasks/${id}/attachments`, file), "Đã tải tệp lên.");
    return false;
  };

  const initial: Row = { version: t.version, progress: t.progress ?? 0, content: "" };

  return (
    <>
      <QueryState query={query}>
        <PageHeader
          back={
            <Button type="text" icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)}>
              Quay lại
            </Button>
          }
          title={t.title || "Chi tiết công việc"}
          description={
            <Link to={`/projects/${t.project_id}`}>
              {t.project_code} · {t.project_name}
            </Link>
          }
          extra={
            <>
              {d.can_update && (
                <Button type="primary" icon={<EditOutlined />} onClick={() => setAction("progress")}>
                  Cập nhật tiến độ
                </Button>
              )}
              {d.can_reassign && (
                <Button icon={<SwapOutlined />} onClick={() => setAction("reassign")}>
                  Giao lại
                </Button>
              )}
              {d.can_reopen && (
                <Button icon={<RedoOutlined />} onClick={() => setAction("reopen")}>
                  Mở lại
                </Button>
              )}
            </>
          }
        />
        {["COMPLETED", "CANCELLED"].includes(t.project_status) && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message={t.project_status === "CANCELLED" ? "Dự án đã hủy, đầu việc chỉ để xem." : "Dự án đã hoàn thành, đầu việc chỉ để xem."}
          />
        )}
        <div className="detail-grid task-grid">
          <div className="task-main">
            <Card title="Mô tả">
              <p className="prewrap" style={{ margin: 0 }}>
                {t.description || "Chưa có mô tả"}
              </p>
            </Card>
            <Card>
              <Tabs
                items={[
                  {
                    key: "comments",
                    label: `Bình luận (${d.comments?.length || 0})`,
                    children: (
                      <>
                        {d.can_comment && (
                          <div className="comment-form">
                            <Input.TextArea
                              rows={3}
                              value={comment}
                              maxLength={3000}
                              showCount
                              placeholder="Thêm bình luận..."
                              onChange={(e) => setComment(e.target.value)}
                            />
                            <Button
                              type="primary"
                              loading={busy}
                              disabled={!comment.trim()}
                              onClick={async () => {
                                if (await run(() => save(`/tasks/${id}/comments`, { content: comment }), "Đã thêm bình luận.")) setComment("");
                              }}
                            >
                              Gửi bình luận
                            </Button>
                          </div>
                        )}
                        {d.comments?.length ? (
                          <List
                            dataSource={d.comments}
                            renderItem={(c: Row) => (
                              <List.Item>
                                <div style={{ minWidth: 0 }}>
                                  <strong>{c.author_name}</strong> <small className="muted">{date(c.created_at, true)}</small>
                                  <p className="prewrap" style={{ margin: "4px 0 0" }}>
                                    {c.content}
                                  </p>
                                </div>
                              </List.Item>
                            )}
                          />
                        ) : (
                          <EmptyState compact title="Chưa có bình luận" />
                        )}
                      </>
                    ),
                  },
                  { key: "events", label: "Lịch sử hoạt động", children: <Events items={d.events || []} /> },
                ]}
              />
            </Card>
          </div>
          <div className="task-side">
            <Card title="Thông tin">
              <div className="task-progress">
                <Progress type="circle" size={110} percent={t.progress || 0} format={(n) => `${n}%`} />
                <TaskStatusBadge value={t.status} />
              </div>
              <Descriptions
                column={1}
                size="small"
                items={[
                  { key: "assignee", label: "Người phụ trách", children: t.assignee_name },
                  { key: "by", label: "Người giao", children: t.assigned_by_name },
                  { key: "at", label: "Ngày giao", children: date(t.assigned_at, true) },
                  {
                    key: "due",
                    label: "Hạn hoàn thành",
                    children: <DueLabel row={t} />,
                  },
                  { key: "done", label: "Hoàn thành lúc", children: date(t.completed_at, true) },
                  { key: "project", label: "Trạng thái dự án", children: <StatusBadge value={t.project_status} /> },
                ]}
              />
            </Card>
            <Card
              title={`Tệp đính kèm (${d.attachments?.length || 0})`}
              extra={
                d.can_comment && (
                  <Upload showUploadList={false} beforeUpload={beforeUpload} disabled={busy}>
                    <Button icon={<UploadOutlined />} loading={busy}>
                      Tải lên
                    </Button>
                  </Upload>
                )
              }
            >
              {d.attachments?.length ? (
                <List
                  dataSource={d.attachments}
                  renderItem={(f: Row) => (
                    <List.Item
                      actions={[
                        <Button
                          key="dl"
                          type="text"
                          icon={<DownloadOutlined />}
                          aria-label={`Tải ${f.original_name}`}
                          onClick={() => run(() => downloadFile(`/tasks/${id}/attachments/${f.id}`, f.original_name), "Đã tải tệp.")}
                        />,
                      ]}
                    >
                      <List.Item.Meta
                        title={<span className="file-name">{f.original_name}</span>}
                        description={`${fileSize(f.size_bytes)} · ${f.uploaded_by_name} · ${date(f.created_at, true)}`}
                      />
                    </List.Item>
                  )}
                />
              ) : (
                <EmptyState compact title="Chưa có tệp đính kèm" />
              )}
            </Card>
          </div>
        </div>
      </QueryState>

      {action === "progress" && (
        <Editor title="Cập nhật tiến độ" initial={initial} path={`/tasks/${id}/progress`} success="Đã cập nhật tiến độ." onClose={() => setAction(null)} width={520}>
          <Form.Item name="progress" label="Tiến độ" rules={[{ required: true }]}>
            <ProgressField />
          </Form.Item>
          <Form.Item noStyle shouldUpdate>
            {({ getFieldValue }) => (
              <p>
                Trạng thái: <TaskStatusBadge value={taskStatusFor(getFieldValue("progress") ?? 0)} />
              </p>
            )}
          </Form.Item>
          <Alert type="info" showIcon style={{ marginBottom: 16 }} message="0% là Chưa làm, 1–99% là Đang thực hiện, 100% là Hoàn thành." />
          <Form.Item name="content" label="Ghi chú" rules={[{ max: 2000 }]}>
            <Input.TextArea rows={3} maxLength={2000} showCount />
          </Form.Item>
        </Editor>
      )}
      {action === "reassign" && (
        <Editor title="Giao lại đầu việc" initial={{ version: t.version }} path={`/tasks/${id}/reassign`} success="Đã giao lại đầu việc." onClose={() => setAction(null)} width={520}>
          <Form.Item name="assignee_id" label="Nhân viên mới" rules={[{ required: true, message: "Chọn nhân viên" }]}>
            <Select
              showSearch
              optionFilterProp="label"
              loading={assignees.isPending}
              options={(assignees.data || [])
                .filter((u: Row) => u.id !== t.assignee_id)
                .map((u: Row) => ({ value: u.id, label: u.full_name }))}
            />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú bàn giao" rules={[{ max: 2000 }]}>
            <Input.TextArea rows={3} maxLength={2000} showCount />
          </Form.Item>
        </Editor>
      )}
      {action === "reopen" && (
        <Editor title="Mở lại đầu việc" initial={{ version: t.version }} path={`/tasks/${id}/reopen`} success="Đã mở lại đầu việc." onClose={() => setAction(null)} width={520}>
          <Alert type="warning" showIcon style={{ marginBottom: 16 }} message="Đầu việc quay về 99% (Đang thực hiện) và tiến độ dự án được tính lại." />
          <Form.Item name="content" label="Lý do mở lại" rules={[{ required: true, whitespace: true }, { max: 2000 }]}>
            <Input.TextArea rows={3} maxLength={2000} showCount />
          </Form.Item>
        </Editor>
      )}
    </>
  );
}
