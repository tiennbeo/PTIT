package vn.pims.service;

import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import vn.pims.model.Actor;
import vn.pims.util.Maps;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ProjectService projects;


    public Map<String, Object> summary(List<Map<String, Object>> rows) {
        Map<String, Long> status = new LinkedHashMap<>();
        for (String s : Arrays.asList(
                "NOT_STARTED",
                "IN_PROGRESS",
                "PENDING_REVIEW",
                "COMPLETED",
                "CANCELLED"
        ))
            status.put(s, 0L);
        long overdue = 0, sum = 0, count = 0;
        Map<String, long[]> teams = new LinkedHashMap<>(), users =
                new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            String s = (String) r.get("status");
            status.put(s, status.get(s) + 1);
            if (Boolean.TRUE.equals(r.get("overdue"))) overdue++;
            if (!s.equals("CANCELLED")) {
                sum += ((Number) r.get("progress")).longValue();
                count++;
            }
            add(teams, r.get("team_name"), r, "team_id");
            add(users, r.get("assignee_name"), r, "assignee_id");
        }
        return Maps.params(
                "total",
                rows.size(),
                "statuses",
                status,
                "overdue",
                overdue,
                "averageProgress",
                count == 0 ? 0 : Math.round((sum * 100.0) / count) / 100.0,
                "completionRate",
                count == 0
                        ? 0
                        : Math.round((status.get("COMPLETED") * 10000.0) / count) / 100.0,
                "byTeam",
                groups(teams),
                "byEmployee",
                groups(users)
        );
    }

    private void add(
            Map<String, long[]> groups,
            Object name,
            Map<String, Object> row,
            String field
    ) {
        String n =
                Maps.id(row, field) +
                        "|" +
                        (name == null ? "Chưa phân công" : name.toString());
        long[] g = groups.computeIfAbsent(n, k -> new long[4]);
        g[0]++;
        if (!row.get("status").equals("CANCELLED")) {
            g[1] += ((Number) row.get("progress")).longValue();
            g[2]++;
        }
        if (row.get("status").equals("COMPLETED")) g[3]++;
    }

    private List<Object> groups(Map<String, long[]> groups) {
        List<Object> result = new ArrayList<>();
        groups.forEach((n, g) ->
                result.add(
                        Maps.params(
                                "id",
                                Long.parseLong(n.substring(0, n.indexOf('|'))),
                                "name",
                                n.substring(n.indexOf('|') + 1),
                                "total",
                                g[0],
                                "averageProgress",
                                g[2] == 0 ? 0 : Math.round((g[1] * 100.0) / g[2]) / 100.0,
                                "completed",
                                g[3]
                        )
                )
        );
        return result;
    }

    public Object report(Actor a, Map<String, String> filters) {
        return summary(projects.reportRows(a, filters));
    }

    public byte[] excel(Actor a, Map<String, String> filters) throws IOException {
        List<Map<String, Object>> rows = projects.reportRows(a, filters);
        Map<String, Object> s = summary(rows);
        try (
                Workbook wb = new XSSFWorkbook();
                ByteArrayOutputStream out = new ByteArrayOutputStream()
        ) {
            CellStyle header = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            header.setFont(font);
            header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Sheet overview = wb.createSheet("Tong quan");
            row(overview, 0, "BÁO CÁO THÔNG TIN DỰ ÁN PIMs");
            row(overview, 1, "Thời gian xuất (UTC)", Instant.now().toString());
            row(overview, 2, "Bộ lọc (theo ngày bắt đầu)", filters.toString());
            row(overview, 4, "Chỉ tiêu", "Giá trị");
            row(overview, 5, "Tổng dự án", s.get("total"));
            row(overview, 6, "Quá hạn", s.get("overdue"));
            row(overview, 7, "Tiến độ trung bình (%)", s.get("averageProgress"));
            row(overview, 8, "Tỷ lệ hoàn thành (%)", s.get("completionRate"));
            int n = 10;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) s.get("statuses")).entrySet())
                row(
                        overview,
                        n++,
                        e.getKey(),
                        e.getValue()
                );
            style(overview, 4, header, 2);
            Sheet detail = wb.createSheet("Chi tiet");
            String[] fields = {
                    "code",
                    "name",
                    "customer_name",
                    "department_name",
                    "team_name",
                    "assignee_name",
                    "start_date",
                    "due_date",
                    "priority",
                    "status",
                    "progress",
                    "overdue",
            };
            row(
                    detail,
                    0,
                    "Mã",
                    "Tên dự án",
                    "Khách hàng",
                    "Phòng",
                    "Nhóm",
                    "Nhân viên",
                    "Ngày bắt đầu",
                    "Hạn hoàn thành",
                    "Ưu tiên",
                    "Trạng thái",
                    "Tiến độ (%)",
                    "Quá hạn"
            );
            int index = 1;
            for (Map<String, Object> r : rows) {
                Object[] values = new Object[fields.length];
                for (int i = 0; i < fields.length; i++) {
                    Object v = r.get(fields[i]);
                    if (fields[i].endsWith("date") && v != null) v =
                            java.time.LocalDate.parse(v.toString()).format(
                                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
                            );
                    values[i] = v;
                }
                row(detail, index++, values);
            }
            style(detail, 0, header, fields.length);
            detail.createFreezePane(0, 1);
            detail.setAutoFilter(
                    new org.apache.poi.ss.util.CellRangeAddress(
                            0,
                            Math.max(0, index - 1),
                            0,
                            fields.length - 1
                    )
            );
            for (Sheet sheet : wb)
                for (
                        int i = 0;
                        i < (sheet == detail ? fields.length : 2);
                        i++
                ) {
                    sheet.autoSizeColumn(i);
                    sheet.setColumnWidth(i, Math.min(18000, sheet.getColumnWidth(i) + 512));
                }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private void row(Sheet sheet, int n, Object... values) {
        Row r = sheet.createRow(n);
        for (int i = 0; i < values.length; i++) {
            Cell c = r.createCell(i);
            Object v = values[i];
            if (v instanceof Number) c.setCellValue(((Number) v).doubleValue());
            else if (v instanceof Boolean) c.setCellValue(
                    (Boolean) v ? "Có" : "Không"
            );
            else c.setCellValue(v == null ? "" : v.toString());
        }
    }

    private void style(Sheet sheet, int row, CellStyle style, int cols) {
        for (int i = 0; i < cols; i++)
            sheet
                    .getRow(row)
                    .getCell(i)
                    .setCellStyle(style);
    }
}
