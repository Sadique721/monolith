package com.entitykart.monolith.unit;

import com.entitykart.monolith.service.RazorpayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayServiceTest {

    private RazorpayService razorpayService;
    private static final String KEY_SECRET = "rzp_test_mock_secret";
    private static final String WEBHOOK_SECRET = "rzp_webhook_secret_key_12345";

    @BeforeEach
    void setUp() {
        razorpayService = new RazorpayService();
        ReflectionTestUtils.setField(razorpayService, "keyId", "rzp_test_mock_id");
        ReflectionTestUtils.setField(razorpayService, "keySecret", KEY_SECRET);
        ReflectionTestUtils.setField(razorpayService, "webhookSecret", WEBHOOK_SECRET);
        ReflectionTestUtils.setField(razorpayService, "activeProfile", "test");
    }

    private String calculateHmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    @Test
    @DisplayName("Unit Test: Razorpay order creation with simulation fallback in test environment")
    void testCreateOrderFallback() {
        var response = razorpayService.createOrder(501L, 1499.00, "INR");
        assertNotNull(response);
        assertNotNull(response.getOrderId());
        assertTrue(response.getOrderId().startsWith("order_"));
        assertEquals(1499.00, response.getAmount());
        assertEquals("INR", response.getCurrency());
        assertEquals("created", response.getStatus());
    }

    @Test
    @DisplayName("Unit Test: Valid real checkout HMAC signature is verified")
    void testVerifyValidCheckoutSignature() throws Exception {
        String orderId = "order_live_987654";
        String paymentId = "pay_live_123456";
        String validSig = calculateHmac(orderId + "|" + paymentId, KEY_SECRET);

        boolean valid = razorpayService.verifyPaymentSignature(orderId, paymentId, validSig);
        assertTrue(valid, "Expected valid HMAC signature to be accepted");
    }

    @Test
    @DisplayName("Unit Test: Invalid checkout signature is strictly rejected")
    void testVerifyInvalidCheckoutSignature() {
        boolean valid = razorpayService.verifyPaymentSignature(
                "order_live_987654",
                "pay_live_123456",
                "invalid_tampered_signature_hex"
        );
        assertFalse(valid, "Expected invalid checkout signature to be rejected");
    }

    @Test
    @DisplayName("Security Guard: Mock signature is strictly REJECTED in production profile")
    void testMockSignatureRejectedInProduction() {
        // Set environment to production
        ReflectionTestUtils.setField(razorpayService, "activeProfile", "prod");

        boolean valid = razorpayService.verifyPaymentSignature(
                "order_mock_12345678901234",
                "pay_mock_123456",
                "mock_signature"
        );
        assertFalse(valid, "CRITICAL: Mock signatures MUST be rejected in production profile");

        // Order creation should also reject fallback in production
        assertThrows(IllegalStateException.class, () -> {
            razorpayService.createOrder(502L, 999.00, "INR");
        });
    }

    @Test
    @DisplayName("Unit Test: Valid Webhook HMAC signature is verified against raw payload")
    void testVerifyValidWebhookSignature() throws Exception {
        String rawPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_123\"}}}}";
        String validSignature = calculateHmac(rawPayload, WEBHOOK_SECRET);

        boolean valid = razorpayService.verifyWebhookSignature(rawPayload, validSignature);
        assertTrue(valid, "Expected valid webhook HMAC signature to be accepted");
    }

    @Test
    @DisplayName("Unit Test: Invalid Webhook HMAC signature is rejected")
    void testVerifyInvalidWebhookSignature() {
        String rawPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_123\"}}}}";
        boolean valid = razorpayService.verifyWebhookSignature(rawPayload, "bad_webhook_sig_hex");
        assertFalse(valid, "Expected invalid webhook HMAC signature to be rejected");
    }

    @Test
    @DisplayName("Unit Test: Null or blank Webhook signature is safely rejected")
    void testVerifyNullOrBlankWebhookSignature() {
        assertFalse(razorpayService.verifyWebhookSignature(null, null));
        assertFalse(razorpayService.verifyWebhookSignature("{}", ""));
        assertFalse(razorpayService.verifyWebhookSignature("{}", "   "));
    }
}
