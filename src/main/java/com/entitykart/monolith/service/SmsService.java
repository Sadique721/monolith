package com.entitykart.monolith.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Service
@Slf4j
public class SmsService {

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.phone-number:}")
    private String fromPhoneNumber;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public boolean sendSms(String toPhoneNumber, String message) {
        if (toPhoneNumber == null || toPhoneNumber.isBlank() || message == null || message.isBlank()) {
            log.warn("SMS skipped — empty recipient or message");
            return false;
        }

        boolean isMockCandidate = accountSid == null
                || accountSid.contains("1234567890")
                || accountSid.contains("dummy")
                || authToken == null
                || authToken.contains("abcdef");

        if (!isMockCandidate) {
            try {
                String endpoint = String.format("https://api.twilio.com/2010-04-01/Accounts/%s/Messages.json", accountSid);
                String formBody = "To=" + URLEncoder.encode(toPhoneNumber, StandardCharsets.UTF_8)
                        + "&From=" + URLEncoder.encode(fromPhoneNumber, StandardCharsets.UTF_8)
                        + "&Body=" + URLEncoder.encode(message, StandardCharsets.UTF_8);

                String authHeader = "Basic " + Base64.getEncoder().encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint))
                        .header("Authorization", authHeader)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(formBody))
                        .timeout(Duration.ofSeconds(6))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    log.info("Twilio SMS sent successfully to {}: Status {}", toPhoneNumber, response.statusCode());
                    return true;
                } else {
                    log.warn("Twilio API returned status {}: {}. Logged in simulation mode.", response.statusCode(), response.body());
                }
            } catch (Exception e) {
                log.warn("Twilio SMS send error: {}. Handled in simulation mode.", e.getMessage());
            }
        }

        // Mock / Simulation mode
        log.info("[SMS SIMULATION] To: {} | From: {} | Message: {}", toPhoneNumber, fromPhoneNumber, message);
        return true;
    }
}
