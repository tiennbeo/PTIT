package vn.pims.job;

import org.springframework.aop.support.AopUtils;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Danh sách handler đã đăng ký theo mã job. Giao diện chỉ hiển thị tên class từ đây; request không bao giờ
 * mang tên class và không có reflection theo dữ liệu nhập.
 */
@Component
public class JobRegistry {
    private final Map<String, ScheduledJobHandler> handlers = new HashMap<>();

    public JobRegistry(List<ScheduledJobHandler> list) {
        for (ScheduledJobHandler h : list) {
            if (handlers.put(h.code(), h) != null) throw new IllegalStateException("Trùng mã job: " + h.code());
        }
    }

    /** Handler của mã job, hoặc null nếu chưa đăng ký. */
    public ScheduledJobHandler handler(String code) {
        return handlers.get(code);
    }

    /** Tên class thực thi (không kèm package), hoặc null nếu chưa đăng ký. */
    public String className(String code) {
        ScheduledJobHandler h = handlers.get(code);
        return h == null ? null : AopUtils.getTargetClass(h).getSimpleName();
    }
}
