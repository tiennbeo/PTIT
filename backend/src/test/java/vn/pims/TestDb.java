package vn.pims;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Truy vấn SQL trực tiếp cho kiểm thử tích hợp (đối chiếu dữ liệu thật trong DB).
 */
@Component
public class TestDb {
    private final NamedParameterJdbcTemplate jdbc;

    public TestDb(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> list(String sql, Map<String, ?> p) {
        return jdbc.queryForList(sql, p);
    }

    public Map<String, Object> one(String sql, Map<String, ?> p) {
        List<Map<String, Object>> rows = list(sql, p);
        if (rows.isEmpty()) throw new IllegalStateException("Không có dòng nào: " + sql);
        return rows.get(0);
    }

    public long count(String sql, Map<String, ?> p) {
        return jdbc.queryForObject(sql, p, Long.class);
    }

    public int update(String sql, Map<String, ?> p) {
        return jdbc.update(sql, p);
    }
}
