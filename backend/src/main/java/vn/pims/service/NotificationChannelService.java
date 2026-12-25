package vn.pims.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.NotificationDelivery;
import vn.pims.entity.User;
import vn.pims.model.Actor;
import vn.pims.repository.NotificationDeliveryRepository;
import vn.pims.repository.spec.DeliverySpecs;
import vn.pims.service.NotificationCatalog.Channel;
import vn.pims.service.NotificationCatalog.DeliveryStatus;
import vn.pims.service.NotificationCatalog.Event;
import vn.pims.util.Paging;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

/**
 * Xử lý thông báo cho kênh EMAIL/ZALO: xác định đích từ hồ sơ tài khoản, gọi {@link ChannelGateway} (hiện là mô phỏng)
 * và ghi nhật ký cùng giao dịch với thao tác nghiệp vụ. Thiếu thông tin nhận chỉ tạo dòng SKIPPED, không ném lỗi.
 * Tập người nhận, quyền xem nội dung và nội dung do {@link NotificationService} quyết định trước khi gọi vào đây.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class NotificationChannelService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final NotificationDeliveryRepository deliveries;
    private final ChannelGateway gateway;
    private final Lookups lookups;

    /**
     * Ghi nhật ký cho một người nhận và một kênh ngoài ứng dụng; bỏ qua nếu lần phát sinh này đã có dòng.
     *
     * @param jobRunId lượt chạy job tạo ra dòng này (null nếu do thao tác nghiệp vụ)
     * @return trạng thái đã ghi, hoặc null nếu dòng đã tồn tại (xử lý lặp)
     */
    public DeliveryStatus deliver(
            Channel channel,
            Event event,
            String dedupKey,
            User recipient,
            Long projectId,
            Long taskId,
            String title,
            String message,
            Long jobRunId
    ) {
        if (deliveries.existsByDedupKeyAndChannelAndRecipientId(dedupKey, channel.name(), recipient.getId())) return null;
        String target = channel == Channel.EMAIL ? recipient.getEmail() : recipient.getZaloId();
        String reason = reasonMissing(channel, target);
        DeliveryStatus status = DeliveryStatus.SKIPPED;
        if (reason == null) status = gateway.deliver(channel, target.trim(), title, message);
        NotificationDelivery d = new NotificationDelivery();
        d.setDedupKey(dedupKey);
        d.setEventCode(event.name());
        d.setChannel(channel.name());
        d.setRecipientId(recipient.getId());
        d.setProjectId(projectId);
        d.setTaskId(taskId);
        d.setJobRunId(jobRunId);
        d.setTargetMasked(reason == null ? mask(channel, target.trim()) : null);
        d.setTitle(title);
        d.setMessage(message);
        d.setStatus(status.name());
        d.setSkipReason(status == DeliveryStatus.SKIPPED ? (reason == null ? "Kênh không xử lý được thông báo" : reason) : null);
        deliveries.save(d);
        log.info("Nhật ký {} sự kiện {} cho user {}: {}", channel, event, recipient.getId(), status);
        return status;
    }

    private static String reasonMissing(Channel channel, String target) {
        if (target == null || target.trim().isEmpty())
            return channel == Channel.EMAIL ? "Tài khoản chưa có địa chỉ email" : "Tài khoản chưa có định danh Zalo";
        if (channel == Channel.EMAIL && !EMAIL.matcher(target.trim()).matches()) return "Địa chỉ email không hợp lệ";
        return null;
    }

    /** Che một phần: email "a***@domain", Zalo "***" + 3 ký tự cuối. */
    static String mask(Channel channel, String target) {
        if (channel == Channel.EMAIL) {
            int at = target.indexOf('@');
            return target.substring(0, Math.min(1, at)) + "***" + target.substring(at);
        }
        return "***" + target.substring(Math.max(0, target.length() - 3));
    }

    // ---------- Xem nhật ký (ADMIN) ----------

    /** Nhật ký Email/Zalo, mới nhất trước; lọc theo kênh, sự kiện, trạng thái, khoảng ngày; phân trang phía server. */
    @Transactional(readOnly = true)
    public Object list(Actor a, Map<String, String> f, int page, int size) {
        a.need("NOTIFICATION_LOG_VIEW");
        String channel = f.getOrDefault("channel", ""), event = f.getOrDefault("event", ""), status = f.getOrDefault("status", "");
        if (!channel.isEmpty()) {
            Channel c = enumOf(Channel.class, channel, "Kênh không hợp lệ");
            require(c.external(), 400, "Kênh không hợp lệ");
        }
        if (!event.isEmpty()) enumOf(Event.class, event, "Sự kiện không hợp lệ");
        if (!status.isEmpty()) enumOf(DeliveryStatus.class, status, "Trạng thái không hợp lệ");
        LocalDate from = date(f.get("from")), to = date(f.get("to"));
        String run = f.getOrDefault("run", "");
        Long runId = run.isEmpty() ? null : Long.parseLong(run);
        if (from != null && to != null) require(!from.isAfter(to), 400, "Khoảng ngày không hợp lệ");
        Page<NotificationDelivery> result = deliveries.findAll(
                DeliverySpecs.filter(channel, event, status, from, to, runId),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"))
        );
        Lookups.Builder nb = lookups.builder();
        result.getContent().forEach(d -> nb.user(d.getRecipientId()).project(d.getProjectId()));
        Lookup names = nb.build();
        List<Map<String, Object>> items = result.getContent().stream().map(d -> view(d, names)).collect(Collectors.toList());
        return Paging.result(items, result.getTotalElements(), page, size);
    }

    private static Map<String, Object> view(NotificationDelivery d, Lookup l) {
        Event e = Event.valueOf(d.getEventCode());
        vn.pims.entity.Project p = l.project(d.getProjectId());
        return params(
                "id", d.getId(),
                "event_code", d.getEventCode(),
                "event_label", e.label,
                "channel", d.getChannel(),
                "recipient_id", d.getRecipientId(),
                "recipient_name", l.user(d.getRecipientId()),
                "project_id", d.getProjectId(),
                "project_name", p == null ? null : p.getName(),
                "task_id", d.getTaskId(),
                "target_masked", d.getTargetMasked(),
                "title", d.getTitle(),
                "message", d.getMessage(),
                "status", d.getStatus(),
                "skip_reason", d.getSkipReason(),
                "job_run_id", d.getJobRunId(),
                "created_at", Views.ts(d.getCreatedAt())
        );
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String value, String error) {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new vn.pims.exception.ApiError(400, error);
        }
    }

    private static LocalDate date(String v) {
        return v == null || v.isEmpty() ? null : LocalDate.parse(v);
    }
}
