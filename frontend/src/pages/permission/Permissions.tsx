import { useEffect, useState } from "react";
import { Alert, Button, Checkbox, Table } from "antd";
import { SaveOutlined } from "@ant-design/icons";
import { save } from "../../api/client";
import type { Row } from "../../types";
import { useAction, useData } from "../../hooks";
import { roles } from "../../constants/labels";
import { PageHeader, QueryState, RoleBadge, SkeletonTable } from "../../components/common";
import { APP_SCROLL_ID } from "../../constants/layout";

/** Ma trận quyền: 14 quyền × 4 vai trò, không cần phân trang. */
export function Permissions() {
  const query = useData("/permissions");
  const [grants, setGrants] = useState<Record<string, string[]>>({});
  const [saving, setSaving] = useState<string | null>(null);
  const { run } = useAction();
  useEffect(() => {
    if (query.data) {
      const next: Record<string, string[]> = {};
      query.data.roles.forEach((r: Row) => {
        next[r.code] = query.data.grants.filter((g: Row) => g.role === r.code).map((g: Row) => g.permission);
      });
      setGrants((old) => (Object.keys(old).length ? old : next));
    }
  }, [query.data]);

  const saveRole = async (code: string) => {
    setSaving(code);
    try {
      await run(
        () => save(`/roles/${code}/permissions`, { permissions: grants[code] || [] }, "put"),
        `Đã lưu phân quyền cho vai trò ${roles[code] || code}.`,
      );
    } finally {
      setSaving(null);
    }
  };

  const columns = [
    {
      title: "Chức năng / Quyền",
      dataIndex: "name",
      fixed: "left" as const,
      width: 260,
      render: (v: string, r: Row) => (
        <span className="cell-stack">
          <strong>{v}</strong>
          <small>{r.code}</small>
        </span>
      ),
    },
    ...(query.data?.roles || []).map((role: Row) => ({
      title: (
        <div className="perm-head">
          <RoleBadge role={role.code} />
          <Button
            size="small"
            icon={<SaveOutlined />}
            loading={saving === role.code}
            disabled={!!saving && saving !== role.code}
            onClick={() => saveRole(role.code)}
          >
            Lưu
          </Button>
        </div>
      ),
      dataIndex: "code",
      key: role.code,
      align: "center" as const,
      width: 160,
      render: (code: string, r: Row) => (
        <Checkbox
          aria-label={`${role.name}: ${r.name}`}
          checked={grants[role.code]?.includes(code)}
          onChange={(e) =>
            setGrants((old) => ({
              ...old,
              [role.code]: e.target.checked
                ? [...(old[role.code] || []), code]
                : (old[role.code] || []).filter((p) => p !== code),
            }))
          }
        />
      ),
    })),
  ];
  return (
    <>
      <PageHeader
        title="Phân quyền hệ thống"
        description="Thiết lập quyền chức năng cho 4 vai trò. Phạm vi dữ liệu vẫn được Backend kiểm soát."
      />
      <Alert
        className="info-banner"
        showIcon
        type="info"
        message="Bấm “Lưu” ở từng vai trò sau khi thay đổi. Quyền không tự kế thừa giữa các vai trò; không thể bỏ các quyền quản trị thiết yếu."
      />
      <section className="data-table perm-matrix">
        <QueryState query={query} loading={<SkeletonTable rows={8} />}>
          <Table
            rowKey="code"
            dataSource={query.data?.permissions}
            columns={columns}
            pagination={false}
            scroll={{ x: "max-content" }}
            sticky={{ offsetHeader: 0, getContainer: () => document.getElementById(APP_SCROLL_ID) || window }}
          />
        </QueryState>
      </section>
    </>
  );
}
