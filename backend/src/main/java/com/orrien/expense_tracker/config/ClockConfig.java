package com.orrien.expense_tracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

// "What time is it now" as a bean. Code asks LocalDate.now(clock) instead of LocalDate.now(),
// so a unit test can pass a fixed clock and always get the same "today".
@Configuration
public class ClockConfig {

    // The server's time zone. The frontend sends explicit dates computed in the user's own time zone.
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
