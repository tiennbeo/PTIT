import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Alert, Button, Card, InputNumber, Select, Switch, Tag } from "antd";
import type { Row } from "../../types";
import { save } from "../../api/client";
import { useAuth } from "../../contexts/AuthContext";
import { useAction, useData } from "../../hooks";
import { date } from "../../utils/format";
import { PageHeader, QueryState } from "../../components/common";

type Draft = { enabled: boolean; recipients: string[]; channels: string[]; lead_days: number | null };

const sameSet = (a: string[], b: string[]) => a.length === b.length && a.every((x) => b.includes(x));
const same = (a: Draft, b: Draft) => a.enabled === b.enabled && a.lead_days === b.lead_days && sameSet(a.recipients, b.recipients) && sameSet(a.channels, b.channels);

/**
 * ADMIN: bật/tắt từng sự kiện, chọn nhóm người nhận và kênh (chuông, Email, Zalo); bật/tắt chung Email và Zalo.
 * Email và Zalo ở chế độ mô phỏng: chỉ ghi nhật ký, chưa gửi thật. Áp dụng cho các lần phát sinh sau khi lưu.
 */
export function NotificationSettings() {
  const query = useData("/notification-rules");
  const { can } = useAuth();
  const { run, busy } = useAction();
  const events: Row[] = query.data?.events || [];
  const groups: Row[] = query.data?.groups || [];
  const channels: Row[] = query.data?.channels || [];
  const external = channels.filter((c) => c.external);
  const [drafts, setDrafts] = useState<Record<string, Draft>>({});
  const [saving, setSaving] = useState<string | null>(null);

  // Đồng bộ bản nháp với dữ liệu server (lần đầu và sau khi lưu).
  useEffect(() => {
    setDrafts(Object.fromEntries(events.map((e) => [e.code, { enabled: e.enabled, recipients: e.recipients, channels: e.channels, lead_days: e.lead_days ?? null }])));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query.data]);

  const label = (code: string) => groups.find((g) => g.code === code)?.label || code;
  const channelLabel = (code: string) => channels.find((c) => c.code === code)?.label || code;
  const channelOn = (code: string) => !!channels.find((c) => c.code === code)?.enabled;
  const patch = (code: string, value: Partial<Draft>) => setDrafts((d) => ({ ...d, [code]: { ...d[code], ...value } }));

  return (
    <>
      <PageHeader
        title="Cấu hình thông báo"
        description="Chọn sự kiện nào gửi thông báo, gửi cho nhóm người nhận nào và qua kênh nào."
        extra={
          can("NOTIFICATION_LOG_VIEW") && (
            <Link to="/notification-deliveries">
              <Button>Xem nhật ký Email/Zalo</Button>
            </Link>
          )
        }
      />
      <Alert
        showIcon
        type="info"
        className="info-banner"
        message="Cách xác định người nhận"
        description={
          <ul className="notification-help">
            <li>
              <strong>Thành viên dự án</strong>: Trưởng nhóm phụ trách, nhân viên phụ trách dự án và nhân viên đang được giao đầu việc trong dự án.
            </li>
            <li>
              <strong>Toàn bộ Nhóm được giao</strong>: mọi tài khoản đang hoạt động của Nhóm, kể cả người chưa tham gia dự án, nếu họ có quyền xem nội dung.
            </li>
            <li>Người vừa thao tác không nhận thông báo của chính mình. Một người khớp nhiều nhóm vẫn chỉ nhận một thông báo cho mỗi sự kiện và kênh.</li>
          </ul>
        }
      />
      <QueryState query={query}>
        <Card size="small" title="Kênh Email và Zalo" className="notification-channels">
          <Alert
            showIcon
            type="warning"
            style={{ marginBottom: 12 }}
            message="Chế độ mô phỏng"
            description="Email và Zalo chỉ ghi nhật ký kiểm tra cấu hình, chưa gửi thật và chưa xác minh khả năng nhận. Chuông thông báo vẫn hoạt động như bình thường."
          />
          <div className="notification-channels__list">
            {external.map((c) => (
              <div key={c.code} className="notification-channel">
                <div className="notification-channel__text">
                  <strong>{c.label}</strong> <Tag color="orange">Mô phỏng</Tag>
                  <p className="muted" style={{ margin: "2px 0 0" }}>
                    {c.description}
                  </p>
                </div>
                <label className="notification-rule__toggle">
                  <Switch
                    checked={c.enabled}
                    checkedChildren="Bật"
                    unCheckedChildren="Tắt"
                    loading={busy}
                    onChange={(v) => run(() => save(`/notification-channels/${c.code}`, { enabled: v }, "put"), `Đã ${v ? "bật" : "tắt"} kênh ${c.label} (mô phỏng).`)}
                    aria-label={`Bật kênh ${c.label}`}
                  />
                </label>
              </div>
            ))}
          </div>
        </Card>
        <div className="notification-rules">
          {events.map((e) => {
            const draft = drafts[e.code] || { enabled: e.enabled, recipients: e.recipients, channels: e.channels, lead_days: e.lead_days ?? null };
            const dirty = !same(draft, { enabled: e.enabled, recipients: e.recipients, channels: e.channels, lead_days: e.lead_days ?? null });
            const noRecipients = draft.enabled && draft.recipients.length === 0;
            const noChannels = draft.enabled && draft.channels.length === 0;
            // Kênh đã chọn cho sự kiện nhưng công tắc chung đang tắt: sẽ không ghi nhật ký.
            const offChannels: string[] = draft.channels.filter((c) => c !== "IN_APP" && !channelOn(c));
            return (
              <Card key={e.code} size="small" className="notification-rule">
                <div className="notification-rule__head">
                  <div className="notification-rule__text">
                    <strong>{e.label}</strong>
                    <p className="muted" style={{ margin: "2px 0 0" }}>
                      {e.description}
                    </p>
                  </div>
                  <label className="notification-rule__toggle">
                    <Switch
                      checked={draft.enabled}
                      checkedChildren="Bật"
                      unCheckedChildren="Tắt"
                      onChange={(v) => patch(e.code, { enabled: v })}
                      aria-label={`Bật thông báo ${e.label}`}
                    />
                  </label>
                </div>
                {e.supports_lead_days && (
                  <div className="notification-rule__field">
                    <span className="notification-rule__label">Nhắc trước hạn (ngày)</span>
                    <InputNumber
                      min={1}
                      max={30}
                      precision={0}
                      disabled={!draft.enabled}
                      value={draft.lead_days ?? undefined}
                      onChange={(v) => patch(e.code, { lead_days: v ?? null })}
                      aria-label={`Số ngày nhắc trước hạn của ${e.label}`}
                      style={{ width: 120 }}
                    />
                    <small className="muted">Nhắc đúng một lần vào ngày còn lại đúng số ngày này, tính theo ngày lịch (Asia/Ho_Chi_Minh).</small>
                  </div>
                )}
                <div className="notification-rule__field">
                  <span className="notification-rule__label">Người nhận</span>
                  <Select
                    className="notification-rule__select"
                    mode="multiple"
                    allowClear
                    disabled={!draft.enabled}
                    status={noRecipients ? "error" : undefined}
                    placeholder="Chọn nhóm người nhận"
                    value={draft.recipients}
                    onChange={(v) => patch(e.code, { recipients: v })}
                    options={(e.allowed as string[]).map((code) => ({ value: code, label: label(code) }))}
                    aria-label={`Người nhận thông báo ${e.label}`}
                  />
                </div>
                <div className="notification-rule__body">
                  <div className="notification-rule__field">
                    <span className="notification-rule__label">Kênh</span>
                    <Select
                      className="notification-rule__select"
                      mode="multiple"
                      allowClear
                      disabled={!draft.enabled}
                      status={noChannels ? "error" : undefined}
                      placeholder="Chọn kênh gửi"
                      value={draft.channels}
                      onChange={(v) => patch(e.code, { channels: v })}
                      options={channels.map((c) => ({
                        value: c.code,
                        label: c.external ? `${c.label} (mô phỏng${c.enabled ? "" : ", đang tắt chung"})` : c.label,
                      }))}
                      aria-label={`Kênh thông báo ${e.label}`}
                    />
                  </div>
                  <Button
                    className="notification-rule__save"
                    type="primary"
                    disabled={!dirty || noRecipients || noChannels || (e.supports_lead_days && !draft.lead_days)}
                    loading={busy && saving === e.code}
                    onClick={async () => {
                      setSaving(e.code);
                      await run(
                        () => save(`/notification-rules/${e.code}`, { enabled: draft.enabled, recipients: draft.recipients, channels: draft.channels, ...(e.supports_lead_days ? { lead_days: draft.lead_days } : {}) }, "put"),
                        `Đã lưu cấu hình "${e.label}".`,
                      );
                      setSaving(null);
                    }}
                  >
                    Lưu
                  </Button>
                </div>
                {noRecipients && <small className="danger">Chọn ít nhất một nhóm người nhận hoặc tắt sự kiện.</small>}
                {noChannels && <small className="danger">Chọn ít nhất một kênh hoặc tắt sự kiện.</small>}
                {draft.enabled && offChannels.length > 0 && (
                  <small className="notification-rule__warn">
                    {offChannels.map(channelLabel).join(", ")} đang tắt chung nên sự kiện này chưa ghi nhật ký cho kênh đó. Bật ở mục "Kênh Email và Zalo" phía trên.
                  </small>
                )}
                {e.updated_at && <small className="muted notification-rule__meta">Cập nhật lần cuối {date(e.updated_at, true)}</small>}
              </Card>
            );
          })}
        </div>
      </QueryState>
    </>
  );
}
