import { Button, Card, Progress } from "antd";
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  DownloadOutlined,
  ProjectOutlined,
  WarningOutlined,
} from "@ant-design/icons";
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { downloadReport } from "../../api/client";
import { useAuth } from "../../contexts/AuthContext";
import { useAction, useData, useFilters, useLoading, useViewport } from "../../hooks";
import { statuses } from "../../constants/labels";
import { chartPalette, colors } from "../../theme/tokens";
import { DashboardSkeleton, DataTable, EmptyState, PageHeader, QueryState, StatCard } from "../../components/common";
import { ProjectFilters } from "../../components/project";

export function Dashboard() {
  const { params, setFilters } = useFilters();
  // Chỉ gửi các bộ lọc báo cáo, không gửi page/size của URL.
  const { page: _p, size: _s, ...filters } = params;
  const query = useData("/reports", filters, true, { keepPrevious: true });
  const { user } = useAuth();
  const { run, busy } = useAction();
  const loading = useLoading();
  const { isMobile } = useViewport();
  const data = query.data || {};
  const statusData = Object.entries(data.statuses || {})
    .map(([key, value]) => ({ name: statuses[key], value: Number(value) }))
    .filter((d) => d.value > 0);
  const groupColumns = [
    { title: "Tên", dataIndex: "name", render: (v: string) => <strong>{v}</strong> },
    { title: "Tổng dự án", dataIndex: "total", align: "right" as const },
    { title: "Hoàn thành", dataIndex: "completed", align: "right" as const },
    {
      title: "Tiến độ trung bình",
      dataIndex: "averageProgress",
      render: (n: number) => <Progress percent={n} size="small" style={{ minWidth: 130 }} />,
    },
  ];
  const groupCard = (r: any) => (
    <>
      <div className="data-card__head">
        <div className="data-card__main">
          <span className="data-card__title">{r.name}</span>
          <span className="data-card__sub">
            {r.completed}/{r.total} dự án hoàn thành
          </span>
        </div>
      </div>
      <Progress percent={r.averageProgress} size="small" />
    </>
  );

  return (
    <>
      <PageHeader
        title={user?.role === "LEADER" ? "Tổng quan Phòng" : "Tổng quan Nhóm"}
        description="Tình hình triển khai và báo cáo tổng hợp trong phạm vi được phân quyền."
        extra={
          <Button
            type="primary"
            icon={<DownloadOutlined />}
            loading={busy}
            onClick={() =>
              run(
                // Xuất báo cáo có thể lâu: dùng lớp phủ để người dùng biết hệ thống đang xử lý.
                () => loading.run(() => downloadReport(filters), "Đang xuất báo cáo Excel..."),
                "Đã tải báo cáo Excel",
              )
            }
          >
            Xuất báo cáo Excel
          </Button>
        }
      />
      <ProjectFilters params={params} setFilters={setFilters} report />
      <p className="muted report-note">
        Bộ lọc thời gian áp dụng theo <strong>ngày bắt đầu dự án</strong>, bao gồm ngày đầu và ngày cuối.
      </p>
      <QueryState query={query} loading={<DashboardSkeleton />}>
        <div className="stat-grid">
          <StatCard label="Tổng dự án" value={data.total ?? 0} icon={<ProjectOutlined />} tone="blue" />
          <StatCard label="Đang thực hiện" value={data.statuses?.IN_PROGRESS ?? 0} icon={<ClockCircleOutlined />} tone="cyan" />
          <StatCard label="Hoàn thành" value={data.statuses?.COMPLETED ?? 0} icon={<CheckCircleOutlined />} tone="green" />
          <StatCard label="Quá hạn" value={data.overdue ?? 0} icon={<WarningOutlined />} tone="red" />
        </div>
        <div className="dashboard-grid">
          <Card title="Phân bố trạng thái" extra={<span className="muted">{data.total || 0} dự án</span>}>
            {statusData.length ? (
              <div className="chart">
                <ResponsiveContainer width="100%" height={260}>
                  <PieChart>
                    <Pie data={statusData} dataKey="value" nameKey="name" innerRadius={60} outerRadius={92} paddingAngle={3}>
                      {statusData.map((d) => (
                        <Cell key={d.name} fill={chartPalette[Object.values(statuses).indexOf(d.name)] || colors.royal} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            ) : (
              <EmptyState compact title="Chưa có dự án trong phạm vi lọc." />
            )}
          </Card>
          <Card title="Tiến độ theo Nhóm">
            {data.byTeam?.length ? (
              <ResponsiveContainer width="100%" height={Math.max(220, data.byTeam.length * 44)}>
                <BarChart data={data.byTeam} layout="vertical" margin={{ left: 8, right: 24 }}>
                  <CartesianGrid strokeDasharray="3 3" horizontal={false} stroke={colors.border} />
                  <XAxis type="number" domain={[0, 100]} unit="%" tick={{ fontSize: 12, fill: colors.text2 }} />
                  <YAxis type="category" dataKey="name" width={isMobile ? 96 : 130} tick={{ fontSize: 12, fill: colors.text }} />
                  <Tooltip formatter={(value: number) => [`${value}%`, "Tiến độ trung bình"]} />
                  <Bar dataKey="averageProgress" fill={colors.royal} radius={[0, 6, 6, 0]} maxBarSize={24} />
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <EmptyState compact title="Chưa có dữ liệu theo Nhóm." />
            )}
          </Card>
        </div>
        <div className="dashboard-grid dashboard-grid--even">
          <div className="stat-grid" style={{ gridTemplateColumns: "repeat(2, minmax(0, 1fr))" }}>
            <StatCard label="Tiến độ trung bình" value={Number(data.averageProgress || 0).toFixed(1)} suffix="%" tone="purple" />
            <StatCard label="Tỷ lệ hoàn thành" value={Number(data.completionRate || 0).toFixed(1)} suffix="%" tone="green" />
          </div>
          <Card size="small" title="Lưu ý số liệu">
            <p className="muted" style={{ margin: 0 }}>
              Tiến độ trung bình và tỷ lệ hoàn thành không tính dự án đã hủy hoặc đã xóa. Quá hạn tính theo hạn hoàn thành
              và ngày hiện tại tại Việt Nam; một dự án đang thực hiện có thể đồng thời quá hạn.
            </p>
          </Card>
        </div>
        <h2 className="section-title">Báo cáo theo Nhóm</h2>
        <DataTable rowKey="id" rows={data.byTeam || []} columns={groupColumns} renderCard={groupCard} empty={{ title: "Chưa có dữ liệu theo Nhóm." }} />
        <h2 className="section-title">Báo cáo theo Nhân viên</h2>
        <DataTable rowKey="id" rows={data.byEmployee || []} columns={groupColumns} renderCard={groupCard} empty={{ title: "Chưa có dữ liệu theo nhân viên." }} />
      </QueryState>
    </>
  );
}
