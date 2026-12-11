package com.coworkhub.business.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Fails fast at startup when required configuration is missing or unsafe. */
@Component
public class StartupConfigValidator {

    @Value("${app.jwt.secret:}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-minutes:60}")
    private long jwtExpirationMinutes;

    @PostConstruct
    public void validate() {
        if (!StringUtils.hasText(jwtSecret) || jwtSecret.length() < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret (JWT_SECRET env var) must be set and at least 32 characters long");
        }
        if (jwtExpirationMinutes <= 0) {
            throw new IllegalStateException("app.jwt.expiration-minutes must be positive");
        }
    }
}
