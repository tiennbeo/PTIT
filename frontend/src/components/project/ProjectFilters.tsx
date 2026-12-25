import { ReactNode } from "react";
import { DatePicker, Select } from "antd";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData } from "../../hooks";
import { options, statuses } from "../../constants/labels";
import { FilterToolbar } from "../common";

/**
 * Bộ lọc dự án (dùng ở trang Dự án và Báo cáo). Chỉ gồm các bộ lọc API /projects, /reports hỗ trợ.
 * report=true: thêm lọc Nhân viên và khoảng ngày bắt đầu.
 */
export function ProjectFilters({
  params,
  setFilters,
  report = false,
  extra,
}: {
  params: Row;
  setFilters: (values: Row) => void;
  report?: boolean;
  extra?: ReactNode;
}) {
  const org = useData("/options");
  const { user } = useAuth();
  const leader = user?.role === "LEADER";
  const keys = ["status", ...(leader ? ["team_id"] : []), ...(report ? ["assignee_id"] : []), "overdue", ...(report ? ["from", "to"] : [])];

  return (
    <FilterToolbar
      values={params}
      onApply={setFilters}
      filterKeys={keys}
      extra={extra}
      search={{ value: params.q || "", placeholder: "Mã, tên dự án hoặc khách hàng", onSearch: (v) => setFilters({ q: v }) }}
      renderFilters={(v, set) => (
        <>
          <Select
            allowClear
            placeholder="Trạng thái"
            aria-label="Lọc theo trạng thái"
            value={v.status || undefined}
            options={options(statuses)}
            onChange={(x) => set("status", x)}
          />
          {leader && (
            <Select
              allowClear
              placeholder="Nhóm"
              aria-label="Lọc theo Nhóm"
              value={v.team_id ? Number(v.team_id) : undefined}
              options={org.data?.teams.map((t: Row) => ({ value: t.id, label: t.name }))}
              onChange={(x) => set("team_id", x)}
            />
          )}
          {report && (
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              placeholder="Nhân viên"
              aria-label="Lọc theo nhân viên"
              value={v.assignee_id ? Number(v.assignee_id) : undefined}
              options={org.data?.users
                .filter((u: Row) => u.role === "EMPLOYEE")
                .map((u: Row) => ({ value: u.id, label: u.full_name }))}
              onChange={(x) => set("assignee_id", x)}
            />
          )}
          <Select
            allowClear
            placeholder="Hạn xử lý"
            aria-label="Lọc theo hạn xử lý"
            value={v.overdue || undefined}
            options={[{ value: "true", label: "Chỉ dự án quá hạn" }]}
            onChange={(x) => set("overdue", x)}
          />
          {report && (
            <>
              <DatePicker
                placeholder="Bắt đầu từ ngày"
                aria-label="Ngày bắt đầu từ"
                format="DD/MM/YYYY"
                inputReadOnly
                value={v.from ? dayjs(v.from) : null}
                onChange={(d) => set("from", d?.format("YYYY-MM-DD"))}
              />
              <DatePicker
                placeholder="Bắt đầu đến ngày"
                aria-label="Ngày bắt đầu đến"
                format="DD/MM/YYYY"
                inputReadOnly
                value={v.to ? dayjs(v.to) : null}
                onChange={(d) => set("to", d?.format("YYYY-MM-DD"))}
              />
            </>
          )}
        </>
      )}
    />
  );
}
