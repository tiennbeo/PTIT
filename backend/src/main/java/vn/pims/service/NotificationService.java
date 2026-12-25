package vn.pims.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.entity.*;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.repository.*;
import vn.pims.repository.spec.NotificationSpecs;
import vn.pims.service.NotificationCatalog.Channel;
import vn.pims.service.NotificationCatalog.Event;
import vn.pims.service.NotificationCatalog.Group;
import vn.pims.util.Paging;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static vn.pims.exception.ApiError.found;
import static vn.pims.exception.ApiError.require;
import static vn.pims.util.Maps.params;

/**
 * Thông báo trong ứng dụng. Các phương thức phát thông báo được gọi từ service nghiệp vụ và chạy trong
 * cùng giao dịch, nên thao tác bị rollback không để lại thông báo.
 * Thông báo lưu liên kết bằng ID (recipientId, projectId, taskId, actorId); tài khoản người nhận được kiểm tra
 * ở đây trước khi ghi, không dựa vào khóa ngoại.
 */
@Log4j2
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final NotificationRuleRepository rules;
    private final NotificationRuleRecipientRepository ruleRecipients;
    private final NotificationRuleChannelRepository ruleChannels;
    private final NotificationChannelSettingRepository channelSettings;
    private final NotificationChannelService channelService;
    private final UserRepository users;
    private final ProjectTaskRepository taskRepo;
    private final RolePermissionRepository rolePermissions;
    private final Lookups lookups;
    private final Audit audit;

    // ---------- API người dùng: chỉ thao tác trên thông báo của chính mình ----------

    /** Danh sách thông báo còn quyền xem, mới nhất trước, phân trang phía server. */
    @Transactional(readOnly = true)
    public Object list(Actor a, boolean unreadOnly, int page, int size) {
        Page<Notification> result = notifications.findAll(
                NotificationSpecs.visibleTo(a, unreadOnly),
                PageRequest.of(Paging.page(page), Paging.size(size), Sort.by(Sort.Direction.DESC, "id"))
        );
        Lookup names = lookups.forNotifications(result.getContent());
        return Paging.result(
                result.getContent().stream().map(n -> Views.notification(n, names)).collect(Collectors.toList()),
                result.getTotalElements(),
                page,
                size
        );
    }

    @Transactional(readOnly = true)
    public Object unreadCount(Actor a) {
        return params("count", notifications.count(NotificationSpecs.visibleTo(a, true)));
    }

    /** Đánh dấu đã đọc: chỉ cập nhật thời điểm đọc và chỉ với thông báo có recipientId là người đăng nhập; gọi lại vẫn nhất quán. */
    @Transactional
    public Object markRead(Actor a, long id) {
        Notification n = found(notifications.findByIdAndRecipientId(id, a.id));
        require(Objects.equals(n.getRecipientId(), a.id), 404, ApiError.NOT_FOUND);
        if (n.getReadAt() == null) n.setReadAt(OffsetDateTime.now());
        return params("id", n.getId(), "read", true, "read_at", Views.ts(n.getReadAt()));
    }

    @Transactional
    public Object markAllRead(Actor a) {
        return params("updated", notifications.markAllRead(a.id, OffsetDateTime.now()));
    }

    // ---------- API quản trị: cấu hình người nhận theo sự kiện ----------

    @Transactional(readOnly = true)
    public Object rules(Actor a) {
        a.need("NOTIFICATION_MANAGE");
        Map<String, NotificationRule> byCode = rules.findAll().stream()
                .collect(Collectors.toMap(NotificationRule::getEventCode, r -> r));
        Map<String, Set<String>> groupsByEvent = new HashMap<>();
        for (NotificationRuleRecipient r : ruleRecipients.findAll())
            groupsByEvent.computeIfAbsent(r.getEventCode(), k -> new HashSet<>()).add(r.getRecipientGroup());
        Map<String, Set<String>> channelsByEvent = new HashMap<>();
        for (NotificationRuleChannel c : ruleChannels.findAll())
            channelsByEvent.computeIfAbsent(c.getEventCode(), k -> new HashSet<>()).add(c.getChannel());
        Map<String, Boolean> globalOn = globalChannelState();
        List<Map<String, Object>> events = new ArrayList<>();
        for (Event e : Event.values()) {
            NotificationRule r = byCode.get(e.name());
            Set<String> selected = groupsByEvent.getOrDefault(e.name(), Collections.emptySet());
            List<String> recipients = new ArrayList<>();
            for (Group g : Group.values()) if (selected.contains(g.name())) recipients.add(g.name());
            Set<String> chosen = channelsByEvent.getOrDefault(e.name(), Collections.emptySet());
            List<String> channels = new ArrayList<>();
            for (Channel c : Channel.values()) if (chosen.contains(c.name())) channels.add(c.name());
            events.add(params(
                    "code", e.name(),
                    "label", e.label,
                    "description", e.description,
                    "enabled", r != null && Boolean.TRUE.equals(r.getEnabled()),
                    "recipients", recipients,
                    "channels", channels,
                    "supports_lead_days", e.supportsLeadDays(),
                    "lead_days", e.supportsLeadDays() ? (r == null ? 2 : r.getLeadDays()) : null,
                    "allowed", e.allowed.stream().map(Enum::name).collect(Collectors.toList()),
                    "updated_at", r == null ? null : Views.ts(r.getUpdatedAt())
            ));
        }
        List<Map<String, Object>> groups = Arrays.stream(Group.values())
                .map(g -> params("code", g.name(), "label", g.label, "description", g.description))
                .collect(Collectors.toList());
        List<Map<String, Object>> channelCatalog = Arrays.stream(Channel.values())
                .map(c -> params(
                        "code", c.name(),
                        "label", c.label,
                        "description", c.description,
                        "external", c.external(),
                        // IN_APP luôn bật; EMAIL/ZALO theo công tắc chung. mode: kênh ngoài chỉ mô phỏng ở bản này.
                        "enabled", !c.external() || Boolean.TRUE.equals(globalOn.get(c.name())),
                        "mode", c.external() ? "SIMULATED" : "LIVE"
                ))
                .collect(Collectors.toList());
        return params("events", events, "groups", groups, "channels", channelCatalog);
    }

    /** Trạng thái bật/tắt chung của EMAIL và ZALO (thiếu dòng cấu hình = tắt). */
    private Map<String, Boolean> globalChannelState() {
        Map<String, Boolean> m = new HashMap<>();
        for (NotificationChannelSetting c : channelSettings.findAll()) m.put(c.getChannel(), Boolean.TRUE.equals(c.getEnabled()));
        return m;
    }

    /** Bật/tắt chung kênh EMAIL hoặc ZALO. IN_APP không có công tắc chung. Áp dụng cho các lần phát sinh sau. */
    @Transactional
    public Object updateChannel(Actor a, String code, Map<String, Object> b) {
        a.need("NOTIFICATION_MANAGE");
        Channel channel = channelOf(code);
        require(channel.external(), 400, "Kênh này không có công tắc chung");
        require(b.get("enabled") instanceof Boolean, 400, "Cần chọn bật hoặc tắt kênh");
        boolean enabled = (Boolean) b.get("enabled");
        NotificationChannelSetting c = channelSettings.lockByChannel(channel.name()).orElseGet(() -> {
            NotificationChannelSetting x = new NotificationChannelSetting();
            x.setChannel(channel.name());
            return x;
        });
        c.setEnabled(enabled);
        c.setUpdatedById(a.id);
        c.setUpdatedAt(OffsetDateTime.now());
        channelSettings.saveAndFlush(c);
        audit.log(a, "UPDATE_NOTIFICATION_CHANNEL", "NOTIFICATION_CHANNEL", 0, channel + ": " + (enabled ? "bật (mô phỏng)" : "tắt"));
        return params("channel", channel.name(), "enabled", enabled);
    }

    private static Channel channelOf(String code) {
        try {
            return Channel.valueOf(code);
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, "Kênh thông báo không hợp lệ");
        }
    }

    /** Lưu cấu hình một sự kiện; áp dụng cho các lần phát sinh sau khi lưu. */
    @Transactional
    public Object updateRule(Actor a, String code, Map<String, Object> b) {
        a.need("NOTIFICATION_MANAGE");
        Event event;
        try {
            event = Event.valueOf(code);
        } catch (IllegalArgumentException e) {
            throw new ApiError(404, "Không tìm thấy sự kiện thông báo");
        }
        require(b.get("enabled") instanceof Boolean, 400, "Cần chọn bật hoặc tắt sự kiện");
        require(b.get("recipients") instanceof List, 400, "Danh sách nhóm người nhận không hợp lệ");
        boolean enabled = (Boolean) b.get("enabled");
        Set<String> groups = new LinkedHashSet<>();
        for (Object o : (List<?>) b.get("recipients")) {
            require(o instanceof String, 400, "Nhóm người nhận không hợp lệ");
            Group g;
            try {
                g = Group.valueOf((String) o);
            } catch (IllegalArgumentException e) {
                throw new ApiError(400, "Nhóm người nhận không tồn tại");
            }
            require(event.allowed.contains(g), 400, "Nhóm \"" + g.label + "\" không áp dụng cho sự kiện này");
            groups.add(g.name());
        }
        require(!enabled || !groups.isEmpty(), 400, "Chọn ít nhất một nhóm người nhận hoặc tắt sự kiện");
        // Số ngày nhắc trước hạn: chỉ cho sự kiện *_DUE_SOON; không gửi lên thì giữ giá trị cũ.
        Integer leadDays = null;
        if (b.get("lead_days") != null) {
            require(event.supportsLeadDays(), 400, "Sự kiện này không có số ngày nhắc trước hạn");
            try {
                long v = Long.parseLong(String.valueOf(b.get("lead_days")));
                require(v >= 1 && v <= 30, 400, "Số ngày nhắc trước hạn từ 1 đến 30");
                leadDays = (int) v;
            } catch (NumberFormatException e) {
                throw new ApiError(400, "Số ngày nhắc trước hạn không hợp lệ");
            }
        }
        // Kênh: không gửi lên thì giữ cấu hình cũ (tương thích client cũ); gửi lên thì thay toàn bộ.
        Set<String> channels = null;
        if (b.containsKey("channels")) {
            require(b.get("channels") instanceof List, 400, "Danh sách kênh không hợp lệ");
            channels = new LinkedHashSet<>();
            for (Object o : (List<?>) b.get("channels")) {
                require(o instanceof String, 400, "Kênh thông báo không hợp lệ");
                channels.add(channelOf((String) o).name());
            }
            require(!enabled || !channels.isEmpty(), 400, "Chọn ít nhất một kênh hoặc tắt sự kiện");
        }
        NotificationRule r = rules.lockByCode(code).orElseGet(() -> {
            NotificationRule x = new NotificationRule();
            x.setEventCode(code);
            return x;
        });
        r.setEnabled(enabled);
        if (leadDays != null) r.setLeadDays(leadDays);
        r.setUpdatedById(a.id);
        r.setUpdatedAt(OffsetDateTime.now());
        rules.saveAndFlush(r);
        // Thay toàn bộ liên kết sự kiện - nhóm người nhận (hàng quy tắc đã khóa).
        ruleRecipients.deleteByEventCode(code);
        List<NotificationRuleRecipient> rows = new ArrayList<>();
        for (String g : groups) {
            NotificationRuleRecipient x = new NotificationRuleRecipient();
            x.setEventCode(code);
            x.setRecipientGroup(g);
            rows.add(x);
        }
        ruleRecipients.saveAll(rows);
        ruleRecipients.flush();
        if (channels != null) {
            ruleChannels.deleteByEventCode(code);
            List<NotificationRuleChannel> chosen = new ArrayList<>();
            for (String c : channels) {
                NotificationRuleChannel x = new NotificationRuleChannel();
                x.setEventCode(code);
                x.setChannel(c);
                chosen.add(x);
            }
            ruleChannels.saveAll(chosen);
            ruleChannels.flush();
        }
        audit.log(a, "UPDATE_NOTIFICATION_RULE", "NOTIFICATION_RULE", 0, code + ": " + (enabled ? "bật" : "tắt") + " " + groups + (channels == null ? "" : " kênh " + channels));
        return params("code", code, "enabled", enabled, "recipients", groups, "channels", channels, "lead_days", r.getLeadDays());
    }

    // ---------- Phát sự kiện ----------

    /** Thành viên dự án: Trưởng nhóm phụ trách, nhân viên phụ trách dự án và người đang được giao đầu việc. */
    public List<User> members(Project p) {
        Map<Long, User> m = new LinkedHashMap<>();
        if (p.getTeamId() != null) users.activeTeamLeaders(p.getTeamId()).forEach(u -> m.putIfAbsent(u.getId(), u));
        if (p.getAssigneeId() != null)
            users.findById(p.getAssigneeId()).filter(u -> Boolean.TRUE.equals(u.getActive())).ifPresent(u -> m.putIfAbsent(u.getId(), u));
        taskRepo.activeAssignees(p.getId()).forEach(u -> m.putIfAbsent(u.getId(), u));
        return new ArrayList<>(m.values());
    }

    public Set<Long> memberIds(Project p) {
        return members(p).stream().map(User::getId).collect(Collectors.toSet());
    }

    @Transactional
    public void projectCreated(Actor a, Project p) {
        dispatch(Event.PROJECT_CREATED, a, p, null, Collections.emptyList(), "project:" + p.getId());
    }

    /** Gọi sau khi giao Nhóm/phân công; before là tập thành viên (id) trước thay đổi. */
    @Transactional
    public void memberAdded(Actor a, Project p, Set<Long> before, long assignmentId) {
        List<User> added = members(p).stream().filter(u -> !before.contains(u.getId())).collect(Collectors.toList());
        if (added.isEmpty()) {
            log.debug("Phân công dự án {} không làm phát sinh thành viên mới", p.getId());
            return;
        }
        dispatch(Event.PROJECT_MEMBER_ADDED, a, p, null, added, "assignment:" + assignmentId);
    }

    @Transactional
    public void taskCreated(Actor a, Project p, ProjectTask task) {
        dispatch(Event.TASK_CREATED, a, p, task, Collections.emptyList(), "task:" + task.getId());
    }

    /** updateId: bản ghi lịch sử tiến độ của lần chuyển lên 100%, nên mỗi lần chuyển hợp lệ chỉ phát một lần. */
    @Transactional
    public void reachedFull(Actor a, Project p, long updateId) {
        dispatch(Event.PROJECT_REACHED_100, a, p, null, Collections.emptyList(), "update:" + updateId);
    }

    @Transactional
    public void completed(Actor a, Project p, long updateId) {
        dispatch(Event.PROJECT_COMPLETED, a, p, null, Collections.emptyList(), "update:" + updateId);
    }

    /** Ngữ cảnh nhắc hạn: ngày hạn và số ngày còn lại (âm = quá hạn) tại thời điểm xử lý. */
    public static final class Due {
        final LocalDate date;
        final long days;

        public Due(LocalDate date, long days) {
            this.date = date;
            this.days = days;
        }
    }

    /**
     * Phát sự kiện nhắc hạn từ job (không có người thao tác). occurrence phải gồm loại đối tượng, ID, ngày hạn hiện tại và
     * mốc nhắc để chống trùng; hạn đổi thì khóa đổi theo. Chạy trong giao dịch của người gọi.
     */
    @Transactional
    public DispatchResult dispatchDue(Event event, Project p, ProjectTask task, String occurrence, Long jobRunId, LocalDate dueDate, long days) {
        return dispatch(event, null, p, task, Collections.emptyList(), occurrence, new Due(dueDate, days), jobRunId);
    }

    private DispatchResult dispatch(Event event, Actor actor, Project p, ProjectTask task, Collection<User> added, String occurrence) {
        return dispatch(event, actor, p, task, added, occurrence, null, null);
    }

    private static final class Target {
        /** Đầu việc mà thông báo dẫn tới (null: dẫn về dự án). */
        final Long linkTaskId;
        /** Được xem nội dung đầu việc (tiêu đề...) hay chỉ nội dung cấp dự án. */
        final boolean taskContent;

        Target(Long linkTaskId, boolean taskContent) {
            this.linkTaskId = linkTaskId;
            this.taskContent = taskContent;
        }
    }

    private DispatchResult dispatch(
            Event event, Actor actor, Project p, ProjectTask task, Collection<User> added, String occurrence, Due due, Long jobRunId
    ) {
        DispatchResult result = new DispatchResult();
        NotificationRule rule = rules.findById(event.name()).orElse(null);
        if (rule == null || !Boolean.TRUE.equals(rule.getEnabled())) {
            log.debug("Sự kiện {} đang tắt hoặc chưa cấu hình", event);
            return result;
        }
        // Kênh xử lý: IN_APP theo cấu hình sự kiện; EMAIL/ZALO cần thêm công tắc chung của kênh đang bật.
        Set<Channel> active = activeChannels(event);
        if (active.isEmpty()) {
            log.debug("Sự kiện {} không có kênh nào đang hoạt động", event);
            return result;
        }
        // Gộp các nhóm người nhận: một người chỉ nhận một thông báo cho cùng sự kiện.
        Map<Long, User> recipients = new LinkedHashMap<>();
        for (NotificationRuleRecipient row : ruleRecipients.findByEventCode(event.name())) {
            Group g;
            try {
                g = Group.valueOf(row.getRecipientGroup());
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (!event.allowed.contains(g)) continue;
            // Người nhận phải tồn tại và đang hoạt động (kiểm tra thay cho khóa ngoại recipient_id).
            for (User u : resolve(g, p, task, added))
                if (u != null && u.getId() != null && Boolean.TRUE.equals(u.getActive())) recipients.putIfAbsent(u.getId(), u);
        }
        if (actor != null) recipients.remove(actor.id);
        if (recipients.isEmpty()) {
            log.debug("Sự kiện {} của dự án {} không có người nhận", event, p.getId());
            return result;
        }
        Set<Long> addedIds = added.stream().map(User::getId).collect(Collectors.toSet());
        String assigneeName = task == null ? null : users.findById(task.getAssigneeId()).map(User::getFullName).orElse("nhân viên");
        Map<String, Set<String>> permissions = new HashMap<>();
        String key = event.name() + ":" + occurrence;
        int sent = 0;
        for (User u : recipients.values()) {
            Target t = target(u, p, task, permissions);
            if (t == null) continue;
            // Cùng một nội dung (đã giới hạn theo quyền xem của người nhận) cho mọi kênh.
            result.recipient();
            String message = message(event, actor, p, task, assigneeName, t.taskContent, u, addedIds.contains(u.getId()), added, due);
            if (active.contains(Channel.IN_APP) && !notifications.existsByRecipientIdAndDedupKey(u.getId(), key)) {
                Notification n = new Notification();
                n.setRecipientId(u.getId());
                n.setEventCode(event.name());
                n.setActorId(actor == null ? null : actor.id);
                n.setProjectId(p.getId());
                n.setTaskId(t.linkTaskId);
                n.setTitle(event.title);
                n.setMessage(message);
                n.setDedupKey(key);
                notifications.save(n);
                sent++;
                result.inApp();
            }
            // Kênh ngoài: điểm xử lý theo kênh duy nhất (hiện mô phỏng), không ảnh hưởng chuông và bộ đếm.
            for (Channel c : active)
                if (c.external())
                    result.external(c, channelService.deliver(c, event, key, u, p.getId(), t.linkTaskId, event.title, message, jobRunId));
        }
        log.info("Sự kiện {} của dự án {}: kênh {}, {} thông báo chuông", event, p.getId(), active, sent);
        return result;
    }

    /** Kênh đang xử lý cho sự kiện: IN_APP khi được chọn; EMAIL/ZALO khi được chọn và công tắc chung đang bật. */
    private Set<Channel> activeChannels(Event event) {
        Map<String, Boolean> on = globalChannelState();
        Set<Channel> active = EnumSet.noneOf(Channel.class);
        for (NotificationRuleChannel row : ruleChannels.findByEventCode(event.name())) {
            Channel c;
            try {
                c = Channel.valueOf(row.getChannel());
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (!c.external() || Boolean.TRUE.equals(on.get(c.name()))) active.add(c);
        }
        return active;
    }

    private Collection<User> resolve(Group g, Project p, ProjectTask task, Collection<User> added) {
        Long team = p.getTeamId();
        switch (g) {
            case TASK_ASSIGNEE:
                return task == null ? Collections.emptyList() : users.findAllById(Collections.singletonList(task.getAssigneeId()));
            case NEW_MEMBER:
                return added;
            case PROJECT_MEMBERS:
                return members(p);
            case TEAM_LEADER:
                return team == null ? Collections.emptyList() : users.activeTeamLeaders(team);
            case WHOLE_TEAM:
                return team == null ? Collections.emptyList() : users.activeInTeam(team);
            case DEPT_LEADERS:
                return users.activeLeadersOfDepartment(p.getDepartmentId());
            default:
                return Collections.emptyList();
        }
    }

    /**
     * Người nhận có quyền đọc nội dung không, và thông báo dẫn tới đâu. Thiếu quyền xem chi tiết đầu việc
     * thì chỉ nhận nội dung cấp dự án.
     */
    private Target target(User u, Project p, ProjectTask task, Map<String, Set<String>> cache) {
        String role = u.getRoleCode();
        Set<String> perms = cache.computeIfAbsent(role, r -> new HashSet<>(rolePermissions.permissionCodes(r)));
        if (!perms.contains("PROJECT_VIEW")) return null;
        Long taskId = task == null ? null : task.getId();
        switch (role) {
            case "LEADER":
                return Objects.equals(p.getDepartmentId(), u.getDepartmentId()) ? new Target(taskId, task != null) : null;
            case "TEAM_LEADER":
                return p.getTeamId() != null && Objects.equals(p.getTeamId(), u.getTeamId()) ? new Target(taskId, task != null) : null;
            case "EMPLOYEE":
                if (task != null && Objects.equals(task.getAssigneeId(), u.getId())) return new Target(task.getId(), true);
                if (Objects.equals(p.getAssigneeId(), u.getId())) return new Target(null, false);
                Long own = taskRepo.firstTaskIdOf(p.getId(), u.getId());
                // Chỉ có đầu việc trong dự án: nội dung cấp dự án, liên kết về đầu việc của mình.
                return own == null ? null : new Target(own, false);
            default:
                return null;
        }
    }

    private static String message(
            Event event, Actor actor, Project p, ProjectTask task, String assigneeName, boolean taskContent,
            User recipient, boolean recipientIsNew, Collection<User> added, Due due
    ) {
        String by = actor == null ? "Hệ thống" : String.valueOf(actor.profile.get("full_name"));
        String project = "\"" + p.getName() + "\"";
        switch (event) {
            case PROJECT_CREATED:
                return by + " đã tạo dự án " + project + ".";
            case PROJECT_MEMBER_ADDED:
                return recipientIsNew
                        ? "Bạn đã được " + by + " thêm vào dự án " + project + "."
                        : added.stream().map(User::getFullName).collect(Collectors.joining(", "))
                        + " đã được " + by + " thêm vào dự án " + project + ".";
            case TASK_CREATED:
                if (!taskContent) return "Dự án " + project + " có thêm một đầu việc mới.";
                return Objects.equals(task.getAssigneeId(), recipient.getId())
                        ? by + " đã giao cho bạn đầu việc \"" + task.getTitle() + "\" trong dự án " + project + "."
                        : by + " đã giao đầu việc \"" + task.getTitle() + "\" cho " + assigneeName
                        + " trong dự án " + project + ".";
            case PROJECT_REACHED_100:
                return "Dự án " + project + " đã đạt 100% và đang chờ Trưởng nhóm xác nhận hoàn thành.";
            case PROJECT_COMPLETED:
                return "Dự án " + project + " đã được " + by + " xác nhận hoàn thành.";
            case PROJECT_DUE_SOON:
            case PROJECT_DUE_TODAY:
            case PROJECT_OVERDUE:
                return "Dự án " + project + " " + dueText(event, due) + ".";
            case TASK_DUE_SOON:
            case TASK_DUE_TODAY:
            case TASK_OVERDUE:
                return taskContent
                        ? "Đầu việc \"" + task.getTitle() + "\" của dự án " + project + " " + dueText(event, due) + "."
                        : "Dự án " + project + " có đầu việc " + dueShort(event) + " (hạn " + DATE.format(due.date) + ").";
            default:
                return project;
        }
    }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** "còn N ngày đến hạn (hạn ...)", "đến hạn hôm nay (...)", "đã quá hạn N ngày (hạn ...)": theo ngày lịch tại thời điểm xử lý. */
    private static String dueText(Event event, Due due) {
        String date = DATE.format(due.date);
        switch (event) {
            case PROJECT_DUE_SOON:
            case TASK_DUE_SOON:
                return "còn " + due.days + " ngày đến hạn (hạn " + date + ")";
            case PROJECT_DUE_TODAY:
            case TASK_DUE_TODAY:
                return "đến hạn hôm nay (" + date + ")";
            default:
                return "đã quá hạn " + Math.abs(due.days) + " ngày (hạn " + date + ")";
        }
    }

    private static String dueShort(Event event) {
        switch (event) {
            case TASK_DUE_SOON:
                return "sắp đến hạn";
            case TASK_DUE_TODAY:
                return "đến hạn hôm nay";
            default:
                return "đã quá hạn";
        }
    }
}
