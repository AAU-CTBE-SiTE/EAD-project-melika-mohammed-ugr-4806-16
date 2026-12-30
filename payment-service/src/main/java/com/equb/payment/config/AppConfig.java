package com.equb.payment.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    // A bean, so that a test can use a fixed time. This service saves only moments (Instant), so UTC is fine.
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
