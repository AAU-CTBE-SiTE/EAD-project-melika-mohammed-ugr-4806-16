package com.equb.payment.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// The same secret as in auth-user-service. That service signs the tokens and this one only checks them.
@Validated
@ConfigurationProperties("app.jwt")
public record JwtProperties(@NotNull @Size(min = 32) String secret) {
}
