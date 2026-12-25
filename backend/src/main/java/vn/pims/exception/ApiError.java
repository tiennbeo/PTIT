package vn.pims.exception;

public class ApiError extends RuntimeException {
    public static final String NOT_FOUND = "Không tìm thấy dữ liệu";


    public final int status;

    public ApiError(int status, String message) {
        super(message);
        this.status = status;
    }

    public static void require(boolean ok, int code, String message) {
        if (!ok) throw new ApiError(code, message);
    }

    /** Lấy giá trị từ Optional hoặc trả 404. */
    public static <T> T found(java.util.Optional<T> value) {
        return value.orElseThrow(() -> new ApiError(404, NOT_FOUND));
    }
}
