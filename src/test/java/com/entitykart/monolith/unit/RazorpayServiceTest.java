package com.entitykart.monolith.unit;

import com.entitykart.monolith.service.RazorpayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayServiceTest {

    private RazorpayService razorpayService;

    @BeforeEach
    void setUp() {
        razorpayService = new RazorpayService();
        ReflectionTestUtils.setField(razorpayService, "keyId", "rzp_test_mock_id");
        ReflectionTestUtils.setField(razorpayService, "keySecret", "rzp_test_mock_secret");
    }

    @Test
    @DisplayName("Unit Test: Razorpay order creation with simulation fallback")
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
    @DisplayName("Unit Test: Razorpay signature verification")
    void testVerifyPaymentSignature() {
        // Simulated order check
        boolean valid = razorpayService.verifyPaymentSignature(
                "order_mock_12345678901234",
                "pay_mock_123456",
                "mock_signature"
        );
        assertTrue(valid);

        // Null signature check
        assertFalse(razorpayService.verifyPaymentSignature(null, null, null));
    }
}
