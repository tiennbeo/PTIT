import { useState } from "react";
import { Col, DatePicker, Form, Input, Row as GridRow, Select } from "antd";
import dayjs from "dayjs";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData } from "../../hooks";
import { options, priorities } from "../../constants/labels";
import { Editor } from "../common";

export function ProjectEditor({
  project,
  onClose,
}: {
  project: Row;
  onClose: () => void;
}) {
  const { user } = useAuth();
  const org = useData("/options");
  const [search, setSearch] = useState("");
  const clients = useData("/customers", { q: search, page: 0, size: 100 });
  const clientOptions = (clients.data?.items || []).map((c: Row) => ({
    value: c.id,
    label: `${c.name} · ${c.code}`,
  }));
  if (
    project.customer_id &&
    !clientOptions.some((c: Row) => c.value === project.customer_id)
  )
    clientOptions.push({
      value: project.customer_id,
      label: project.customer_name,
    });
  const initial = {
    priority: "MEDIUM",
    ...project,
    start_date: dayjs(project.start_date || dayjs()),
    due_date: dayjs(project.due_date || dayjs().add(30, "day")),
  };
  return (
    <Editor
      title={
        project.id
          ? "Cập nhật dự án"
          : user?.role === "LEADER"
            ? "Tạo dự án Phòng"
            : "Tạo dự án Nhóm"
      }
      initial={initial}
      path={project.id ? `/projects/${project.id}` : "/projects"}
      method={project.id ? "put" : "post"}
      success={project.id ? "Cập nhật dự án thành công." : "Tạo dự án thành công."}
      onClose={onClose}
      transform={(v) => ({
        ...v,
        start_date: v.start_date.format("YYYY-MM-DD"),
        due_date: v.due_date.format("YYYY-MM-DD"),
      })}
    >
      <Form.Item
        name="name"
        label="Tên dự án"
        rules={[{ required: true }, { max: 200 }]}
      >
        <Input placeholder="Ví dụ: Website thương mại điện tử" />
      </Form.Item>
      <Form.Item
        name="customer_id"
        label="Khách hàng"
        rules={[{ required: true, message: "Chọn khách hàng" }]}
      >
        <Select
          showSearch
          filterOption={false}
          onSearch={setSearch}
          loading={clients.isFetching}
          options={clientOptions}
          placeholder="Gõ tên để tìm khách hàng trong Phòng"
        />
      </Form.Item>
      {!project.id && user?.role === "LEADER" && (
        <Form.Item name="team_id" label="Nhóm phụ trách">
          <Select
            allowClear
            placeholder="Có thể giao Nhóm sau"
            options={org.data?.teams
              .filter((t: Row) => t.active)
              .map((t: Row) => ({ value: t.id, label: t.name }))}
          />
        </Form.Item>
      )}
      <GridRow gutter={16}>
        <Col span={12}>
          <Form.Item
            name="start_date"
            label="Ngày bắt đầu"
            rules={[{ required: true }]}
          >
            <DatePicker format="DD/MM/YYYY" style={{ width: "100%" }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item
            name="due_date"
            label="Hạn hoàn thành"
            dependencies={["start_date"]}
            rules={[
              { required: true },
              ({ getFieldValue }) => ({
                validator: (_, v) =>
                  !v || !v.isBefore(getFieldValue("start_date"), "day")
                    ? Promise.resolve()
                    : Promise.reject(
                        new Error("Hạn không được trước ngày bắt đầu"),
                      ),
              }),
            ]}
          >
            <DatePicker format="DD/MM/YYYY" style={{ width: "100%" }} />
          </Form.Item>
        </Col>
      </GridRow>
      <Form.Item
        name="priority"
        label="Mức ưu tiên"
        rules={[{ required: true }]}
      >
        <Select options={options(priorities)} />
      </Form.Item>
      <Form.Item name="description" label="Mô tả" rules={[{ max: 5000 }]}>
        <Input.TextArea rows={4} showCount maxLength={5000} />
      </Form.Item>
    </Editor>
  );
}
