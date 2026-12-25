package vn.pims.exception;

import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import vn.pims.util.Maps;

import javax.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.format.DateTimeParseException;

@Log4j2
@RestControllerAdvice
public class Errors {

    @ExceptionHandler(ApiError.class)
    public ResponseEntity<?> business(ApiError e, HttpServletRequest r) {
        // Lỗi nghiệp vụ (đầu vào sai, thiếu quyền, xung đột): cảnh báo, không phải lỗi hệ thống.
        log.warn("Lỗi nghiệp vụ {} tại {} {}: {}", e.status, r.getMethod(), r.getRequestURI(), e.getMessage());
        log.debug("Stack trace lỗi nghiệp vụ", e);
        return response(e.status, e.getMessage(), r);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict(Exception e, HttpServletRequest r) {
        log.warn("Vi phạm ràng buộc dữ liệu tại {} {}", r.getMethod(), r.getRequestURI(), e);
        return response(
                409,
                "Dữ liệu trùng hoặc đang được sử dụng. Kiểm tra lại thông tin.",
                r
        );
    }

    @ExceptionHandler(
            {
                    IllegalArgumentException.class,
                    DateTimeParseException.class,
                    MethodArgumentTypeMismatchException.class,
                    HttpMessageNotReadableException.class,
            }
    )
    public ResponseEntity<?> invalid(Exception e, HttpServletRequest r) {
        log.warn("Dữ liệu đầu vào không hợp lệ tại {} {}: {}", r.getMethod(), r.getRequestURI(), e.toString());
        log.debug("Stack trace dữ liệu không hợp lệ", e);
        return response(400, "Dữ liệu hoặc định dạng không hợp lệ", r);
    }

    /** Hai yêu cầu đồng thời tranh khóa hàng (hết thời gian chờ khóa, deadlock): báo xung đột để người dùng thử lại. */
    @ExceptionHandler(org.springframework.dao.PessimisticLockingFailureException.class)
    public ResponseEntity<?> lockFailure(Exception e, HttpServletRequest r) {
        log.warn("Xung đột khóa dữ liệu tại {} {}: {}", r.getMethod(), r.getRequestURI(), e.toString());
        return response(409, "Dữ liệu đang được người khác xử lý. Vui lòng thử lại.", r);
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<?> tooLarge(Exception e, HttpServletRequest r) {
        log.warn("Tệp vượt giới hạn tại {}: {}", r.getRequestURI(), e.getMessage());
        return response(413, "Tệp vượt quá dung lượng cho phép", r);
    }

    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<?> multipart(Exception e, HttpServletRequest r) {
        log.warn("Multipart không hợp lệ tại {}: {}", r.getRequestURI(), e.toString());
        return response(400, "Tệp tải lên không hợp lệ", r);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> other(Exception e, HttpServletRequest r) {
        log.error(
                "Request failed: {}",
                r.getRequestURI(),
                e
        );
        return response(500, "Có lỗi xử lý, vui lòng thử lại", r);
    }

    private ResponseEntity<?> response(
            int status,
            String msg,
            HttpServletRequest r
    ) {
        return ResponseEntity.status(status).body(
                Maps.params(
                        "code",
                        status,
                        "message",
                        msg,
                        "timestamp",
                        Instant.now().toString(),
                        "path",
                        r.getRequestURI()
                )
        );
    }
}
