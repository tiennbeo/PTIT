package vn.pims.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.pims.exception.ApiError;
import vn.pims.entity.User;
import vn.pims.repository.RoleRepository;
import vn.pims.repository.UserRepository;
import vn.pims.util.Input;


/**
 * First administrator for a fresh non-demo database. Never resets an existing account.
 */
@Component
@Profile("prod")
public class BootstrapAdmin implements CommandLineRunner {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final String username, email, password;

    public BootstrapAdmin(
            UserRepository users,
            RoleRepository roles,
            PasswordEncoder encoder,
            @Value("${BOOTSTRAP_ADMIN_USERNAME:admin}") String username,
            @Value("${BOOTSTRAP_ADMIN_EMAIL:admin@example.com}") String email,
            @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password
    ) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.countByRoleCodeAndActiveTrue("ADMIN") > 0) return;
        Input.password(password);
        Input.email(email);
        ApiError.require(
                username.matches("[a-zA-Z0-9_.-]{3,60}"),
                400,
                "Tên đăng nhập bootstrap không hợp lệ"
        );
        User u = new User();
        u.setUsername(username);
        u.setFullName("Quản trị hệ thống");
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        // Vai trò ADMIN do DataInitializer tạo trước (chạy trước BootstrapAdmin); không còn FK nên kiểm tra tại đây.
        u.setRoleCode(roles.findById("ADMIN").orElseThrow(() -> new ApiError(500, "Thiếu vai trò ADMIN, chưa khởi tạo dữ liệu hệ thống")).getCode());
        users.save(u);
    }
}
