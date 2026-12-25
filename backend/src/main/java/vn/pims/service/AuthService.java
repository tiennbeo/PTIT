package vn.pims.service;

import lombok.extern.log4j.Log4j2;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.exception.ApiError;
import vn.pims.model.Actor;
import vn.pims.entity.RefreshToken;
import vn.pims.entity.User;
import vn.pims.repository.RefreshTokenRepository;
import vn.pims.repository.RolePermissionRepository;
import vn.pims.repository.UserRepository;
import vn.pims.util.Maps;
import vn.pims.util.Input;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;

@Log4j2
@Service
public class AuthService {
    private final UserRepository users;
    private final RolePermissionRepository rolePermissions;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final SecretKey key;
    private final Audit audit;

    public AuthService(
            UserRepository users,
            RolePermissionRepository rolePermissions,
            RefreshTokenRepository tokens,
            PasswordEncoder encoder,
            Audit audit,
            @Value("${app.jwt-secret}") String secret
    ) {
        this.users = users;
        this.rolePermissions = rolePermissions;
        this.tokens = tokens;
        this.encoder = encoder;
        this.audit = audit;
        ApiError.require(
                secret.getBytes(StandardCharsets.UTF_8).length >= 32,
                500,
                "JWT_SECRET phải có tối thiểu 32 byte"
        );
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Người dùng đang hoạt động cùng quyền theo vai trò. */
    @Transactional(readOnly = true)
    public Actor actor(long id) {
        return toActor(ApiError.found(users.findActiveById(id)));
    }

    private Actor toActor(User u) {
        String role = u.getRoleCode();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", u.getId());
        row.put("username", u.getUsername());
        row.put("full_name", u.getFullName());
        row.put("email", u.getEmail());
        row.put("role", role);
        row.put("department_id", u.getDepartmentId());
        row.put("team_id", u.getTeamId());
        row.put("token_version", u.getTokenVersion());
        return new Actor(row, new HashSet<>(rolePermissions.permissionCodes(role)));
    }

    @Transactional(readOnly = true)
    public Actor verify(String token) {
        Claims c = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        Actor a = actor(Long.parseLong(c.getSubject()));
        ApiError.require(
                a.tokenVersion == ((Number) c.get("v")).intValue(),
                401,
                "Phiên đăng nhập đã hết hiệu lực"
        );
        return a;
    }

    @Transactional
    public Map<String, Object> login(String username, String password) {
        Optional<User> found = users.findByUsername(username);
        boolean ok = found.isPresent() &&
                Boolean.TRUE.equals(found.get().getActive()) &&
                encoder.matches(password, found.get().getPasswordHash());
        if (!ok) log.warn("Đăng nhập thất bại cho một tài khoản (username dài {} ký tự)", username.length());
        ApiError.require(
                ok,
                401,
                "Sai tài khoản hoặc mật khẩu, hoặc tài khoản đã khóa"
        );
        Actor a = toActor(found.get());
        log.info("Đăng nhập thành công: user {} ({})", a.id, a.role);
        audit.log(a, "LOGIN", "USER", a.id, "");
        return issue(a);
    }

    private Map<String, Object> issue(Actor a) {
        String access = Jwts.builder()
                .setSubject(Long.toString(a.id))
                .claim("v", a.tokenVersion)
                .setIssuedAt(new Date())
                .setExpiration(Date.from(Instant.now().plusSeconds(900)))
                .signWith(key)
                .compact();
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        String refresh = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
        tokens.deleteExpired(OffsetDateTime.now());
        RefreshToken t = new RefreshToken();
        t.setUserId(a.id);
        t.setTokenHash(hash(refresh));
        t.setExpiresAt(OffsetDateTime.now().plusDays(7));
        tokens.save(t);
        return Maps.params(
                "accessToken",
                access,
                "refreshToken",
                refresh,
                "user",
                a.profile
        );
    }

    @Transactional
    public Map<String, Object> refresh(String token) {
        Optional<RefreshToken> found = tokens.findValid(hash(token), OffsetDateTime.now());
        if (!found.isPresent()) log.warn("Refresh token không hợp lệ hoặc đã hết hạn");
        ApiError.require(found.isPresent(), 401, "Phiên đăng nhập hết hạn");
        // Mỗi refresh token chỉ đổi được một lần: yêu cầu thứ hai xóa trượt dòng và bị từ chối.
        ApiError.require(tokens.consume(found.get().getId()) == 1, 401, "Phiên đăng nhập hết hạn");
        Actor a;
        try {
            a = actor(found.get().getUserId());
        } catch (ApiError e) {
            throw new ApiError(401, "Tài khoản không khả dụng");
        }
        log.info("Cấp lại access token cho user {}", a.id);
        return issue(a);
    }

    @Transactional
    public void logout(String token) {
        log.info("Đăng xuất, thu hồi refresh token");
        tokens.deleteByHash(hash(token));
    }

    @Transactional
    public void changePassword(Actor a, String oldPassword, String newPassword) {
        User u = ApiError.found(users.findById(a.id));
        ApiError.require(
                encoder.matches(oldPassword, u.getPasswordHash()),
                400,
                "Mật khẩu hiện tại không đúng"
        );
        Input.password(newPassword);
        u.setPasswordHash(encoder.encode(newPassword));
        u.setTokenVersion(u.getTokenVersion() + 1);
        users.save(u);
        tokens.deleteByUser(a.id);
        log.info("User {} đổi mật khẩu, mọi phiên cũ bị thu hồi", a.id);
        audit.log(a, "CHANGE_PASSWORD", "USER", a.id, "");
    }

    private String hash(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(
                    s.getBytes(StandardCharsets.UTF_8)
            );
            StringBuilder b = new StringBuilder();
            for (byte n : h) b.append(String.format("%02x", n));
            return b.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
