package com.swiftdispatch.tracking.config;

import com.swiftdispatch.tracking.engine.CityDirectory;
import com.swiftdispatch.tracking.engine.ProgressEngine;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.sql.DataSource;

@Configuration
public class TrackingConfig {

    @Bean
    public CityDirectory cityDirectory() {
        return new CityDirectory();
    }

    @Bean
    public ProgressEngine progressEngine() {
        return new ProgressEngine();
    }

    /** Scheduling + distributed lock, switched off in tests via tracking.simulator.enabled=false. */
    @Configuration
    @EnableScheduling
    @EnableSchedulerLock(defaultLockAtMostFor = "PT2M")
    @ConditionalOnProperty(name = "tracking.simulator.enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingConfig {

        @Bean
        public LockProvider lockProvider(DataSource dataSource) {
            return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                    .withJdbcTemplate(new JdbcTemplate(dataSource))
                    .usingDbTime()
                    .build());
        }
    }
}
