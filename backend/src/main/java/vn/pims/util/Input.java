package vn.pims.util;

import vn.pims.exception.ApiError;

import java.time.LocalDate;
import java.util.Map;

public final class Input {

    private Input() {
    }

    public static String text(
            Map<String, Object> b,
            String key,
            int max,
            boolean required
    ) {
        Object v = b.get(key);
        ApiError.require(
                v == null || v instanceof String,
                400,
                key + " phải là chuỗi"
        );
        String s = v == null ? "" : v.toString().trim();
        ApiError.require(!required || !s.isEmpty(), 400, "Thiếu thông tin: " + key);
        ApiError.require(s.length() <= max, 400, key + " quá dài");
        return s;
    }

    public static long number(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v == null || v.toString().isEmpty()) return 0;
        return Long.parseLong(v.toString());
    }

    public static long version(Map<String, Object> b) {
        ApiError.require(
                b.get("version") != null,
                400,
                "Thiếu phiên bản dữ liệu; tải lại trang"
        );
        return number(b, "version");
    }

    public static LocalDate date(Map<String, Object> b, String key) {
        return LocalDate.parse(text(b, key, 10, true));
    }

    public static void email(String s) {
        ApiError.require(
                s.isEmpty() || s.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"),
                400,
                "Email không hợp lệ"
        );
    }

    public static void password(String s) {
        ApiError.require(
                s.length() >= 8 &&
                        s.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
                400,
                "Mật khẩu ít nhất 8 ký tự, tối đa 72 byte UTF-8"
        );
    }
}
