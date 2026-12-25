package vn.pims.config;

import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;
import vn.pims.util.LogMask;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Ghi log mỗi request: phương thức, đường dẫn, mã trả về, thời gian xử lý (INFO).
 * Ở mức DEBUG ghi thêm query, body vào và body ra (JSON/text), đã che mật khẩu và token.
 * Không ghi header (kể cả Authorization). Tải/tải lên tệp và xuất Excel không ghi body.
 * Gán requestId vào log để gom các dòng của cùng một request.
 */
@Log4j2
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter extends OncePerRequestFilter {
    private static final int BODY_CACHE = 20_000;

    @Override
    protected void doFilterInternal(
            HttpServletRequest req,
            HttpServletResponse res,
            FilterChain chain
    ) throws ServletException, IOException {
        String id = UUID.randomUUID().toString().substring(0, 8);
        ThreadContext.put("requestId", id);
        res.setHeader("X-Request-Id", id);
        String uri = req.getRequestURI();
        boolean binary = uri.endsWith("/excel") || uri.contains("/attachments");
        boolean detail = log.isDebugEnabled() && !binary;
        ContentCachingRequestWrapper in = detail ? new ContentCachingRequestWrapper(req, BODY_CACHE) : null;
        ContentCachingResponseWrapper out = detail ? new ContentCachingResponseWrapper(res) : null;
        long start = System.nanoTime();
        log.info("--> {} {} từ {}", req.getMethod(), uri, req.getRemoteAddr());
        Throwable failure = null;
        try {
            chain.doFilter(detail ? in : req, detail ? out : res);
        } catch (IOException | ServletException | RuntimeException e) {
            failure = e;
            throw e;
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            int status = res.getStatus();
            if (detail) {
                log.debug(
                        "    đầu vào: query={} body={}",
                        req.getQueryString() == null ? "" : LogMask.json(req.getQueryString()),
                        body(in.getContentAsByteArray(), in.getContentType(), in.getCharacterEncoding())
                );
                log.debug(
                        "    đầu ra: status={} body={}",
                        status,
                        body(out.getContentAsByteArray(), out.getContentType(), out.getCharacterEncoding())
                );
                out.copyBodyToResponse();
            }
            if (failure != null) log.error("<-- {} {} lỗi chưa xử lý sau {}ms", req.getMethod(), uri, ms, failure);
            else if (status >= 500) log.error("<-- {} {} {} {}ms", req.getMethod(), uri, status, ms);
            else if (status >= 400) log.warn("<-- {} {} {} {}ms", req.getMethod(), uri, status, ms);
            else log.info("<-- {} {} {} {}ms", req.getMethod(), uri, status, ms);
            ThreadContext.remove("requestId");
            ThreadContext.remove("userId");
        }
    }

    private static String body(byte[] bytes, String contentType, String encoding) {
        if (bytes == null || bytes.length == 0) return "";
        String type = contentType == null ? "" : contentType.toLowerCase();
        if (!(type.contains("json") || type.contains("text") || type.contains("x-www-form-urlencoded")))
            return "[" + (type.isEmpty() ? "không rõ loại" : type) + ", " + bytes.length + " byte]";
        Charset cs = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
        return LogMask.json(new String(bytes, cs));
    }
}
