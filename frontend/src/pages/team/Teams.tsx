import { useState } from "react";
import { Alert, Button, Form, Input, Select, Switch, Tabs, Tooltip } from "antd";
import { EditOutlined, PlusOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useData, useViewport } from "../../hooks";
import { pageSizes } from "../../theme/tokens";
import { ActiveBadge, Badge, DataTable, Editor, PageHeader, RoleBadge, SearchInput } from "../../components/common";

/** Trạng thái phân trang + tìm kiếm của một tab (phân trang phía server). */
function useTabPaging() {
  const { viewport } = useViewport();
  const [state, setState] = useState<{ page: number; size: number; q: string }>({ page: 0, size: pageSizes[viewport], q: "" });
  return {
    ...state,
    setPage: (page: number, size: number = state.size) => setState((s) => ({ ...s, page, size })),
    setQ: (q: string) => setState((s) => ({ ...s, q, page: 0 })),
  };
}

/**
 * Phòng & Nhóm. Mỗi tab (Nhóm, Phòng, Thành viên) gọi API riêng, tìm kiếm và phân trang phía backend.
 * /options chỉ dùng cho danh sách Phòng trong form Nhóm.
 */
export function Teams() {
  const options = useData("/options");
  const teamPaging = useTabPaging(),
    deptPaging = useTabPaging(),
    memberPaging = useTabPaging();
  const teamQuery = useData("/teams", { q: teamPaging.q, page: teamPaging.page, size: teamPaging.size }, true, { keepPrevious: true });
  const deptQuery = useData("/departments", { q: deptPaging.q, page: deptPaging.page, size: deptPaging.size }, true, { keepPrevious: true });
  const memberQuery = useData("/members", { q: memberPaging.q, page: memberPaging.page, size: memberPaging.size }, true, { keepPrevious: true });
  const [team, setTeam] = useState<Row | null>(null),
    [dept, setDept] = useState(false);
  const departments: Row[] = options.data?.departments || [];

  const editBtn = (r: Row) => (
    <Tooltip title="Chỉnh sửa">
      <Button type="text" className="icon-action" icon={<EditOutlined />} onClick={() => setTeam(r)} aria-label={`Chỉnh sửa ${r.name}`} />
    </Tooltip>
  );
  const teamColumns = [
    {
      title: "Tên Nhóm",
      dataIndex: "name",
      render: (v: string, r: Row) => (
        <span className="cell-stack">
          <strong>{v}</strong>
          <small>{r.department_name}</small>
        </span>
      ),
    },
    {
      title: "Trưởng nhóm",
      dataIndex: "leader_name",
      render: (v: string) => v || <Badge tone="orange">Chưa gán</Badge>,
    },
    { title: "Thành viên", dataIndex: "member_count", align: "right" as const },
    { title: "Trạng thái", dataIndex: "active", render: (v: boolean) => <ActiveBadge active={v} inactiveLabel="Ngừng hoạt động" /> },
    {
      title: <span className="sr-only">Thao tác</span>,
      key: "actions",
      fixed: "right" as const,
      width: 64,
      render: (_: any, r: Row) => <div className="action-cell">{editBtn(r)}</div>,
    },
  ];
  return (
    <>
      <PageHeader
        title="Phòng & Nhóm"
        description="Khởi tạo cơ cấu tổ chức và xem phân bố thành viên."
        extra={
          <>
            <Button onClick={() => setDept(true)}>Thêm Phòng</Button>
            <Button type="primary" icon={<PlusOutlined />} onClick={() => setTeam({ active: true })}>
              Thêm Nhóm
            </Button>
          </>
        }
      />
      <Alert
        className="info-banner"
        showIcon
        type="info"
        message="Gán Trưởng nhóm và thành viên tại trang Tài khoản bằng cách chọn vai trò, Phòng và Nhóm tương ứng."
      />
      <Tabs
        className="page-tabs"
        items={[
          {
            key: "teams",
            label: `Nhóm (${teamQuery.data?.totalElements ?? 0})`,
            children: (
              <div className="tab-stack">
                <div className="filter-toolbar">
                  <div className="filter-toolbar__row">
                    <SearchInput value={teamPaging.q} onSearch={teamPaging.setQ} placeholder="Tìm theo tên Nhóm" />
                  </div>
                </div>
                <DataTable
                  query={teamQuery}
                  page={teamPaging.page}
                  size={teamPaging.size}
                  onPageChange={teamPaging.setPage}
                  columns={teamColumns}
                  empty={teamPaging.q ? { filtered: true, title: "Không tìm thấy Nhóm phù hợp." } : { title: "Chưa có Nhóm nào." }}
                  renderCard={(r) => (
                    <>
                      <div className="data-card__head">
                        <div className="data-card__main">
                          <span className="data-card__title">{r.name}</span>
                          <span className="data-card__sub">{r.department_name}</span>
                        </div>
                        {editBtn(r)}
                      </div>
                      <div className="data-card__badges">
                        <ActiveBadge active={r.active} inactiveLabel="Ngừng hoạt động" />
                      </div>
                      <dl className="data-card__meta">
                        <dt>Trưởng nhóm</dt>
                        <dd>{r.leader_name || "Chưa gán"}</dd>
                        <dt>Thành viên</dt>
                        <dd>{r.member_count}</dd>
                      </dl>
                    </>
                  )}
                />
              </div>
            ),
          },
          {
            key: "departments",
            label: `Phòng (${deptQuery.data?.totalElements ?? 0})`,
            children: (
              <DataTable
                query={deptQuery}
                page={deptPaging.page}
                size={deptPaging.size}
                onPageChange={deptPaging.setPage}
                empty={{ title: "Chưa có Phòng nào." }}
                columns={[
                  { title: "Mã", dataIndex: "id", width: 90 },
                  { title: "Tên Phòng", dataIndex: "name", render: (v: string) => <strong>{v}</strong> },
                  { title: "Số Nhóm", dataIndex: "team_count", align: "right" as const },
                ]}
                renderCard={(d) => (
                  <>
                    <span className="data-card__title">{d.name}</span>
                    <span className="data-card__sub">{d.team_count} Nhóm</span>
                  </>
                )}
              />
            ),
          },
          {
            key: "members",
            label: `Thành viên (${memberQuery.data?.totalElements ?? 0})`,
            children: (
              <div className="tab-stack">
                <div className="filter-toolbar">
                  <div className="filter-toolbar__row">
                    <SearchInput value={memberPaging.q} onSearch={memberPaging.setQ} placeholder="Tìm theo họ tên hoặc tên đăng nhập" />
                  </div>
                </div>
                <DataTable
                  query={memberQuery}
                  page={memberPaging.page}
                  size={memberPaging.size}
                  onPageChange={memberPaging.setPage}
                  empty={memberPaging.q ? { filtered: true, title: "Không tìm thấy thành viên phù hợp." } : { title: "Chưa có thành viên." }}
                  columns={[
                    { title: "Họ tên", dataIndex: "full_name", render: (v: string) => <strong>{v}</strong> },
                    { title: "Vai trò", dataIndex: "role", render: (r: string) => <RoleBadge role={r} /> },
                    { title: "Nhóm", dataIndex: "team_name", render: (v: string) => v || "—" },
                    { title: "Trạng thái", dataIndex: "active", render: (v: boolean) => <ActiveBadge active={v} inactiveLabel="Đã khóa" /> },
                  ]}
                  renderCard={(u) => (
                    <>
                      <span className="data-card__title">{u.full_name}</span>
                      <span className="data-card__sub">{u.team_name || "Không thuộc Nhóm"}</span>
                      <div className="data-card__badges">
                        <RoleBadge role={u.role} />
                        <ActiveBadge active={u.active} inactiveLabel="Đã khóa" />
                      </div>
                    </>
                  )}
                />
              </div>
            ),
          },
        ]}
      />
      {team && (
        <Editor
          title={team.id ? "Cập nhật Nhóm" : "Khởi tạo Nhóm"}
          initial={team}
          path={team.id ? `/teams/${team.id}` : "/teams"}
          success={team.id ? "Cập nhật Nhóm thành công." : "Tạo Nhóm thành công."}
          method={team.id ? "put" : "post"}
          onClose={() => setTeam(null)}
          width={520}
        >
          <Form.Item name="name" label="Tên Nhóm" rules={[{ required: true }, { max: 150 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="department_id" label="Phòng" rules={[{ required: true }]}>
            <Select options={departments.map((d) => ({ value: d.id, label: d.name }))} />
          </Form.Item>
          <Form.Item name="active" label="Hoạt động" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Alert type="info" showIcon message="Chỉ có thể chuyển Phòng hoặc ngừng hoạt động khi Nhóm không còn thành viên hay dự án." />
        </Editor>
      )}
      {dept && (
        <Editor title="Thêm Phòng" initial={{}} path="/departments" success="Thêm Phòng thành công." onClose={() => setDept(false)} width={480}>
          <Form.Item name="name" label="Tên Phòng" rules={[{ required: true }, { max: 150 }]}>
            <Input />
          </Form.Item>
        </Editor>
      )}
    </>
  );
}
