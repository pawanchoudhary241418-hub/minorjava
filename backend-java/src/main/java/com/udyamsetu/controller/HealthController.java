package com.udyamsetu.controller;

import com.udyamsetu.config.UdyamProperties;
import com.udyamsetu.dto.common.ApiResponse;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);
    private final UdyamProperties properties;
    private final DataSource dataSource;

    public HealthController(UdyamProperties properties, DataSource dataSource) {
        this.properties = properties;
        this.dataSource = dataSource;
    }

    @GetMapping("/")
    public ApiResponse<Map<String, String>> root() {
        return ApiResponse.ok(Map.of(
                "name", properties.getAppName(),
                "status", "ok",
                "version", properties.getAppVersion()
        ));
    }

    @GetMapping("/api/v1/health")
    public ApiResponse<Map<String, String>> health() {
        String timestamp = DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .format(Instant.now().atOffset(ZoneOffset.UTC));
        return ApiResponse.ok(Map.of(
                "status", "ok",
                "version", properties.getAppVersion(),
                "environment", properties.getEnvironment(),
                "timestamp", timestamp
        ));
    }

    @GetMapping("/api/v1/health/db")
    public ResponseEntity<ApiResponse<Map<String, String>>> databaseHealth() {
        if (checkDatabaseConnection()) {
            return ResponseEntity.ok(ApiResponse.ok(Map.of("status", "ok")));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.fail("DATABASE_UNAVAILABLE", "Database is unavailable"));
    }

    public boolean checkDatabaseConnection() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement("SELECT 1");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next();
        } catch (Exception ex) {
            log.error("Database health check failed");
            return false;
        }
    }
}
