package vn.pims.service;

import vn.pims.service.NotificationCatalog.Channel;
import vn.pims.service.NotificationCatalog.DeliveryStatus;

/**
 * Điểm thay thế khi nối gửi thật cho kênh ngoài ứng dụng (SMTP, API Zalo...). Bản hiện tại chỉ có
 * {@link SimulatedChannelGateway}. Các service nghiệp vụ không biết đến lớp này: chúng chỉ phát sự kiện cho
 * {@link NotificationService}, nơi gọi {@link NotificationChannelService}.
 */
public interface ChannelGateway {
    /**
     * Xử lý một thông báo cho kênh đã có đích hợp lệ.
     *
     * @param target địa chỉ/định danh đầy đủ (không được ghi log hay lưu nguyên văn)
     * @return trạng thái để ghi nhật ký
     */
    DeliveryStatus deliver(Channel channel, String target, String title, String message);
}
