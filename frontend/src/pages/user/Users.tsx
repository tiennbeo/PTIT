import { useState } from "react";
import { Alert, Avatar, Button, Col, Form, Input, Row as GridRow, Select, Switch, Tooltip } from "antd";
import { EditOutlined, KeyOutlined, LockOutlined, PlusOutlined, UnlockOutlined } from "@ant-design/icons";
import { save } from "../../api/client";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData, useFilters } from "../../hooks";
import { options, roles } from "../../constants/labels";
import {
  ActionMenu,
  ActiveBadge,
  DataTable,
  Editor,
  FilterToolbar,
  PageHeader,
  RoleBadge,
} from "../../components/common";
import type { ActionItem } from "../../components/common";
import { initials } from "../../utils/format";

/**
 * Trang chuẩn thiết kế: PageHeader → FilterToolbar → DataTable (server-side pagination)
 * → thẻ dữ liệu trên mobile; thao tác phụ trong menu ba chấm, hành động nguy hiểm có xác nhận.
 */
export function Users() {
  const { user } = useAuth();
  const { params, page, size, setFilters, setPage } = useFilters();
  const q = params.q || "";
  // API /users chỉ hỗ trợ tìm theo từ khóa (không có bộ lọc vai trò/trạng thái).
  const query = useData("/users", { q, page, size }, true, { keepPrevious: true });
  const org = useData("/options");
  const [edit, setEdit] = useState<Row | null>(null),
    [reset, setReset] = useState<Row | null>(null);

  const actions = (r: Row): ActionItem[] => [
    { key: "edit", label: "Chỉnh sửa", icon: <EditOutlined />, onClick: () => setEdit(r) },
    { key: "reset", label: "Đặt lại mật khẩu", icon: <KeyOutlined />, onClick: () => setReset(r) },
    {
      key: "toggle",
      label: r.active ? "Khóa tài khoản" : "Mở khóa tài khoản",
      icon: r.active ? <LockOutlined /> : <UnlockOutlined />,
      danger: r.active,
      // Không tự khóa chính mình (backend cũng chặn).
      hidden: r.id === user?.id,
      confirm: {
        title: `${r.active ? "Khóa" : "Mở khóa"} tài khoản ${r.username}?`,
        content: r.active
          ? "Người dùng sẽ không đăng nhập được và các phiên hiện tại hết hiệu lực."
          : "Người dùng có thể đăng nhập lại bằng mật khẩu hiện có.",
        okText: r.active ? "Khóa tài khoản" : "Mở khóa",
        onConfirm: () => save(`/users/${r.id}`, { ...r, active: !r.active }, "put"),
        success: r.active ? `Đã khóa tài khoản ${r.username}.` : `Đã mở khóa tài khoản ${r.username}.`,
      },
    },
  ];

  const account = (r: Row) => (
    <div className="user-cell">
      <Avatar size={36} className="pims-avatar">
        {initials(r.full_name)}
      </Avatar>
      <span className="cell-stack">
        <strong>{r.username}</strong>
        <small>{r.email}</small>
      </span>
    </div>
  );

  const columns = [
    { title: "Tài khoản", dataIndex: "username", render: (_: string, r: Row) => account(r) },
    { title: "Họ và tên", dataIndex: "full_name" },
    { title: "Vai trò", dataIndex: "role", render: (v: string) => <RoleBadge role={v} /> },
    {
      title: "Phòng / Nhóm",
      render: (_: any, r: Row) => (
        <span className="cell-stack">
          <span>{r.department_name || "—"}</span>
          {r.team_name && <small>{r.team_name}</small>}
        </span>
      ),
    },
    {
      title: "Trạng thái",
      dataIndex: "active",
      render: (v: boolean) => <ActiveBadge active={v} inactiveLabel="Đã khóa" />,
    },
    {
      title: <span className="sr-only">Thao tác</span>,
      key: "actions",
      fixed: "right" as const,
      width: 96,
      render: (_: any, r: Row) => (
        <div className="action-cell">
          <Tooltip title="Chỉnh sửa">
            <Button type="text" className="icon-action" icon={<EditOutlined />} onClick={() => setEdit(r)} aria-label={`Chỉnh sửa ${r.username}`} />
          </Tooltip>
          <ActionMenu items={actions(r).filter((a) => a.key !== "edit")} label={`Thao tác khác cho ${r.username}`} />
        </div>
      ),
    },
  ];

  const card = (r: Row) => (
    <>
      <div className="data-card__head">
        <Avatar size={40} className="pims-avatar">
          {initials(r.full_name)}
        </Avatar>
        <div className="data-card__main">
          <span className="data-card__title">{r.full_name}</span>
          <span className="data-card__sub">
            @{r.username} · {r.email}
          </span>
        </div>
        <ActionMenu items={actions(r)} label={`Thao tác cho ${r.username}`} />
      </div>
      <div className="data-card__badges">
        <RoleBadge role={r.role} />
        <ActiveBadge active={r.active} inactiveLabel="Đã khóa" />
      </div>
      {(r.department_name || r.team_name) && (
        <dl className="data-card__meta">
          <dt>Phòng</dt>
          <dd>{r.department_name || "—"}</dd>
          {r.team_name && (
            <>
              <dt>Nhóm</dt>
              <dd>{r.team_name}</dd>
            </>
          )}
        </dl>
      )}
    </>
  );

  return (
    <>
      <PageHeader
        title="Quản lý tài khoản"
        description="Tổ chức tài khoản, vai trò và phạm vi làm việc."
        extra={
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setEdit({ role: "EMPLOYEE", active: true })}>
            Thêm tài khoản
          </Button>
        }
      />
      <FilterToolbar
        values={params}
        onApply={setFilters}
        search={{ value: q, placeholder: "Tìm theo tên đăng nhập hoặc họ tên", onSearch: (v) => setFilters({ q: v }) }}
      />
      <DataTable
        query={query}
        page={page}
        size={size}
        onPageChange={setPage}
        columns={columns}
        renderCard={card}
        empty={
          q
            ? {
                filtered: true,
                title: "Không tìm thấy tài khoản phù hợp.",
                action: <Button onClick={() => setFilters({ q: undefined })}>Xóa từ khóa</Button>,
              }
            : { title: "Chưa có tài khoản nào." }
        }
      />
      {edit && (
        <Editor
          title={edit.id ? "Cập nhật tài khoản" : "Thêm tài khoản"}
          initial={edit}
          path={edit.id ? `/users/${edit.id}` : "/users"}
          success={edit.id ? "Cập nhật tài khoản thành công." : "Tạo tài khoản thành công."}
          method={edit.id ? "put" : "post"}
          onClose={() => setEdit(null)}
        >
          <GridRow gutter={16}>
            <Col xs={24} sm={12}>
              <Form.Item
                name="username"
                label="Tên đăng nhập"
                rules={[
                  { required: true },
                  { pattern: /^[a-zA-Z0-9_.-]{3,60}$/, message: "Từ 3 ký tự: chữ, số, _, . hoặc -" },
                ]}
              >
                <Input disabled={!!edit.id} autoComplete="off" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="full_name" label="Họ và tên" rules={[{ required: true }, { max: 150 }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} sm={edit.id ? 24 : 12}>
              <Form.Item name="email" label="Email" rules={[{ required: true }, { type: "email" }]}>
                <Input inputMode="email" />
              </Form.Item>
            </Col>
            <Col xs={24}>
              <Form.Item
                name="zalo_id"
                label="Định danh Zalo (tùy chọn)"
                extra="Dùng để nhận thông báo qua Zalo, tách riêng với email và số điện thoại. Hiện thông báo Zalo mới ở chế độ mô phỏng."
                rules={[{ pattern: /^[A-Za-z0-9_.-]{1,64}$/, message: "Chỉ gồm chữ, số, _, . hoặc -, tối đa 64 ký tự" }]}
              >
                <Input autoComplete="off" maxLength={64} />
              </Form.Item>
            </Col>
            {!edit.id && (
              <Col xs={24} sm={12}>
                <Form.Item name="password" label="Mật khẩu" rules={[{ required: true }, { min: 8, max: 72 }]}>
                  <Input.Password autoComplete="new-password" />
                </Form.Item>
              </Col>
            )}
            <Col xs={24} sm={12}>
              <Form.Item name="role" label="Vai trò" rules={[{ required: true }]}>
                <Select options={options(roles)} disabled={edit.id === user?.id} />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="active" label="Cho phép hoạt động" valuePropName="checked">
                <Switch disabled={edit.id === user?.id} />
              </Form.Item>
            </Col>
          </GridRow>
          <Form.Item noStyle shouldUpdate>
            {({ getFieldValue }) =>
              getFieldValue("role") !== "ADMIN" && (
                <GridRow gutter={16}>
                  <Col xs={24} sm={12}>
                    <Form.Item name="department_id" label="Phòng" rules={[{ required: true, message: "Chọn Phòng" }]}>
                      <Select options={org.data?.departments.map((d: Row) => ({ value: d.id, label: d.name }))} />
                    </Form.Item>
                  </Col>
                  {["TEAM_LEADER", "EMPLOYEE"].includes(getFieldValue("role")) && (
                    <Col xs={24} sm={12}>
                      <Form.Item name="team_id" label="Nhóm" rules={[{ required: true, message: "Chọn Nhóm thuộc Phòng" }]}>
                        <Select
                          options={org.data?.teams
                            .filter((t: Row) => t.active && t.department_id === getFieldValue("department_id"))
                            .map((t: Row) => ({ value: t.id, label: t.name }))}
                        />
                      </Form.Item>
                    </Col>
                  )}
                </GridRow>
              )
            }
          </Form.Item>
          <Alert
            type="info"
            showIcon
            message="Cần bàn giao các dự án đang mở trước khi chuyển Nhóm, thay vai trò hoặc khóa nhân viên."
          />
        </Editor>
      )}
      {reset && (
        <Editor
          title={`Đặt lại mật khẩu: ${reset.username}`}
          initial={{}}
          path={`/users/${reset.id}/reset-password`}
          success={`Đã đặt lại mật khẩu cho ${reset.username}.`}
          onClose={() => setReset(null)}
          width={480}
        >
          <Form.Item name="password" label="Mật khẩu mới" rules={[{ required: true }, { min: 8, max: 72 }]}>
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Alert showIcon message="Các phiên đăng nhập hiện tại của tài khoản sẽ hết hiệu lực." type="warning" />
        </Editor>
      )}
    </>
  );
}
