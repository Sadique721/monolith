package com.entitykart.monolith.service;

import com.entitykart.monolith.model.SmsPurpose;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Value("${twilio.enabled:false}")
    private boolean twilioEnabled;

    @Value("${twilio.trial-mode:true}")
    private boolean trialMode;

    @Autowired(required = false)
    private JioSmsGatewayManager jioGatewayManager;

    public boolean isTrialMode() {
        if (jioGatewayManager != null && jioGatewayManager.detectActiveTransport() != JioSmsGatewayManager.TransportType.NONE) {
            return false; // Jio SIM removes trial limitations!
        }
        return trialMode;
    }

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public boolean isAndroidDeviceConnected() {
        if (jioGatewayManager != null) {
            return jioGatewayManager.detectActiveTransport() != JioSmsGatewayManager.TransportType.NONE;
        }
        return false;
    }

    /**
     * Backward-compatible sendSms method. Auto-detects purpose if not specified.
     */
    public boolean sendSms(String toPhoneNumber, String message) {
        return sendSms(toPhoneNumber, message, null);
    }

    /**
     * Core SMS Dispatcher with Strict Policy Enforcement:
     * 1. Primary: Jio SIM Gateway (100 Free SMS/day via USB, Wi-Fi, BT, Tailscale, or httpSMS)
     * 2. Fallback: Twilio Gateway ONLY IF twilio.enabled=true AND message is OTP or WELCOME.
     *    When twilio.enabled=false, Twilio is 100% BLOCKED for all SMS types.
     */
    public boolean sendSms(String toPhoneNumber, String message, SmsPurpose purpose) {
        if (toPhoneNumber == null || toPhoneNumber.isBlank() || message == null || message.isBlank()) {
            log.warn("SMS skipped — empty recipient or message");
            return false;
        }

        // 1. Primary: Try Jio SIM Gateway for ALL message types
        if (jioGatewayManager != null) {
            boolean jioSuccess = jioGatewayManager.sendViaJioSim(toPhoneNumber, message);
            if (jioSuccess) {
                log.info("✅ [SMS Gateway] Successfully delivered via Jio Free SIM Gateway to {}", toPhoneNumber);
                return true;
            }
            log.warn("[SMS Gateway] Jio SIM Gateway offline/failed. Evaluating fallback policy...");
        }

        // Determine if Twilio is allowed for this message
        boolean isOtpOrWelcome = (purpose == SmsPurpose.OTP || purpose == SmsPurpose.WELCOME)
                || (purpose == null && isOtpOrWelcomeContent(message));

        // 2. Enforce Twilio restriction & complete disablement
        if (!twilioEnabled || !isOtpOrWelcome) {
            log.info("🛡️ [SMS Policy] Twilio is DISABLED (twilio.enabled={}). Bypassed for {} (Purpose: {}). Strictly using Jio Free SIM Gateway / Simulation (₹0 cost).",
                    twilioEnabled, toPhoneNumber, purpose != null ? purpose : "TRANSACTIONAL");
            log.info("[SMS SIMULATION] To: {} | Purpose: {} | Message: {}", toPhoneNumber, purpose, message);
            return true;
        }

        // 3. Twilio Gateway (Secondary Safety Net ONLY for OTP & Welcome)
        boolean isMockCandidate = accountSid == null
                || accountSid.contains("1234567890")
                || accountSid.contains("dummy")
                || authToken == null
                || authToken.contains("abcdef");

        if (!isMockCandidate) {
            try {
                log.info("🔐 [Twilio Fallback] Dispatching high-priority {} SMS to {}...",
                        purpose != null ? purpose : "OTP/Welcome", toPhoneNumber);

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
                    log.info("✅ Twilio SMS sent successfully to {}: Status {}", toPhoneNumber, response.statusCode());
                    return true;
                } else {
                    String body = response.body();
                    if (body != null && body.contains("21608")) {
                        log.error("Twilio SMS Failed [Error 21608 - Unverified Number]: Recipient {} is not verified in Twilio Trial account.", toPhoneNumber);
                    } else {
                        log.warn("Twilio API returned status {}: {}. Falling back to simulation mode.", response.statusCode(), body);
                    }
                }
            } catch (Exception e) {
                log.warn("Twilio SMS send error: {}. Handled in simulation mode.", e.getMessage());
            }
        }

        // 4. Mock / Simulation mode
        log.info("[SMS SIMULATION] To: {} | From: {} | Message: {}", toPhoneNumber, fromPhoneNumber, message);
        return true;
    }

    private boolean isOtpOrWelcomeContent(String message) {
        String lower = message.toLowerCase();
        return lower.contains("otp")
                || lower.contains("verification")
                || lower.contains("reset code")
                || lower.contains("security code")
                || lower.contains("welcome")
                || lower.contains("vip");
    }
}

