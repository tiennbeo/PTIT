package vn.pims.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.util.Maps;
import vn.pims.service.AuthService;
import vn.pims.util.Input;

import javax.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final AuthService auth;
    private final boolean secure;

    public AuthController(
            AuthService auth,
            @Value("${app.secure-cookie}") boolean secure
    ) {
        this.auth = auth;
        this.secure = secure;
    }

    /** Kiểm tra backend còn sống (không cần đăng nhập), dùng cho giám sát và Docker. */
    @GetMapping("/health")
    public Object health() {
        return Maps.params("status", "UP");
    }

    /** Đăng nhập bằng username/mật khẩu; trả access token và đặt cookie refresh token (HttpOnly). */
    @PostMapping("/auth/login")
    public Object login(
            @RequestBody Map<String, Object> b,
            HttpServletResponse res
    ) {
        return session(
                auth.login(
                        Input.text(b, "username", 60, true),
                        Input.text(b, "password", 72, true)
                ),
                res
        );
    }

    /** Cấp access token mới từ cookie refresh token khi token cũ hết hạn; yêu cầu header X-PIMs: web để chống gọi chéo nguồn. */
    @PostMapping("/auth/refresh")
    public Object refresh(
            @CookieValue(name = "pims_refresh", defaultValue = "") String token,
            @RequestHeader(name = "X-PIMs", defaultValue = "") String marker,
            HttpServletResponse res
    ) {
        ApiError.require(
                marker.equals("web"),
                403,
                "Thiếu header xác thực nguồn yêu cầu"
        );
        return session(auth.refresh(token), res);
    }

    /** Đăng xuất: thu hồi refresh token và xóa cookie. */
    @PostMapping("/auth/logout")
    public Object logout(
            @CookieValue(name = "pims_refresh", defaultValue = "") String token,
            @RequestHeader(name = "X-PIMs", defaultValue = "") String marker,
            HttpServletResponse res
    ) {
        ApiError.require(
                marker.equals("web"),
                403,
                "Thiếu header xác thực nguồn yêu cầu"
        );
        auth.logout(token);
        cookie(res, "", 0);
        return Maps.params("message", "Đã đăng xuất");
    }

    /** Trả hồ sơ người đang đăng nhập kèm danh sách quyền để frontend ẩn/hiện chức năng. */
    @GetMapping("/auth/me")
    public Object me(@AuthenticationPrincipal Actor a) {
        return a.profile;
    }

    /** Người dùng tự đổi mật khẩu; các phiên cũ bị vô hiệu nên phải đăng nhập lại. */
    @PostMapping("/auth/password")
    public Object password(
            @AuthenticationPrincipal Actor a,
            @RequestBody Map<String, Object> b
    ) {
        auth.changePassword(
                a,
                Input.text(b, "oldPassword", 72, true),
                Input.text(b, "newPassword", 72, true)
        );
        return Maps.params("message", "Đã đổi mật khẩu, vui lòng đăng nhập lại");
    }

    private Object session(Map<String, Object> s, HttpServletResponse res) {
        cookie(res, (String) s.remove("refreshToken"), 604800);
        return s;
    }

    /** "" khi chạy ở gốc (jar, ROOT.war); "/pims-api" khi deploy pims-api.war lên Tomcat. */
    private static String contextPath() {
        String path = ServletUriComponentsBuilder.fromCurrentContextPath().build().getPath();
        return path == null ? "" : path;
    }

    private void cookie(HttpServletResponse res, String value, int age) {
        res.addHeader(
                HttpHeaders.SET_COOKIE,
                ResponseCookie.from("pims_refresh", value)
                        // Gồm context path: khi deploy WAR dưới /pims-api, cookie phải là /pims-api/api/v1/auth.
                        .path(contextPath() + "/api/v1/auth")
                        .httpOnly(true)
                        .secure(secure)
                        .sameSite("Strict")
                        .maxAge(Duration.ofSeconds(age))
                        .build()
                        .toString()
        );
    }
}
