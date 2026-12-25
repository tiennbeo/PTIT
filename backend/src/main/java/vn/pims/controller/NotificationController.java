package vn.pims.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.model.Actor;
import vn.pims.service.NotificationChannelService;
import vn.pims.service.NotificationService;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    private final NotificationChannelService channels;

    /** Thông báo của tôi (chỉ những thông báo còn quyền xem), mới nhất trước; unread=true chỉ lấy chưa đọc; phân trang phía server. */
    @GetMapping("/notifications")
    public Object list(
            @AuthenticationPrincipal Actor a,
            @RequestParam(defaultValue = "false") boolean unread,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.list(a, unread, page, size);
    }

    /** Số thông báo chưa đọc của tôi (cho chuông ở header). */
    @GetMapping("/notifications/unread-count")
    public Object unreadCount(@AuthenticationPrincipal Actor a) {
        return service.unreadCount(a);
    }

    /** Đánh dấu một thông báo của tôi đã đọc; gọi lại nhiều lần vẫn thành công. */
    @PostMapping("/notifications/{id}/read")
    public Object read(@AuthenticationPrincipal Actor a, @PathVariable long id) {
        return service.markRead(a, id);
    }

    /** Đánh dấu mọi thông báo của tôi đã đọc. */
    @PostMapping("/notifications/read-all")
    public Object readAll(@AuthenticationPrincipal Actor a) {
        return service.markAllRead(a);
    }

    /** Cấu hình thông báo theo sự kiện: bật/tắt và nhóm người nhận. Quyền NOTIFICATION_MANAGE. */
    @GetMapping("/notification-rules")
    public Object rules(@AuthenticationPrincipal Actor a) {
        return service.rules(a);
    }

    /** Lưu cấu hình một sự kiện; áp dụng cho các lần phát sinh sau. Quyền NOTIFICATION_MANAGE. */
    @PutMapping("/notification-rules/{code}")
    public Object updateRule(
            @AuthenticationPrincipal Actor a,
            @PathVariable String code,
            @RequestBody Map<String, Object> b
    ) {
        return service.updateRule(a, code, b);
    }

    /** Bật/tắt chung kênh EMAIL hoặc ZALO (chế độ mô phỏng). Quyền NOTIFICATION_MANAGE. */
    @PutMapping("/notification-channels/{channel}")
    public Object updateChannel(
            @AuthenticationPrincipal Actor a,
            @PathVariable String channel,
            @RequestBody Map<String, Object> b
    ) {
        return service.updateChannel(a, channel, b);
    }

    /** Nhật ký Email/Zalo (mô phỏng): lọc theo kênh, sự kiện, trạng thái, khoảng ngày; phân trang phía server. Quyền NOTIFICATION_LOG_VIEW. */
    @GetMapping("/notification-deliveries")
    public Object deliveries(
            @AuthenticationPrincipal Actor a,
            @RequestParam Map<String, String> filters,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return channels.list(a, filters, page, size);
    }
}
