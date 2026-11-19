package com.entitykart.monolith.service;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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

    @Value("${razorpay.webhook-secret:}")
    private String webhookSecret;

    @Value("${spring.profiles.active:prod}")
    private String activeProfile;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public boolean isDevOrTestEnvironment() {
        return "dev".equalsIgnoreCase(activeProfile) || "test".equalsIgnoreCase(activeProfile) || "local".equalsIgnoreCase(activeProfile);
    }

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
                    log.warn("Razorpay API returned {}: {}.", response.statusCode(), response.body());
                }
            } catch (Exception e) {
                log.warn("Razorpay order creation connection failed: {}.", e.getMessage());
            }
        }

        // Mock / Simulation fallback ONLY in non-production environments
        if (isDevOrTestEnvironment()) {
            String mockRzpOrderId = "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            log.info("Non-production environment: Generated simulated Razorpay order {} for EntityKart order {}", mockRzpOrderId, entityKartOrderId);
            return new RazorpayOrderResponse(mockRzpOrderId, amount, currency, keyId, "created", true);
        }

        log.error("CRITICAL: Razorpay live order creation failed and mock simulation is rejected in production profile '{}'", activeProfile);
        throw new IllegalStateException("Razorpay live gateway order creation failed: mock simulation is disabled in production");
    }

    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        if (razorpayOrderId == null || razorpayPaymentId == null || razorpaySignature == null) {
            return false;
        }

        // Strict security barrier: Reject mock signatures or mock order IDs in production
        if (razorpayOrderId.startsWith("order_mock_") || "mock_signature".equalsIgnoreCase(razorpaySignature)) {
            if (isDevOrTestEnvironment()) {
                log.warn("⚠️ Non-production environment ({}): Simulated Razorpay signature accepted for test order {}", activeProfile, razorpayOrderId);
                return true;
            } else {
                log.error("SECURITY CRITICAL: Mock signature or mock order ID rejected in production profile '{}'", activeProfile);
                return false;
            }
        }

        if (keySecret == null || keySecret.isBlank()) {
            log.error("Cannot verify Razorpay signature: razorpay.key-secret is not configured");
            return false;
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

            // Constant-time byte array comparison to prevent timing side-channel attacks
            byte[] expectedBytes = hexString.toString().getBytes(StandardCharsets.UTF_8);
            byte[] actualBytes = razorpaySignature.getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expectedBytes, actualBytes);
        } catch (Exception e) {
            log.error("Error verifying Razorpay signature: {}", e.getMessage());
            return false;
        }
    }

    public boolean verifyWebhookSignature(String rawPayload, String signature) {
        if (rawPayload == null || signature == null || signature.isBlank()) {
            return false;
        }

        String secret = (webhookSecret != null && !webhookSecret.isBlank()) ? webhookSecret : keySecret;
        if (secret == null || secret.isBlank()) {
            log.error("Cannot verify Razorpay webhook signature: webhook secret is not configured");
            return false;
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }

            // Constant-time byte array comparison to prevent timing attacks
            byte[] expectedBytes = hexString.toString().getBytes(StandardCharsets.UTF_8);
            byte[] actualBytes = signature.getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expectedBytes, actualBytes);
        } catch (Exception e) {
            log.error("Error verifying Razorpay webhook signature: {}", e.getMessage());
            return false;
        }
    }

    @Getter
    @Setter
    public static class RazorpayRefundResponse {
        private String refundId;
        private String paymentId;
        private Double amount;
        private String status; // processed, pending, failed
        private boolean isMock;

        public RazorpayRefundResponse(String refundId, String paymentId, Double amount, String status, boolean isMock) {
            this.refundId = refundId;
            this.paymentId = paymentId;
            this.amount = amount;
            this.status = status;
            this.isMock = isMock;
        }
    }

    public RazorpayRefundResponse issueRefund(String razorpayPaymentId, BigDecimal amount, String idempotencyKey) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than zero");
        }
        long amountInPaise = amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
        return issueRefundInternal(razorpayPaymentId, amount.doubleValue(), amountInPaise, idempotencyKey);
    }

    public RazorpayRefundResponse issueRefund(String razorpayPaymentId, Double amount, String idempotencyKey) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than zero");
        }
        long amountInPaise = Math.round(amount * 100);
        return issueRefundInternal(razorpayPaymentId, amount, amountInPaise, idempotencyKey);
    }

    private RazorpayRefundResponse issueRefundInternal(String razorpayPaymentId, Double amount, long amountInPaise, String idempotencyKey) {
        boolean isMockCandidate = keySecret == null
                || keySecret.contains("secret")
                || keySecret.contains("dummy")
                || keyId == null
                || keyId.contains("dummy")
                || (razorpayPaymentId != null && razorpayPaymentId.startsWith("pay_mock_"));

        if (!isMockCandidate && razorpayPaymentId != null && !razorpayPaymentId.isBlank()) {
            try {
                String payload = String.format("{\"amount\":%d,\"speed\":\"normal\"}", amountInPaise);
                String authHeader = "Basic " + Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));

                var reqBuilder = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.razorpay.com/v1/payments/" + razorpayPaymentId + "/refund"))
                        .header("Authorization", authHeader)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(10))
                        .POST(HttpRequest.BodyPublishers.ofString(payload));

                if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                    reqBuilder.header("X-Refund-Idempotency", idempotencyKey);
                }

                HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 || response.statusCode() == 201) {
                    String body = response.body();
                    String refundId = extractJsonField(body, "id");
                    String status = extractJsonField(body, "status");
                    log.info("Live Razorpay refund issued: {} for payment {}", refundId, razorpayPaymentId);
                    return new RazorpayRefundResponse(refundId, razorpayPaymentId, amount, status, false);
                } else {
                    log.warn("Razorpay Refund API returned {}: {}", response.statusCode(), response.body());
                }
            } catch (Exception e) {
                log.warn("Razorpay refund connection failed: {}", e.getMessage());
            }
        }

        if (isDevOrTestEnvironment()) {
            String mockRefundId = "rfnd_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            log.info("Non-production environment: Generated simulated Razorpay refund {} for payment {}", mockRefundId, razorpayPaymentId);
            return new RazorpayRefundResponse(mockRefundId, razorpayPaymentId, amount, "processed", true);
        }

        log.error("CRITICAL: Live Razorpay refund failed and mock refund is prohibited in production profile '{}'", activeProfile);
        throw new IllegalStateException("Razorpay refund failed: simulated refunds disabled in production");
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
