import { Link, useLocation } from "react-router-dom";
import { Button, Menu, Tooltip } from "antd";
import { CloseOutlined, MenuFoldOutlined, MenuUnfoldOutlined } from "@ant-design/icons";
import { useAuth } from "../../contexts/AuthContext";
import { roles } from "../../constants/labels";
import { homePath } from "../../utils/home";
import { visibleNavigation } from "../../layouts/navigation";
import logo320 from "../../assets/images/logo-320.png";
import logo from "../../assets/images/logo.png";

export const APP_VERSION = "1.0";

/**
 * Sidebar Crystal Enterprise. Dùng cho cả desktop (có thể thu gọn) và Drawer mobile.
 * Menu thu gọn: antd Menu tự hiện tooltip tên chức năng.
 */
export function AppSidebar({
  collapsed = false,
  onToggle,
  onClose,
  onNavigate,
}: {
  collapsed?: boolean;
  /** Desktop/tablet: thu gọn hoặc mở rộng. */
  onToggle?: () => void;
  /** Drawer mobile: nút đóng. */
  onClose?: () => void;
  onNavigate?: () => void;
}) {
  const { user, can } = useAuth();
  const location = useLocation();
  const groups = visibleNavigation(can);
  const selected = "/" + location.pathname.split("/")[1];
  const items = groups.map((g) => ({
    type: "group" as const,
    key: g.key,
    label: g.label,
    children: g.items.map((i) => ({
      key: i.path,
      icon: i.icon,
      label: (
        <Link to={i.path} onClick={onNavigate}>
          {i.label}
        </Link>
      ),
    })),
  }));

  return (
    <aside className={`app-sidebar${collapsed ? " is-collapsed" : ""}`} aria-label="Điều hướng chính">
      <div className="app-sidebar__brand">
        <Link to={homePath(can)} className="app-sidebar__logo" onClick={onNavigate} aria-label="PIMs – Trang chính">
          <img
            src={logo320}
            srcSet={`${logo320} 320w, ${logo} 1254w`}
            sizes="48px"
            width={48}
            height={48}
            alt=""
          />
          <span className="app-sidebar__name">
            PIMs
            <small>Quản lý thông tin dự án</small>
          </span>
        </Link>
        {onClose && (
          <Button
            type="text"
            className="app-sidebar__close"
            icon={<CloseOutlined />}
            onClick={onClose}
            aria-label="Đóng menu"
          />
        )}
      </div>

      <nav className="app-sidebar__nav">
        <Menu
          theme="dark"
          mode="inline"
          inlineCollapsed={collapsed}
          selectedKeys={[selected]}
          items={items}
        />
      </nav>

      <div className="app-sidebar__footer">
        <div className="app-sidebar__role" title={`Vai trò: ${roles[user!.role]}`}>
          <span className="app-sidebar__role-dot" aria-hidden="true" />
          <div className="app-sidebar__role-text">
            <small>Vai trò hiện tại</small>
            <strong>{roles[user!.role]}</strong>
          </div>
        </div>
        <div className="app-sidebar__meta">
          <span className="app-sidebar__version">v{APP_VERSION}</span>
          {onToggle && (
            <Tooltip title={collapsed ? "Mở rộng menu" : "Thu gọn menu"} placement="right">
              <Button
                type="text"
                className="app-sidebar__toggle"
                icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
                onClick={onToggle}
                aria-label={collapsed ? "Mở rộng menu" : "Thu gọn menu"}
                aria-expanded={!collapsed}
              />
            </Tooltip>
          )}
        </div>
      </div>
    </aside>
  );
}
