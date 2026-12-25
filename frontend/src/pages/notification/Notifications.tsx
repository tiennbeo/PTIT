import { Button, Segmented } from "antd";
import { CheckOutlined } from "@ant-design/icons";
import type { Row } from "../../types";
import { useData, useFilters } from "../../hooks";
import { date } from "../../utils/format";
import { Badge, DataTable, PageHeader } from "../../components/common";
import { NotificationItem } from "../../components/notification/NotificationItem";
import { useNotificationActions } from "../../components/notification/useNotificationActions";
import { notify } from "../../services/notify";

/** Danh sách đầy đủ thông báo của tôi, phân trang phía server, lọc chưa đọc. */
export function Notifications() {
  const { params, page, size, setFilter, setPage } = useFilters();
  const unread = params.unread === "true";
  const query = useData("/notifications", { unread, page, size }, true, { keepPrevious: true });
  const { open, markAll } = useNotificationActions();

  const columns = [
    {
      title: "Thông báo",
      dataIndex: "title",
      render: (_: string, r: Row) => (
        <span className="cell-stack notification-cell">
          <strong>{r.title}</strong>
          <span>{r.message}</span>
        </span>
      ),
    },
    { title: "Dự án", dataIndex: "project_name", render: (v: string) => <span className="notification-cell notification-cell--narrow">{v}</span> },
    { title: "Thời gian", dataIndex: "created_at", width: 160, render: (v: string) => <span className="muted">{date(v, true)}</span> },
    {
      title: "Trạng thái",
      dataIndex: "read",
      width: 120,
      render: (v: boolean) => <Badge tone={v ? "gray" : "blue"}>{v ? "Đã đọc" : "Chưa đọc"}</Badge>,
    },
  ];

  return (
    <>
      <PageHeader
        title="Thông báo"
        description="Thông báo về dự án và đầu việc bạn được phép xem."
        extra={
          <Button
            className="notification-page__markall"
            icon={<CheckOutlined />}
            onClick={async () => {
              if (await markAll()) notify.success("Đã đánh dấu tất cả thông báo là đã đọc.");
            }}
          >
            Đánh dấu tất cả đã đọc
          </Button>
        }
      />
      <div className="view-switch notification-page__filter">
        <span className="muted">{query.data?.totalElements ?? 0} thông báo</span>
        <Segmented
          className="notification-page__segmented"
          value={unread ? "unread" : "all"}
          options={[
            { value: "all", label: "Tất cả" },
            { value: "unread", label: "Chưa đọc" },
          ]}
          onChange={(v) => setFilter("unread", v === "unread" ? "true" : undefined)}
        />
      </div>
      <DataTable
        query={query}
        columns={columns}
        page={page}
        size={size}
        onPageChange={setPage}
        tableProps={{
          onRow: (r) => ({ onClick: () => open(r), style: { cursor: "pointer", fontWeight: r.read ? 400 : 500 } }),
        }}
        renderCard={(r) => <NotificationItem item={r} onClick={() => open(r)} />}
        empty={{ title: unread ? "Bạn không có thông báo chưa đọc." : "Bạn chưa có thông báo nào." }}
      />
    </>
  );
}
