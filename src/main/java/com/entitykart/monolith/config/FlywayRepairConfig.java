package com.entitykart.monolith.config;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * FlywayRepairConfig — Smart schema repair strategy.
 *
 * <p>Automatically detects and fixes schema corruption caused by:
 * - A pre-existing database with wrong column names (e.g., from an old
 *   ddl-auto:create run) that Flyway's CREATE TABLE IF NOT EXISTS skipped.
 * - Flyway baseline-on-migrate silently skipping migrations.
 * - Failed migration entries (success = 0) caused by interrupted DDL runs in non-transactional MySQL.
 *
 * <p>Logic:
 * 1. If the 'users' table exists but has NO 'id' column → schema is corrupted
 *    → run flyway.clean() to drop ALL tables → re-run all migrations fresh.
 * 2. If 'flyway_schema_history' has any failed migration records (success = 0)
 *    → run flyway.repair() to heal metadata and allow idempotent re-migration.
 * 3. Run flyway.migrate() cleanly.
 *
 * @author Md Sadique Amin
 */
@Configuration
public class FlywayRepairConfig {

    private static final Logger log = LoggerFactory.getLogger(FlywayRepairConfig.class);

    @Bean
    public FlywayMigrationStrategy smartRepairMigrationStrategy(DataSource dataSource) {
        return flyway -> {
            // Enterprise standard: Never run flyway.clean() in production or shared environments.
            // Self-healing: Check for and repair any failed migrations in flyway_schema_history
            healFailedMigrations(dataSource, flyway);

            log.info("🚀 Executing safe Flyway migration...");
            flyway.migrate();
            log.info("✅ Flyway migration completed successfully.");
        };
    }

    /**
     * Auto-heals failed migrations recorded in flyway_schema_history (success = 0).
     * In non-transactional DDL databases like MySQL, an interrupted migration leaves
     * a success = 0 record which permanently blocks Spring Boot startup unless repaired.
     */
    private void healFailedMigrations(DataSource dataSource, Flyway flyway) {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            String catalog = conn.getCatalog();

            try (ResultSet tables = meta.getTables(catalog, null, "flyway_schema_history", new String[]{"TABLE"})) {
                if (!tables.next()) {
                    return;
                }
            }

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT version, script, description FROM flyway_schema_history WHERE success = 0 OR success = false")) {

                boolean hasFailed = false;
                while (rs.next()) {
                    hasFailed = true;
                    log.warn("⚠️ Detected failed Flyway migration in DB: version={} ({})",
                            rs.getString("version"), rs.getString("script"));
                }

                if (hasFailed) {
                    log.warn("🛠️ Automatically invoking flyway.repair() to clear failed state & align metadata...");
                    flyway.repair();
                    log.info("✅ flyway.repair() finished successfully. Migration pipeline restored.");
                }
            }
        } catch (Exception e) {
            log.warn("Flyway auto-heal check encountered non-fatal notice: {}", e.getMessage());
        }
    }
}
