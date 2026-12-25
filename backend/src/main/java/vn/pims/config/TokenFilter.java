package vn.pims.config;

import lombok.extern.log4j.Log4j2;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.pims.model.Actor;
import vn.pims.service.AuthService;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;

@Log4j2
@Component
@RequiredArgsConstructor
public class TokenFilter extends OncePerRequestFilter {

    private final AuthService auth;


    @Override
    protected void doFilterInternal(
            HttpServletRequest req,
            HttpServletResponse res,
            FilterChain chain
    ) throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Actor a = auth.verify(header.substring(7));
                ThreadContext.put("userId", Long.toString(a.id));
                SecurityContextHolder.getContext()
                        .setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                        a,
                                        null,
                                        Collections.emptyList()
                                )
                        );
            } catch (RuntimeException e) {
                // Token hết hạn/sai chữ ký/phiên bị thu hồi: request tiếp tục như chưa đăng nhập.
                log.debug("Access token bị từ chối: {}: {}", e.getClass().getSimpleName(), e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(req, res);
    }
}
