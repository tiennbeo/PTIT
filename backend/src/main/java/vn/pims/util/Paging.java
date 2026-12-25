package vn.pims.util;

import vn.pims.exception.ApiError;

import java.util.List;
import java.util.Map;

public final class Paging {

    public static Map<String, Object> result(
            List<Map<String, Object>> items,
            long total,
            int page,
            int size
    ) {
        return Maps.params(
                "items",
                items,
                "page",
                page,
                "size",
                size,
                "totalElements",
                total,
                "totalPages",
                (total + size - 1) / size
        );
    }

    public static int page(int p) {
        ApiError.require(p >= 0, 400, "Trang không hợp lệ");
        return p;
    }

    public static int size(int s) {
        ApiError.require(s >= 1 && s <= 100, 400, "Kích thước trang từ 1 đến 100");
        return s;
    }
}
