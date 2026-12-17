package com.vietmarket.controller;

import com.vietmarket.entity.OrderStatus;
import com.vietmarket.repository.OrderRepository;
import com.vietmarket.service.SupportTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/exports")
public class AdminExportController {
    private final OrderRepository orders;
    private final SupportTicketService support;

    @GetMapping("/sales.csv")
    public ResponseEntity<String> sales(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end) || start.plusDays(365).isBefore(end)) {
            return ResponseEntity.badRequest().body("Khoảng báo cáo phải từ 1 đến 366 ngày.");
        }
        var first = start.atStartOfDay();
        var last = end.plusDays(1).atStartOfDay();
        var out = new StringBuilder("Từ ngày,Đến ngày,Trạng thái,Số đơn,Doanh thu đơn hoàn tất\r\n");
        for (OrderStatus status : OrderStatus.values()) {
            out.append(start).append(',').append(end).append(',').append(status.name()).append(',')
                    .append(orders.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(status, first, last))
                    .append(',');
            if (status == OrderStatus.COMPLETED) out.append(orders.revenueInPeriod(first, last).toPlainString());
            out.append("\r\n");
        }
        return csv("vietmarket-doanh-thu.csv", out);
    }

    @GetMapping("/support.csv")
    public ResponseEntity<String> support() {
        var out = new StringBuilder("ID,Nhân viên,Yêu cầu đang mở,Đã xử lý,Điểm trung bình,Số đánh giá\r\n");
        for (var row : support.staffMetrics()) {
            out.append(row.id()).append(',').append(csvText(row.name())).append(',').append(row.open())
                    .append(',').append(row.resolved()).append(',')
                    .append(row.rating() == null ? "" : row.rating()).append(',').append(row.ratings()).append("\r\n");
        }
        return csv("vietmarket-hieu-suat-cskh.csv", out);
    }

    private String csvText(String value) {
        String clean = value.strip();
        if (!clean.isEmpty() && "=+-@".indexOf(clean.charAt(0)) >= 0) clean = "'" + clean;
        return "\"" + clean.replace("\"", "\"\"") + "\"";
    }

    private ResponseEntity<String> csv(String filename, StringBuilder content) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .cacheControl(CacheControl.noStore()).body("\ufeff" + content);
    }
}
