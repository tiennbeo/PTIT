import { lazy } from "react";
import { Routes, Route, Navigate, Link } from "react-router-dom";
import { Button } from "antd";
import { EmptyState } from "../components/common/EmptyState";
import { useAuth } from "../contexts/AuthContext";
import { homePath } from "../utils/home";
import { AppLayout } from "../layouts/AppLayout";
import { Guard } from "./Guard";
import { Login } from "../pages/auth/Login";
import { Projects } from "../pages/project/Projects";
import { ProjectDetail } from "../pages/project/ProjectDetail";
import { Notifications } from "../pages/notification/Notifications";
import { NotificationDeliveries } from "../pages/notification/NotificationDeliveries";
import { Jobs } from "../pages/job/Jobs";
import { JobRuns } from "../pages/job/JobRuns";
import { NotificationSettings } from "../pages/notification/NotificationSettings";
import { TaskDetail } from "../pages/task/TaskDetail";
import { Customers } from "../pages/customer/Customers";
import { DeleteRequests } from "../pages/deleteRequest/DeleteRequests";
import { Users } from "../pages/user/Users";
import { Teams } from "../pages/team/Teams";
import { Permissions } from "../pages/permission/Permissions";
import { AuditLogs } from "../pages/audit/AuditLogs";
import { Profile } from "../pages/profile/Profile";

// Dashboard dùng recharts (nặng) nên tải riêng khi mở trang.
const Dashboard = lazy(() =>
  import("../pages/dashboard/Dashboard").then((m) => ({ default: m.Dashboard })),
);

function Start() {
  const { can } = useAuth();
  return <Navigate to={homePath(can)} replace />;
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<Guard />}>
        <Route element={<AppLayout />}>
          <Route index element={<Start />} />
          <Route
            path="dashboard"
            element={
              <Guard permission="REPORT_VIEW">
                <Dashboard />
              </Guard>
            }
          />
          <Route
            path="projects"
            element={
              <Guard permission="PROJECT_VIEW">
                <Projects />
              </Guard>
            }
          />
          <Route
            path="projects/:id"
            element={
              <Guard permission="PROJECT_VIEW">
                <ProjectDetail />
              </Guard>
            }
          />
          <Route
            path="tasks/:id"
            element={
              <Guard permission="PROJECT_VIEW">
                <TaskDetail />
              </Guard>
            }
          />
          <Route
            path="notifications"
            element={
              <Guard permission="PROJECT_VIEW">
                <Notifications />
              </Guard>
            }
          />
          <Route
            path="notification-settings"
            element={
              <Guard permission="NOTIFICATION_MANAGE">
                <NotificationSettings />
              </Guard>
            }
          />
          <Route
            path="notification-deliveries"
            element={
              <Guard permission="NOTIFICATION_LOG_VIEW">
                <NotificationDeliveries />
              </Guard>
            }
          />
          <Route
            path="jobs"
            element={
              <Guard permission="JOB_MANAGE">
                <Jobs />
              </Guard>
            }
          />
          <Route
            path="job-runs"
            element={
              <Guard permission="JOB_MANAGE">
                <JobRuns />
              </Guard>
            }
          />
          <Route
            path="customers"
            element={
              <Guard permission="CUSTOMER_MANAGE">
                <Customers />
              </Guard>
            }
          />
          <Route path="requests" element={<DeleteRequests />} />
          <Route
            path="users"
            element={
              <Guard permission="USER_MANAGE">
                <Users />
              </Guard>
            }
          />
          <Route
            path="teams"
            element={
              <Guard permission="ORG_MANAGE">
                <Teams />
              </Guard>
            }
          />
          <Route
            path="permissions"
            element={
              <Guard permission="PERMISSION_MANAGE">
                <Permissions />
              </Guard>
            }
          />
          <Route
            path="audit"
            element={
              <Guard permission="AUDIT_VIEW">
                <AuditLogs />
              </Guard>
            }
          />
          <Route path="profile" element={<Profile />} />
          <Route
            path="*"
            element={
              <div className="panel">
                <EmptyState
                  title="Không tìm thấy trang"
                  description="Đường dẫn không tồn tại hoặc đã được thay đổi."
                  action={
                    <Link to="/">
                      <Button type="primary">Về trang chính</Button>
                    </Link>
                  }
                />
              </div>
            }
          />
        </Route>
      </Route>
    </Routes>
  );
}
