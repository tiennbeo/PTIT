package vn.pims.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Bật @Scheduled cho vòng kiểm tra lịch job ({@link vn.pims.job.JobScheduler}).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
