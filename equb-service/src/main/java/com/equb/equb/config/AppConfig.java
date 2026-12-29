package com.equb.equb.config;

import com.equb.equb.service.MemberShuffler;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Collections;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The two things that change on each run: the time and the random order. Tests replace them with fixed ones.
@Configuration
public class AppConfig {

    // A Docker container uses UTC, so without this zone "today" would be yesterday until 3:00 in the morning.
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Africa/Addis_Ababa"));
    }

    // SecureRandom, because nobody should be able to guess who receives the pot first.
    @Bean
    public MemberShuffler memberShuffler() {
        SecureRandom random = new SecureRandom();
        return members -> Collections.shuffle(members, random);
    }
}
