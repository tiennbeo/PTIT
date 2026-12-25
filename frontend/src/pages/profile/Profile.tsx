import { useEffect, useRef } from "react";
import { useLocation } from "react-router-dom";
import { Avatar, Button, Card, Descriptions, Form, Input } from "antd";
import type { InputRef } from "antd";
import { save } from "../../api/client";
import { useAuth } from "../../contexts/AuthContext";
import { useAction } from "../../hooks";
import { initials } from "../../utils/format";
import { PageHeader, RoleBadge } from "../../components/common";

export function Profile() {
  const { user, logout } = useAuth();
  const { busy, run } = useAction();
  const [form] = Form.useForm();
  const location = useLocation();
  const passwordRef = useRef<HTMLDivElement>(null);
  const firstInput = useRef<InputRef>(null);

  // Từ menu tài khoản "Đổi mật khẩu" (/profile#password): cuộn tới và focus ô đầu tiên.
  useEffect(() => {
    if (location.hash === "#password") {
      passwordRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
      firstInput.current?.focus({ preventScroll: true });
    }
  }, [location.hash]);

  return (
    <>
      <PageHeader title="Hồ sơ cá nhân" description="Thông tin tài khoản và bảo mật đăng nhập." />
      <div className="two-col">
        <Card title="Thông tin tài khoản">
          <div className="profile-head">
            <Avatar size={56} className="pims-avatar">
              {initials(user?.full_name)}
            </Avatar>
            <div className="cell-stack">
              <strong style={{ fontSize: 16 }}>{user?.full_name}</strong>
              <small>@{user?.username}</small>
            </div>
          </div>
          <Descriptions
            column={1}
            size="small"
            items={[
              { key: "role", label: "Vai trò", children: <RoleBadge role={user!.role} /> },
              { key: "email", label: "Email", children: user?.email },
              { key: "username", label: "Tên đăng nhập", children: user?.username },
            ]}
          />
        </Card>
        <div id="password" ref={passwordRef}>
          <Card title="Đổi mật khẩu">
            <Form
              form={form}
              layout="vertical"
              onFinish={async (v) => {
                if (await run(() => save("/auth/password", v), "Đã đổi mật khẩu. Vui lòng đăng nhập lại.")) await logout();
              }}
            >
              <Form.Item name="oldPassword" label="Mật khẩu hiện tại" rules={[{ required: true }]}>
                <Input.Password ref={firstInput} autoComplete="current-password" />
              </Form.Item>
              <Form.Item name="newPassword" label="Mật khẩu mới" rules={[{ required: true }, { min: 8, max: 72 }]}>
                <Input.Password autoComplete="new-password" />
              </Form.Item>
              <Form.Item
                name="confirm"
                label="Xác nhận mật khẩu mới"
                dependencies={["newPassword"]}
                rules={[
                  { required: true },
                  ({ getFieldValue }) => ({
                    validator: (_, v) =>
                      v === getFieldValue("newPassword")
                        ? Promise.resolve()
                        : Promise.reject(new Error("Mật khẩu xác nhận không khớp")),
                  }),
                ]}
              >
                <Input.Password autoComplete="new-password" />
              </Form.Item>
              <Button type="primary" htmlType="submit" loading={busy}>
                Đổi mật khẩu
              </Button>
            </Form>
          </Card>
        </div>
      </div>
    </>
  );
}
