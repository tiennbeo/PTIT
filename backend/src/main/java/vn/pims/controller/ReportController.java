package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.pims.model.Actor;
import vn.pims.service.ReportService;

import java.io.IOException;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reports;


    /** Báo cáo tổng hợp dự án (theo trạng thái, Nhóm, nhân viên, quá hạn, tiến độ trung bình) trong phạm vi quyền. Quyền REPORT_VIEW. */
    @GetMapping
    public Object report(
            @AuthenticationPrincipal Actor a,
            @RequestParam Map<String, String> filters
    ) {
        return reports.report(a, filters);
    }

    /** Xuất cùng báo cáo ra tệp Excel (.xlsx) theo bộ lọc hiện tại. Quyền REPORT_VIEW. */
    @GetMapping("/excel")
    public ResponseEntity<byte[]> excel(
            @AuthenticationPrincipal Actor a,
            @RequestParam Map<String, String> filters
    ) throws IOException {
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=pims-report.xlsx"
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(reports.excel(a, filters));
    }
}
