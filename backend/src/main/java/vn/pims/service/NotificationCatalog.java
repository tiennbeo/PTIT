package vn.pims.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Danh mục sự kiện thông báo và nhóm người nhận. ADMIN chỉ chọn được các nhóm người nhận hợp lệ với từng sự kiện.
 */
public final class NotificationCatalog {
    private NotificationCatalog() {
    }

    public enum Group {
        TASK_ASSIGNEE("Người được giao đầu việc", "Nhân viên nhận đầu việc vừa tạo."),
        NEW_MEMBER("Người vừa được đưa vào dự án", "Chỉ những người mới trở thành thành viên dự án trong lần giao Nhóm hoặc phân công đó."),
        PROJECT_MEMBERS("Thành viên dự án", "Trưởng nhóm phụ trách, nhân viên phụ trách dự án và nhân viên đang được giao đầu việc trong dự án."),
        TEAM_LEADER("Trưởng nhóm phụ trách", "Trưởng nhóm của Nhóm đang phụ trách dự án tại thời điểm phát sinh sự kiện."),
        WHOLE_TEAM("Toàn bộ Nhóm được giao", "Mọi tài khoản đang hoạt động của Nhóm, kể cả người chưa tham gia dự án, nếu có quyền xem nội dung."),
        DEPT_LEADERS("Ban lãnh đạo của Phòng", "Ban lãnh đạo của Phòng quản lý dự án.");

        public final String label, description;

        Group(String label, String description) {
            this.label = label;
            this.description = description;
        }
    }

    /** Kênh gửi. IN_APP là chuông trong ứng dụng; EMAIL và ZALO hiện chỉ mô phỏng (ghi nhật ký). */
    public enum Channel {
        IN_APP("Chuông thông báo", "Hiển thị trong ứng dụng, có bộ đếm chưa đọc."),
        EMAIL("Email", "Gửi tới địa chỉ email của tài khoản. Hiện chỉ mô phỏng, chưa gửi thật."),
        ZALO("Zalo", "Gửi tới định danh Zalo của tài khoản. Hiện chỉ mô phỏng, chưa xác minh khả năng nhận.");

        public final String label, description;

        Channel(String label, String description) {
            this.label = label;
            this.description = description;
        }

        /** Kênh ngoài ứng dụng: có công tắc chung và nhật ký riêng. */
        public boolean external() {
            return this != IN_APP;
        }
    }

    /** Trạng thái của một dòng nhật ký Email/Zalo. Chưa có trạng thái gửi thật. */
    public enum DeliveryStatus {
        SIMULATED("Mô phỏng"),
        SKIPPED("Bỏ qua");

        public final String label;

        DeliveryStatus(String label) {
            this.label = label;
        }
    }

    public enum Event {
        PROJECT_CREATED(
                "Tạo dự án", "Dự án mới",
                "Khi tạo dự án thành công. Dự án chưa xác định người nhận thì không có thông báo.",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_MEMBER_ADDED(
                "Thành viên mới của dự án", "Được thêm vào dự án",
                "Khi giao Nhóm hoặc thay đổi phân công làm phát sinh thành viên dự án mới.",
                Group.NEW_MEMBER, Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        TASK_CREATED(
                "Giao đầu việc", "Đầu việc mới",
                "Khi tạo và giao đầu việc thành công.",
                Group.TASK_ASSIGNEE, Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_REACHED_100(
                "Dự án đạt 100%", "Dự án chờ xác nhận",
                "Khi checklist hoàn thành toàn bộ và dự án chuyển sang chờ Trưởng nhóm xác nhận.",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_COMPLETED(
                "Xác nhận hoàn thành dự án", "Dự án hoàn thành",
                "Khi Trưởng nhóm xác nhận dự án hoàn thành.",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_DUE_SOON(
                "Dự án sắp đến hạn", "Dự án sắp đến hạn",
                "Job nhắc hạn gửi khi dự án còn đúng số ngày nhắc trước hạn (chỉnh được ở bên dưới).",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_DUE_TODAY(
                "Dự án đến hạn hôm nay", "Dự án đến hạn hôm nay",
                "Job nhắc hạn gửi vào ngày đến hạn của dự án.",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        PROJECT_OVERDUE(
                "Dự án quá hạn", "Dự án quá hạn",
                "Job nhắc hạn gửi một lần cho mỗi hạn khi dự án đã quá hạn.",
                Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        TASK_DUE_SOON(
                "Đầu việc sắp đến hạn", "Đầu việc sắp đến hạn",
                "Job nhắc hạn gửi khi đầu việc còn đúng số ngày nhắc trước hạn (chỉnh được ở bên dưới).",
                Group.TASK_ASSIGNEE, Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        TASK_DUE_TODAY(
                "Đầu việc đến hạn hôm nay", "Đầu việc đến hạn hôm nay",
                "Job nhắc hạn gửi vào ngày đến hạn của đầu việc.",
                Group.TASK_ASSIGNEE, Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        ),
        TASK_OVERDUE(
                "Đầu việc quá hạn", "Đầu việc quá hạn",
                "Job nhắc hạn gửi một lần cho mỗi hạn khi đầu việc đã quá hạn.",
                Group.TASK_ASSIGNEE, Group.PROJECT_MEMBERS, Group.TEAM_LEADER, Group.WHOLE_TEAM, Group.DEPT_LEADERS
        );

        public final String label, title, description;
        public final Set<Group> allowed;

        Event(String label, String title, String description, Group... allowed) {
            this.label = label;
            this.title = title;
            this.description = description;
            this.allowed = Collections.unmodifiableSet(EnumSet.copyOf(Arrays.asList(allowed)));
        }

        /** Sự kiện nhắc trước hạn: có cấu hình số ngày nhắc trước. */
        public boolean supportsLeadDays() {
            return name().endsWith("_DUE_SOON");
        }
    }
}
