import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Alert, Button, Card, DatePicker, Switch, Tag, TimePicker } from "antd";
import { PlayCircleOutlined } from "@ant-design/icons";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { get, save } from "../../api/client";
import { useAction } from "../../hooks";
import { date } from "../../utils/format";
import { Badge, PageHeader, QueryState } from "../../components/common";
import { RunStatus } from "./jobUtils";

type Draft = { enabled: boolean; run_time: string; overdue_from_date: string };

/**
 * ADMIN: quản lý job theo lịch. Lịch lưu trong PostgreSQL nên đổi giờ, tạm dừng hoặc bật lại có hiệu lực ngay
 * (không cần restart) và "Lần chạy tiếp theo" phản ánh đúng lịch đang được thực thi.
 */
export function Jobs() {
  const query = useQuery({
    queryKey: ["/jobs"],
    queryFn: () => get("/jobs"),
    // Đang có lượt chạy: làm mới nhanh để thấy kết quả; ngược lại làm mới chậm để lần chạy tiếp theo luôn đúng.
    refetchInterval: (q) => ((q.state.data as Row[] | undefined)?.some((j) => j.running) ? 4000 : 30000),
  });
  const { run, busy } = useAction();
  const jobs: Row[] = query.data || [];
  const [drafts, setDrafts] = useState<Record<number, Draft>>({});
  const [acting, setActing] = useState<string | null>(null);

  // Chỉ đặt lại bản nháp khi cấu hình trên server đổi (không phải mỗi lần làm mới định kỳ), để không mất chỉnh sửa đang nhập.
  const serverConfig = JSON.stringify(jobs.map((j) => [j.id, j.enabled, j.run_time, j.overdue_from_date]));
  useEffect(() => {
    setDrafts(Object.fromEntries(jobs.map((j) => [j.id, { enabled: j.enabled, run_time: j.run_time, overdue_from_date: j.overdue_from_date }])));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [serverConfig]);

  const patch = (id: number, v: Partial<Draft>) => setDrafts((d) => ({ ...d, [id]: { ...d[id], ...v } }));

  return (
    <>
      <PageHeader
        title="Quản lý job"
        description="Job theo lịch của hệ thống. Email và Zalo trong job nhắc hạn chỉ ghi nhật ký mô phỏng."
        extra={
          <Link to="/job-runs">
            <Button>Lịch sử chạy job</Button>
          </Link>
        }
      />
      <QueryState query={query}>
        {jobs.length === 0 && <Alert type="info" showIcon message="Chưa có job nào được cấu hình." />}
        <div className="job-list">
          {jobs.map((j) => {
            const d = drafts[j.id] || { enabled: j.enabled, run_time: j.run_time, overdue_from_date: j.overdue_from_date };
            const dirty = d.enabled !== j.enabled || d.run_time !== j.run_time || d.overdue_from_date !== j.overdue_from_date;
            return (
              <Card key={j.id} size="small" className="job-card">
                <div className="job-card__head">
                  <div className="job-card__text">
                    <strong>{j.name}</strong>
                    <p className="muted" style={{ margin: "2px 0 0" }}>
                      {j.description}
                    </p>
                  </div>
                  <span>{j.running ? <Badge tone="blue">Đang chạy</Badge> : j.enabled ? <Badge tone="green">Đang bật</Badge> : <Badge tone="gray">Đã tạm dừng</Badge>}</span>
                </div>
                <div className="job-card__stats">
                  <div className="job-card__stat">
                    <span className="muted">Đã bắt đầu</span>
                    <strong>{j.started_count}</strong>
                  </div>
                  <div className="job-card__stat">
                    <span className="muted">Thành công</span>
                    <strong>{j.success_count}</strong>
                  </div>
                  <div className="job-card__stat">
                    <span className="muted">Một phần</span>
                    <strong>{j.partial_count}</strong>
                  </div>
                  <div className="job-card__stat">
                    <span className="muted">Lỗi</span>
                    <strong>{j.failed_count}</strong>
                  </div>
                </div>
                <dl className="job-card__meta">
                  <dt>Mã job</dt>
                  <dd>{j.code}</dd>
                  <dt>Class thực thi</dt>
                  <dd>{j.handler_class ? <Tag>{j.handler_class}</Tag> : <span className="danger">Chưa đăng ký handler</span>}</dd>
                  <dt>Lịch</dt>
                  <dd>{j.schedule_text}</dd>
                  <dt>Lần chạy gần nhất</dt>
                  <dd>
                    {j.last_run_at ? (
                      <>
                        {date(j.last_run_at, true)} <RunStatus status={j.last_status} />
                      </>
                    ) : (
                      "Chưa chạy"
                    )}
                  </dd>
                  <dt>Lần chạy tiếp theo</dt>
                  <dd>{j.paused ? "Đã tạm dừng" : j.next_run_at ? date(j.next_run_at, true) : "Đang tính lịch..."}</dd>
                </dl>
                <div className="job-card__form">
                  <label className="job-card__field">
                    <span className="muted">Bật job</span>
                    <Switch checked={d.enabled} checkedChildren="Bật" unCheckedChildren="Tạm dừng" onChange={(v) => patch(j.id, { enabled: v })} aria-label={`Bật job ${j.name}`} />
                  </label>
                  <label className="job-card__field">
                    <span className="muted">Giờ chạy hằng ngày</span>
                    <TimePicker
                      format="HH:mm"
                      allowClear={false}
                      needConfirm={false}
                      inputReadOnly
                      value={dayjs(d.run_time, "HH:mm")}
                      onChange={(v) => v && patch(j.id, { run_time: v.format("HH:mm") })}
                      aria-label="Giờ chạy hằng ngày"
                    />
                  </label>
                  <label className="job-card__field">
                    <span className="muted">Cảnh báo quá hạn cho hạn từ ngày</span>
                    <DatePicker
                      format="DD/MM/YYYY"
                      allowClear={false}
                      inputReadOnly
                      value={dayjs(d.overdue_from_date)}
                      onChange={(v) => v && patch(j.id, { overdue_from_date: v.format("YYYY-MM-DD") })}
                      aria-label="Ngày bắt đầu cảnh báo quá hạn"
                    />
                  </label>
                </div>
                <small className="muted">Không gửi hàng loạt cho dự án/đầu việc đã quá hạn trước ngày này (dữ liệu cũ trước khi bật job).</small>
                <div className="job-card__actions">
                  <Button
                    type="primary"
                    disabled={!dirty}
                    loading={busy && acting === `save${j.id}`}
                    onClick={async () => {
                      setActing(`save${j.id}`);
                      await run(() => save(`/jobs/${j.id}`, d, "put"), "Đã lưu lịch job. Có hiệu lực ngay.");
                      setActing(null);
                    }}
                  >
                    Lưu lịch
                  </Button>
                  <Button
                    icon={<PlayCircleOutlined />}
                    disabled={!j.enabled || j.running || !j.registered || dirty}
                    loading={busy && acting === `run${j.id}`}
                    title={!j.enabled ? "Job đang tạm dừng" : j.running ? "Job đang chạy" : dirty ? "Lưu lịch trước khi chạy ngay" : undefined}
                    onClick={async () => {
                      setActing(`run${j.id}`);
                      await run(() => save(`/jobs/${j.id}/run`, {}), "Đã bắt đầu chạy job. Xem kết quả ở Lịch sử chạy job.");
                      setActing(null);
                    }}
                  >
                    Chạy ngay
                  </Button>
                  <Link to={`/job-runs?job=${j.id}`}>
                    <Button>Xem lịch sử</Button>
                  </Link>
                </div>
              </Card>
            );
          })}
        </div>
      </QueryState>
    </>
  );
}
