package vn.pims;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Chạy được theo hai cách:
 * - java -jar pims-api.war (Tomcat nhúng, như trước);
 * - deploy pims-api.war lên Tomcat 9 ngoài (SpringBootServletInitializer khởi động ứng dụng).
 */
@SpringBootApplication(
        exclude = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class
)
public class PimsApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(PimsApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(PimsApplication.class, args);
    }
}
