package vn.pims.service;

import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import vn.pims.service.NotificationCatalog.Channel;
import vn.pims.service.NotificationCatalog.DeliveryStatus;

/**
 * Mô phỏng: không gọi SMTP hay API Zalo, không trả trạng thái gửi thật. Kết quả chỉ là lịch sử kiểm tra cấu hình
 * và không được dùng để tự động gửi lại khi sau này bật gửi thật.
 */
@Log4j2
@Component
public class SimulatedChannelGateway implements ChannelGateway {
    @Override
    public DeliveryStatus deliver(Channel channel, String target, String title, String message) {
        log.info("[Mô phỏng {}] không gửi thật: \"{}\"", channel, title);
        return DeliveryStatus.SIMULATED;
    }
}
