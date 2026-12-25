import { Link, useLocation, useNavigate } from "react-router-dom";
import { Avatar, Breadcrumb, Button, Dropdown } from "antd";
import {
  DownOutlined,
  KeyOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuOutlined,
  MenuUnfoldOutlined,
  UserOutlined,
} from "@ant-design/icons";
import { useAuth } from "../../contexts/AuthContext";
import { roles } from "../../constants/labels";
import { notify } from "../../services/notify";
import { routeMeta } from "../../layouts/navigation";
import { initials } from "../../utils/format";
import { NotificationBell } from "../notification/NotificationBell";
import logo320 from "../../assets/images/logo-320.png";

export function AppHeader({
  mobile,
  collapsed,
  onMenu,
}: {
  mobile: boolean;
  collapsed: boolean;
  /** Desktop: thu gọn sidebar; mobile: mở Drawer. */
  onMenu: () => void;
}) {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const meta = routeMeta(location.pathname);

  const accountMenu = {
    items: [
      {
        key: "info",
        type: "group" as const,
        label: (
          <div className="app-header__account">
            <strong>{user?.full_name}</strong>
            <small>{user?.email}</small>
          </div>
        ),
      },
      { type: "divider" as const },
      { key: "profile", label: "Thông tin cá nhân", icon: <UserOutlined />, onClick: () => navigate("/profile") },
      { key: "password", label: "Đổi mật khẩu", icon: <KeyOutlined />, onClick: () => navigate("/profile#password") },
      { type: "divider" as const },
      {
        key: "logout",
        label: "Đăng xuất",
        icon: <LogoutOutlined />,
        danger: true,
        onClick: async () => {
          try {
            await logout();
            notify.success("Bạn đã đăng xuất khỏi hệ thống.");
          } catch {
            // Lỗi API đã được interceptor báo bằng toast; phiên cục bộ vẫn được xóa.
          }
        },
      },
    ],
  };

  return (
    <header className="app-header">
      <div className="app-header__left">
        <Button
          type="text"
          className="app-header__menu"
          icon={mobile ? <MenuOutlined /> : collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
          onClick={onMenu}
          aria-label={mobile ? "Mở menu" : collapsed ? "Mở rộng menu" : "Thu gọn menu"}
        />
        {mobile && <img className="app-header__logo" src={logo320} width={30} height={30} alt="" />}
        <div className="app-header__titles">
          {!mobile && (
            <Breadcrumb
              className="app-header__breadcrumb"
              items={[
                { title: "PIMs" },
                ...(meta.group ? [{ title: meta.group }] : []),
                ...(meta.parent ? [{ title: <Link to={meta.parent.path}>{meta.parent.label}</Link> }] : []),
              ]}
            />
          )}
          <span className="app-header__title">{meta.title}</span>
        </div>
      </div>

      <div className="app-header__right">
      <NotificationBell />
      <Dropdown menu={accountMenu} trigger={["click"]} placement="bottomRight">
        <button type="button" className="app-header__user" aria-label={`Tài khoản: ${user?.full_name}`}>
          <Avatar size={mobile ? 34 : 38} className="pims-avatar">
            {initials(user?.full_name)}
          </Avatar>
          {!mobile && (
            <>
              <span className="app-header__user-text">
                <strong>{user?.full_name}</strong>
                <small>{roles[user!.role]}</small>
              </span>
              <DownOutlined className="app-header__caret" />
            </>
          )}
        </button>
      </Dropdown>
      </div>
    </header>
  );
}
