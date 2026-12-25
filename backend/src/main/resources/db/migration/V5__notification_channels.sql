-- Thông báo đa kênh: IN_APP (chuông), EMAIL, ZALO. Email/Zalo ở chế độ mô phỏng (chỉ ghi nhật ký, chưa gửi thật).
-- Liên kết theo ID do service kiểm tra, không dùng FOREIGN KEY (xem V4).

-- Định danh nhận Zalo, riêng với email/số điện thoại liên hệ. Tùy chọn.
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS zalo_id VARCHAR(64);

-- Kênh được chọn cho từng sự kiện. Dữ liệu cũ: mọi sự kiện đang có giữ kênh IN_APP.
CREATE TABLE notification_rule_channels
(
    event_code VARCHAR(40) NOT NULL,
    channel    VARCHAR(20) NOT NULL,
    PRIMARY KEY (event_code, channel),
    CONSTRAINT notification_rule_channels_channel_chk CHECK (channel IN ('IN_APP', 'EMAIL', 'ZALO'))
);
INSERT INTO notification_rule_channels (event_code, channel)
SELECT event_code, 'IN_APP'
FROM notification_rules
ON CONFLICT DO NOTHING;

-- Công tắc chung của kênh ngoài ứng dụng. Mặc định tắt.
CREATE TABLE notification_channel_settings
(
    channel    VARCHAR(20) PRIMARY KEY,
    enabled    BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_by BIGINT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT notification_channel_settings_channel_chk CHECK (channel IN ('EMAIL', 'ZALO'))
);
INSERT INTO notification_channel_settings (channel, enabled)
VALUES ('EMAIL', FALSE),
       ('ZALO', FALSE)
ON CONFLICT DO NOTHING;

-- Nhật ký Email/Zalo. Bản này chỉ có SIMULATED và SKIPPED; không có trạng thái gửi thật.
-- target_masked là địa chỉ/định danh đã che một phần, không lưu địa chỉ đầy đủ.
CREATE TABLE notification_deliveries
(
    id           BIGSERIAL PRIMARY KEY,
    dedup_key    VARCHAR(120) NOT NULL,
    event_code   VARCHAR(40)  NOT NULL,
    channel      VARCHAR(20)  NOT NULL,
    recipient_id BIGINT       NOT NULL,
    project_id   BIGINT,
    task_id      BIGINT,
    target_masked VARCHAR(120),
    title        VARCHAR(200) NOT NULL,
    message      TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    skip_reason  VARCHAR(200),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Một lần phát sinh sự kiện + kênh + người nhận chỉ có một dòng.
    CONSTRAINT notification_deliveries_dedup_uk UNIQUE (dedup_key, channel, recipient_id),
    CONSTRAINT notification_deliveries_channel_chk CHECK (channel IN ('EMAIL', 'ZALO')),
    CONSTRAINT notification_deliveries_status_chk CHECK (status IN ('SIMULATED', 'SKIPPED')),
    CONSTRAINT notification_deliveries_skip_chk CHECK ((status = 'SKIPPED') = (skip_reason IS NOT NULL))
);
CREATE INDEX notification_deliveries_latest_idx ON notification_deliveries (id DESC);
CREATE INDEX notification_deliveries_filter_idx ON notification_deliveries (channel, status, created_at DESC);
CREATE INDEX notification_deliveries_recipient_idx ON notification_deliveries (recipient_id);

-- Quyền xem nhật ký Email/Zalo, cấp cho ADMIN.
INSERT INTO permissions (code, name)
VALUES ('NOTIFICATION_LOG_VIEW', 'Xem nhật ký Email/Zalo')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permissions (role, permission)
VALUES ('ADMIN', 'NOTIFICATION_LOG_VIEW')
ON CONFLICT DO NOTHING;
