import { useRef, useState } from "react";
import { Navigate } from "react-router-dom";
import axios from "axios";
import { Button, ConfigProvider, Form, Input } from "antd";
import { useAuth } from "../../contexts/AuthContext";
import { errorMessage, safeServerMessage } from "../../api/errors";
import { notify } from "../../services/notify";
import { useLoading } from "../../hooks";
import { homePath } from "../../utils/home";
import logo from "../../assets/images/logo-320.png";
import { colors, font } from "../../theme/tokens";
import "./Login.css";

/** Token Ant Design riêng cho trang đăng nhập (không ảnh hưởng trang khác). */
const loginTheme = {
  token: {
    colorPrimary: colors.royal,
    colorBorder: "#B8C8E0",
    colorText: colors.text,
    colorTextPlaceholder: "#8A9AB2",
    borderRadius: 12,
    borderRadiusLG: 12,
    controlHeightLG: 52,
    fontSizeLG: 15,
    fontFamily: font.family,
  },
  components: {
    Input: {
      hoverBorderColor: "#7FA0E0",
      activeBorderColor: colors.royal,
      activeShadow: "0 0 0 4px rgba(0, 71, 255, 0.12)",
      paddingInlineLG: 16,
    },
    Form: {
      labelColor: colors.text,
      labelFontSize: 14,
      verticalLabelPadding: "0 0 6px",
      itemMarginBottom: 20,
    },
  },
};

/**
 * Nội dung toast khi đăng nhập thất bại.
 * 401 ở API đăng nhập = sai thông tin hoặc tài khoản bị khóa (backend cố ý gộp hai trường hợp
 * để không lộ tài khoản nào tồn tại). Các lỗi khác (mạng, timeout, 5xx...) dùng thông báo chung.
 */
function loginErrorMessage(error: unknown) {
  if (axios.isAxiosError(error) && error.response?.status === 401)
    return (
      safeServerMessage(error.response.data) ??
      "Tên đăng nhập hoặc mật khẩu không chính xác."
    );
  return errorMessage(error);
}

export function Login() {
  const { user, login, can } = useAuth();
  const [busy, setBusy] = useState(false);
  // Ref chặn gửi lặp ngay lập tức (vd nhấn Enter liên tục) trước khi state kịp cập nhật.
  const submitting = useRef(false);
  const loading = useLoading();
  if (user) return <Navigate to={homePath(can)} replace />;
  return (
    <ConfigProvider theme={loginTheme}>
      <main className="login-page">
        <section className="login-panel" aria-labelledby="login-title">
          <div className="login-card">
            <header className="login-brand">
              <img
                className="login-logo"
                src={logo}
                alt="Logo TBNV"
                width={150}
                height={150}
              />
              <p className="login-name">PIMs</p>
              <p className="login-fullname">
                <span>Project Information</span>
                <span>Management System</span>
              </p>
              <span className="login-accent" aria-hidden="true" />
            </header>

            <h1 id="login-title" className="login-title">
              Đăng nhập hệ thống
            </h1>
            <p className="login-subtitle">
              Sử dụng tài khoản được quản trị viên cung cấp.
            </p>

            <Form
              layout="vertical"
              requiredMark={false}
              size="large"
              onFinish={async (v) => {
                // onFinish chỉ chạy khi dữ liệu đã hợp lệ, nên lớp phủ chỉ hiện lúc thật sự gửi request.
                if (submitting.current) return;
                submitting.current = true;
                setBusy(true);
                try {
                  await loading.run(
                    () => login(v.username, v.password),
                    "Đang xác thực tài khoản...",
                  );
                  notify.dismiss("login-error");
                  notify.dismiss("session-expired");
                  notify.success("Đăng nhập thành công.");
                } catch (e) {
                  // id cố định: bấm đăng nhập sai nhiều lần chỉ làm mới một toast.
                  notify.error(loginErrorMessage(e), {
                    title: "Đăng nhập thất bại",
                    id: "login-error",
                  });
                } finally {
                  submitting.current = false;
                  setBusy(false);
                }
              }}
            >
              <Form.Item
                name="username"
                label="Tên đăng nhập"
                rules={[{ required: true, message: "Nhập tên đăng nhập" }]}
              >
                <Input autoComplete="username" autoFocus spellCheck={false} />
              </Form.Item>
              <Form.Item
                name="password"
                label="Mật khẩu"
                rules={[{ required: true, message: "Nhập mật khẩu" }]}
              >
                <Input.Password autoComplete="current-password" />
              </Form.Item>
              <Button
                className="login-submit"
                htmlType="submit"
                type="primary"
                block
                loading={busy}
                disabled={busy}
              >
                Đăng nhập
              </Button>
            </Form>
          </div>
        </section>

        <section className="login-hero" aria-label="Khẩu hiệu">
          <p className="login-slogan">
            <span className="login-slogan-1">Kết nối dữ liệu.</span>
            <span className="login-slogan-2">Kiến tạo thành công.</span>
          </p>
          <span className="login-slogan-line" aria-hidden="true" />
        </section>
      </main>
    </ConfigProvider>
  );
}
