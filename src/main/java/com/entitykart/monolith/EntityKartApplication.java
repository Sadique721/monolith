package com.entitykart.monolith;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class EntityKartApplication {
    public static void main(String[] args) {
        loadDotenv();
        SpringApplication.run(EntityKartApplication.class, args);
        System.out.println("**********EntityKart-Application-Started-Successfully**********");
    }

    private static void loadDotenv() {
        java.nio.file.Path envPath = java.nio.file.Paths.get(".env");
        if (!java.nio.file.Files.exists(envPath)) {
            envPath = java.nio.file.Paths.get("../.env");
        }
        if (java.nio.file.Files.exists(envPath)) {
            try {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(envPath);
                for (String line : lines) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    int eqIdx = trimmed.indexOf('=');
                    if (eqIdx > 0) {
                        String key = trimmed.substring(0, eqIdx).trim();
                        String val = trimmed.substring(eqIdx + 1).trim();
                        if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                            val = val.substring(1, val.length() - 1);
                        }
                        // Explicitly set System properties from .env so project configuration takes precedence
                        System.setProperty(key, val);
                    }
                }
                System.out.println("✅ .env file loaded successfully into system properties from: " + envPath.toAbsolutePath());
            } catch (Exception e) {
                System.err.println("⚠️ Could not load .env file: " + e.getMessage());
            }
        }
    }
}
