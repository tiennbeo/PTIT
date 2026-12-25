package vn.pims.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Tiện ích dựng Map cho phản hồi JSON.
 */
public final class Maps {
    private Maps() {
    }

    public static Map<String, Object> params(Object... pairs) {
        Map<String, Object> p = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) p.put((String) pairs[i], pairs[i + 1]);
        return p;
    }

    public static long id(Map<String, Object> row, String key) {
        Object n = row.get(key);
        return n == null ? 0 : ((Number) n).longValue();
    }
}
