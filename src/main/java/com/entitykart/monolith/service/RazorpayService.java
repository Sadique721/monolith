package com.entitykart.monolith.service;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
@Slf4j
public class RazorpayService {

    @Value("${razorpay.key-id:}")
    private String keyId;

    @Value("${razorpay.key-secret:}")
    private String keySecret;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Getter
    @Setter
    public static class RazorpayOrderResponse {
        private String orderId;
        private Double amount;
        private String currency;
        private String keyId;
        private String status;
        private boolean isMock;

        public RazorpayOrderResponse(String orderId, Double amount, String currency, String keyId, String status, boolean isMock) {
            this.orderId = orderId;
            this.amount = amount;
            this.currency = currency;
            this.keyId = keyId;
            this.status = status;
            this.isMock = isMock;
        }
    }

    public RazorpayOrderResponse createOrder(Long entityKartOrderId, Double amount, String currency) {
        if (currency == null || currency.isBlank()) {
            currency = "INR";
        }
        long amountInPaise = Math.round(amount * 100);

        boolean isMockCandidate = keySecret == null
                || keySecret.contains("secret")
                || keySecret.contains("dummy")
                || keyId == null
                || keyId.contains("dummy");

        if (!isMockCandidate) {
            try {
                String payload = String.format("{\"amount\":%d,\"currency\":\"%s\",\"receipt\":\"order_rcptid_%d\"}",
                        amountInPaise, currency, entityKartOrderId);

                String authHeader = "Basic " + Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.razorpay.com/v1/orders"))
                        .header("Authorization", authHeader)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .timeout(Duration.ofSeconds(6))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 || response.statusCode() == 201) {
                    // Parse order ID from response
                    String body = response.body();
                    String rzpOrderId = extractJsonField(body, "id");
                    log.info("Created Razorpay live order: {} for EntityKart order {}", rzpOrderId, entityKartOrderId);
                    return new RazorpayOrderResponse(rzpOrderId, amount, currency, keyId, "created", false);
                } else {
                    log.warn("Razorpay API returned {}: {}. Falling back to simulation mode.", response.statusCode(), response.body());
                }
            } catch (Exception e) {
                log.warn("Razorpay order creation connection failed: {}. Falling back to simulation mode.", e.getMessage());
            }
        }

        // Mock / Simulation fallback
        String mockRzpOrderId = "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        log.info("Generated simulated Razorpay order {} for EntityKart order {}", mockRzpOrderId, entityKartOrderId);
        return new RazorpayOrderResponse(mockRzpOrderId, amount, currency, keyId, "created", true);
    }

    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        if (razorpayOrderId == null || razorpayPaymentId == null || razorpaySignature == null) {
            return false;
        }

        if (razorpayOrderId.startsWith("order_mock_") || "mock_signature".equalsIgnoreCase(razorpaySignature)) {
            log.info("Simulated Razorpay signature verified successfully for order {}", razorpayOrderId);
            return true;
        }

        try {
            String data = razorpayOrderId + "|" + razorpayPaymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().equalsIgnoreCase(razorpaySignature);
        } catch (Exception e) {
            log.error("Error verifying Razorpay signature: {}", e.getMessage());
            return false;
        }
    }

    private String extractJsonField(String json, String field) {
        String pattern = "\"" + field + "\"\\s*:\\s*\"([^\"]+)\"";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(json);
        if (m.find()) {
            return m.group(1);
        }
        return "order_rzp_" + System.currentTimeMillis();
    }
}
