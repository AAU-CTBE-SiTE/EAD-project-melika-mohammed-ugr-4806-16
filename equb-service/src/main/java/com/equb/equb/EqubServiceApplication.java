package com.equb.equb;

import com.equb.equb.config.EqubProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(EqubProperties.class)
public class EqubServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EqubServiceApplication.class, args);
    }
}
