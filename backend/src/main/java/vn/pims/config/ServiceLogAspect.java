package vn.pims.config;

import lombok.extern.log4j.Log4j2;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import vn.pims.exception.ApiError;
import vn.pims.util.LogMask;

/**
 * Ghi log đầu vào, đầu ra, thời gian và lỗi của mọi phương thức public trong tầng service.
 * Mật khẩu, token và mã băm được che; dữ liệu dài bị rút gọn.
 * Lỗi nghiệp vụ (ApiError) chỉ ghi ở DEBUG vì Errors đã ghi WARN; stack trace do Errors ghi.
 */
@Log4j2
@Aspect
@Component
public class ServiceLogAspect {

    @Around(
            "execution(public * vn.pims.service..*(..)) && !within(vn.pims.service.Audit) " +
                    "&& !execution(* vn.pims.service.AuthService.verify(..)) " +
                    "&& !execution(* vn.pims.service.AuthService.actor(..))"
    )
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        String name = sig.getDeclaringType().getSimpleName() + "." + sig.getName();
        boolean debug = log.isDebugEnabled();
        if (debug) log.debug("▶ {}({})", name, args(sig.getParameterNames(), pjp.getArgs()));
        long start = System.nanoTime();
        try {
            Object result = pjp.proceed();
            if (debug) {
                log.debug(
                        "◀ {} trả về {} ({}ms)",
                        name,
                        sig.getReturnType() == void.class ? "void" : LogMask.of(result),
                        (System.nanoTime() - start) / 1_000_000
                );
            }
            return result;
        } catch (ApiError e) {
            log.debug("✗ {} bị từ chối [{}]: {} ({}ms)", name, e.status, e.getMessage(), (System.nanoTime() - start) / 1_000_000);
            throw e;
        } catch (Throwable e) {
            log.error("✗ {} gặp lỗi {}: {} ({}ms)", name, e.getClass().getName(), e.getMessage(), (System.nanoTime() - start) / 1_000_000);
            throw e;
        }
    }

    private static String args(String[] names, Object[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(", ");
            String n = names != null && i < names.length ? names[i] : "arg" + i;
            sb.append(n).append('=').append(LogMask.sensitive(n) ? "***" : LogMask.of(values[i]));
        }
        return sb.toString();
    }
}
