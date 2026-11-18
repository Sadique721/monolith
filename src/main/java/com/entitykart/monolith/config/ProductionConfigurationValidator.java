package com.entitykart.monolith.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Validates critical environment configuration at startup.
 * Enforces production safety invariants:
 * - Fails fast in 'prod' profile if default or insecure secrets/passwords are detected.
 * - Logs clear warnings in development profiles when using standard development credentials.
 */
@Component
@Slf4j
public class ProductionConfigurationValidator {

    private final Environment environment;

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${spring.datasource.password:}")
    private String dbPassword;

    @Value("${admin.password:}")
    private String adminPassword;

    public ProductionConfigurationValidator(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateConfiguration() {
        boolean isProduction = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        if (isProduction) {
            log.info("Production profile detected. Enforcing strict startup security guardrails...");

            if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.contains("minimum_32_chars_2026_prod")) {
                throw new IllegalStateException("CRITICAL SECURITY VIOLATION: Production requires a unique, secure JWT_SECRET via environment variables.");
            }

            if (dbPassword == null || dbPassword.isBlank() || "0721".equals(dbPassword)) {
                throw new IllegalStateException("CRITICAL SECURITY VIOLATION: Production database password must be securely provided via DB_PASSWORD.");
            }

            if ("Amin@123".equals(adminPassword)) {
                throw new IllegalStateException("CRITICAL SECURITY VIOLATION: Default admin password detected in production profile. ADMIN_PASSWORD must be overridden.");
            }

            log.info("Production security configuration validated successfully.");
        } else {
            log.info("Non-production environment active (profiles: {}). Development security defaults permitted.",
                    Arrays.toString(environment.getActiveProfiles()));
        }
    }
}
