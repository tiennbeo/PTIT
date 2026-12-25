import { ReactNode } from "react";
import { Navigate, Outlet } from "react-router-dom";
import { ErrorState } from "../components/common/EmptyState";
import { useAuth } from "../contexts/AuthContext";

/** Chưa đăng nhập → /login; thiếu quyền → trang 403. */
export function Guard({
  permission,
  children,
}: {
  permission?: string;
  children?: ReactNode;
}) {
  const { user, can } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (permission && !can(permission))
    return (
      <div className="panel">
        <ErrorState
          title="Bạn không có quyền truy cập trang này"
          description="Liên hệ quản trị viên nếu bạn cần quyền này."
        />
      </div>
    );
  return <>{children || <Outlet />}</>;
}
