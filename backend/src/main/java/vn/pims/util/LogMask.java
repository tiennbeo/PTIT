package vn.pims.util;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import vn.pims.model.Actor;

import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Chuyển đối tượng thành chuỗi để ghi log: che mật khẩu, token, mã băm; rút gọn dữ liệu dài.
 */
public final class LogMask {
    private static final int MAX = 2000;
    private static final int MAX_ITEMS = 20;
    private static final String HIDDEN = "***";
    private static final Pattern SENSITIVE_KEY = Pattern.compile("pass|token|secret|authorization|hash|zalo", Pattern.CASE_INSENSITIVE);
    /** Trường JSON nhạy cảm: "password":"abc" hoặc "token":123. */
    private static final Pattern JSON_FIELD = Pattern.compile(
            "\"([^\"]*(?:pass|token|secret|hash|zalo)[^\"]*)\"\\s*:\\s*(\"(?:[^\"\\\\]|\\\\.)*\"|[^,}\\]\\s]+)",
            Pattern.CASE_INSENSITIVE
    );
    /** Giá trị trông như bcrypt hoặc SHA-256 hex. */
    private static final Pattern SECRET_VALUE = Pattern.compile("^(\\$2[aby]\\$.{56}|[0-9a-fA-F]{64})$");

    private LogMask() {
    }

    public static boolean sensitive(String key) {
        return key != null && SENSITIVE_KEY.matcher(key).find();
    }

    /** Chuỗi log cho một giá trị bất kỳ (đã che và rút gọn). */
    public static String of(Object o) {
        StringBuilder sb = new StringBuilder();
        append(sb, o, 0);
        return cut(sb.toString());
    }

    /** Che các trường nhạy cảm trong chuỗi JSON rồi rút gọn. */
    public static String json(String body) {
        if (body == null || body.isEmpty()) return "";
        return cut(JSON_FIELD.matcher(body).replaceAll("\"$1\":\"" + HIDDEN + "\""));
    }

    public static String cut(String s) {
        return s.length() <= MAX ? s : s.substring(0, MAX) + "…(+" + (s.length() - MAX) + " ký tự)";
    }

    private static void append(StringBuilder sb, Object o, int depth) {
        if (sb.length() > MAX) return;
        if (o == null) {
            sb.append("null");
        } else if (o instanceof Actor) {
            Actor a = (Actor) o;
            sb.append("Actor[id=").append(a.id).append(", role=").append(a.role).append(']');
        } else if (o instanceof MultipartFile) {
            MultipartFile f = (MultipartFile) o;
            sb.append("File[name=").append(f.getOriginalFilename()).append(", size=").append(f.getSize()).append(']');
        } else if (o instanceof Resource) {
            sb.append("Resource[").append(((Resource) o).getDescription()).append(']');
        } else if (o instanceof byte[]) {
            sb.append("byte[").append(((byte[]) o).length).append(']');
        } else if (o instanceof Map) {
            if (depth > 4) {
                sb.append("{…}");
                return;
            }
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!first) sb.append(", ");
                first = false;
                String k = String.valueOf(e.getKey());
                sb.append(k).append('=');
                if (sensitive(k)) sb.append(HIDDEN);
                else append(sb, e.getValue(), depth + 1);
                if (sb.length() > MAX) return;
            }
            sb.append('}');
        } else if (o instanceof Collection) {
            Collection<?> c = (Collection<?>) o;
            if (depth > 4) {
                sb.append("[…]");
                return;
            }
            sb.append('[');
            int n = 0;
            for (Object item : c) {
                if (n++ >= MAX_ITEMS) {
                    sb.append(", …(+").append(c.size() - MAX_ITEMS).append(" phần tử)");
                    break;
                }
                if (n > 1) sb.append(", ");
                append(sb, item, depth + 1);
                if (sb.length() > MAX) return;
            }
            sb.append(']');
        } else {
            String s = o.toString();
            sb.append(SECRET_VALUE.matcher(s).matches() ? HIDDEN : s);
        }
    }
}
