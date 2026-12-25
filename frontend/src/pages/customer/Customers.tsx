import { useState } from "react";
import { Button, Col, Form, Input, Row as GridRow, Tooltip } from "antd";
import { EditOutlined, EyeOutlined, PlusOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useAuth } from "../../contexts/AuthContext";
import { useData, useFilters } from "../../hooks";
import { Badge, DataTable, Editor, FilterToolbar, PageHeader } from "../../components/common";

export function Customers() {
  const { params, page, size, setFilters, setPage } = useFilters();
  const q = params.q || "";
  const query = useData("/customers", { q, page, size }, true, { keepPrevious: true });
  const { user } = useAuth();
  const [edit, setEdit] = useState<Row | null>(null);
  // Chỉ người tạo được cập nhật khách hàng (backend cũng kiểm tra).
  const canEdit = (r: Row) => r.created_by === user?.id;

  const editButton = (r: Row) =>
    canEdit(r) ? (
      <Tooltip title="Cập nhật">
        <Button type="text" className="icon-action" icon={<EditOutlined />} onClick={() => setEdit(r)} aria-label={`Cập nhật ${r.name}`} />
      </Tooltip>
    ) : (
      <Tooltip title="Chỉ người tạo được cập nhật">
        <span className="icon-action-placeholder" aria-label="Chỉ xem">
          <EyeOutlined aria-hidden="true" /> <span className="muted">Chỉ xem</span>
        </span>
      </Tooltip>
    );

  return (
    <>
      <PageHeader
        title="Thông tin khách hàng"
        description="Tiếp nhận và lưu trữ thông tin khách hàng phục vụ dự án."
        extra={
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setEdit({})}>
            Thêm khách hàng
          </Button>
        }
      />
      <FilterToolbar
        values={params}
        onApply={setFilters}
        search={{ value: q, placeholder: "Mã, tên khách hàng hoặc số điện thoại", onSearch: (v) => setFilters({ q: v }) }}
      />
      <DataTable
        query={query}
        page={page}
        size={size}
        onPageChange={setPage}
        empty={
          q
            ? { filtered: true, title: "Không tìm thấy khách hàng phù hợp.", action: <Button onClick={() => setFilters({ q: undefined })}>Xóa từ khóa</Button> }
            : { title: "Chưa có khách hàng nào.", description: "Thêm khách hàng đầu tiên để bắt đầu tạo dự án." }
        }
        columns={[
          {
            title: "Khách hàng",
            dataIndex: "name",
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <strong>{v}</strong>
                <small>{r.code}</small>
              </span>
            ),
          },
          {
            title: "Người liên hệ",
            dataIndex: "contact_name",
            render: (v: string, r: Row) => (
              <span className="cell-stack">
                <span>{v}</span>
                {r.phone && <small>{r.phone}</small>}
              </span>
            ),
          },
          { title: "Email", dataIndex: "email", render: (v: string) => v || "—" },
          { title: "Địa chỉ", dataIndex: "address", ellipsis: true, width: 260, render: (v: string) => v || "—" },
          {
            title: <span className="sr-only">Thao tác</span>,
            key: "actions",
            fixed: "right" as const,
            width: 110,
            render: (_: any, r: Row) => <div className="action-cell">{editButton(r)}</div>,
          },
        ]}
        renderCard={(r) => (
          <>
            <div className="data-card__head">
              <div className="data-card__main">
                <span className="data-card__title">{r.name}</span>
                <span className="data-card__sub">{r.code}</span>
              </div>
              {canEdit(r) ? editButton(r) : <Badge tone="gray">Chỉ xem</Badge>}
            </div>
            <dl className="data-card__meta">
              <dt>Liên hệ</dt>
              <dd>{r.contact_name}</dd>
              {r.phone && (
                <>
                  <dt>Điện thoại</dt>
                  <dd>
                    <a href={`tel:${r.phone}`}>{r.phone}</a>
                  </dd>
                </>
              )}
              {r.email && (
                <>
                  <dt>Email</dt>
                  <dd>{r.email}</dd>
                </>
              )}
              {r.address && (
                <>
                  <dt>Địa chỉ</dt>
                  <dd>{r.address}</dd>
                </>
              )}
            </dl>
          </>
        )}
      />
      {edit && (
        <Editor
          title={edit.id ? "Cập nhật khách hàng" : "Khởi tạo khách hàng"}
          initial={edit}
          path={edit.id ? `/customers/${edit.id}` : "/customers"}
          success={edit.id ? "Cập nhật khách hàng thành công." : "Tạo khách hàng thành công."}
          method={edit.id ? "put" : "post"}
          onClose={() => setEdit(null)}
        >
          <GridRow gutter={16}>
            <Col xs={24} sm={12}>
              <Form.Item name="name" label="Tên khách hàng" rules={[{ required: true }, { max: 180 }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="contact_name" label="Người liên hệ" rules={[{ required: true }, { max: 150 }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item
                name="phone"
                label="Số điện thoại"
                rules={[{ pattern: /^[+0-9() .-]{8,30}$/, message: "Số điện thoại không hợp lệ" }]}
              >
                <Input inputMode="tel" />
              </Form.Item>
            </Col>
            <Col xs={24} sm={12}>
              <Form.Item name="email" label="Email" rules={[{ type: "email" }, { max: 150 }]}>
                <Input inputMode="email" />
              </Form.Item>
            </Col>
          </GridRow>
          <Form.Item name="address" label="Địa chỉ" rules={[{ max: 500 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="notes" label="Ghi chú" rules={[{ max: 2000 }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
        </Editor>
      )}
    </>
  );
}
