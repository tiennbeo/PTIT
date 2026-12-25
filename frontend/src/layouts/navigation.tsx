import { ReactNode } from "react";
import {
  ApartmentOutlined,
  AuditOutlined,
  BellOutlined,
  ClockCircleOutlined,
  HistoryOutlined,
  DashboardOutlined,
  FileTextOutlined,
  MailOutlined,
  ProjectOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserOutlined,
} from "@ant-design/icons";

export interface NavItem {
  path: string;
  label: string;
  icon: ReactNode;
  /** Quyền cần có; hàm để xử lý trường hợp chọn quyền theo ngữ cảnh. */
  permission: string | ((can: (p: string) => boolean) => boolean);
}
export interface NavGroup {
  key: string;
  label: string;
  items: NavItem[];
}

/**
 * Menu theo nhóm chức năng. Mục chỉ hiện khi người dùng có quyền tương ứng
 * (quyền do backend cấp qua /auth/me; backend vẫn kiểm tra lại ở mọi API).
 */
export const navigation: NavGroup[] = [
  {
    key: "overview",
    label: "Tổng quan",
    items: [
      { path: "/dashboard", label: "Tổng quan & Báo cáo", icon: <DashboardOutlined />, permission: "REPORT_VIEW" },
    ],
  },
  {
    key: "work",
    label: "Nghiệp vụ",
    items: [
      { path: "/projects", label: "Dự án", icon: <ProjectOutlined />, permission: "PROJECT_VIEW" },
      { path: "/notifications", label: "Thông báo", icon: <BellOutlined />, permission: "PROJECT_VIEW" },
      { path: "/customers", label: "Khách hàng", icon: <TeamOutlined />, permission: "CUSTOMER_MANAGE" },
      {
        path: "/requests",
        label: "Yêu cầu xóa",
        icon: <FileTextOutlined />,
        permission: (can) => can("DELETE_APPROVE") || can("DELETE_REQUEST"),
      },
    ],
  },
  {
    key: "admin",
    label: "Quản trị",
    items: [
      { path: "/users", label: "Tài khoản", icon: <UserOutlined />, permission: "USER_MANAGE" },
      { path: "/teams", label: "Phòng & Nhóm", icon: <ApartmentOutlined />, permission: "ORG_MANAGE" },
      { path: "/permissions", label: "Phân quyền", icon: <SafetyCertificateOutlined />, permission: "PERMISSION_MANAGE" },
      { path: "/notification-settings", label: "Cấu hình thông báo", icon: <BellOutlined />, permission: "NOTIFICATION_MANAGE" },
      { path: "/notification-deliveries", label: "Nhật ký Email/Zalo", icon: <MailOutlined />, permission: "NOTIFICATION_LOG_VIEW" },
      { path: "/jobs", label: "Quản lý job", icon: <ClockCircleOutlined />, permission: "JOB_MANAGE" },
      { path: "/job-runs", label: "Lịch sử chạy job", icon: <HistoryOutlined />, permission: "JOB_MANAGE" },
      { path: "/audit", label: "Nhật ký hệ thống", icon: <AuditOutlined />, permission: "AUDIT_VIEW" },
    ],
  },
];

export function visibleNavigation(can: (p: string) => boolean) {
  return navigation
    .map((g) => ({
      ...g,
      items: g.items.filter((i) =>
        typeof i.permission === "function" ? i.permission(can) : can(i.permission),
      ),
    }))
    .filter((g) => g.items.length > 0);
}

/** Breadcrumb và tiêu đề trang theo đường dẫn hiện tại. */
export function routeMeta(pathname: string): { group?: string; title: string; parent?: { label: string; path: string } } {
  if (pathname === "/profile") return { group: "Tài khoản của tôi", title: "Hồ sơ cá nhân" };
  const section = "/" + pathname.split("/")[1];
  for (const g of navigation) {
    const item = g.items.find((i) => i.path === section);
    if (item) {
      if (pathname !== section && section === "/projects")
        return { group: g.label, parent: { label: item.label, path: item.path }, title: "Chi tiết dự án" };
      return { group: g.label, title: item.label };
    }
  }
  return { title: "PIMs" };
}
