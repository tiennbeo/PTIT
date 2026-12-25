package vn.pims.service;

import lombok.Getter;
import vn.pims.service.NotificationCatalog.Channel;
import vn.pims.service.NotificationCatalog.DeliveryStatus;

/**
 * Số thông báo đã tạo theo kênh trong một lần phát sự kiện (một lần phát có thể tạo nhiều thông báo cho nhiều người nhận).
 * Dùng để job báo số liệu; luồng nghiệp vụ không cần.
 */
@Getter
public final class DispatchResult {
    static final DispatchResult EMPTY = new DispatchResult();

    private int recipients, inApp, emailSimulated, emailSkipped, zaloSimulated, zaloSkipped;

    void recipient() {
        recipients++;
    }

    void inApp() {
        inApp++;
    }

    void external(Channel channel, DeliveryStatus status) {
        if (status == null) return;
        boolean sim = status == DeliveryStatus.SIMULATED;
        if (channel == Channel.EMAIL) {
            if (sim) emailSimulated++;
            else emailSkipped++;
        } else if (channel == Channel.ZALO) {
            if (sim) zaloSimulated++;
            else zaloSkipped++;
        }
    }
}
