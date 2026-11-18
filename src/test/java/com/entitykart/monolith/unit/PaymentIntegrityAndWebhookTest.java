package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.PaymentWebhookEventEntity;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.repository.PaymentWebhookEventRepository;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.PaymentService;
import com.entitykart.monolith.service.RazorpayService;
import com.entitykart.monolith.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentIntegrityAndWebhookTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentWebhookEventRepository paymentWebhookEventRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private UserService userService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private com.entitykart.monolith.repository.OrderRepository orderRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private PaymentService paymentService;

    private RazorpayService razorpayService;

    private static final String KEY_SECRET = "test_key_secret_12345";
    private static final String WEBHOOK_SECRET = "test_webhook_secret_67890";

    @BeforeEach
    void setUp() {
        razorpayService = new RazorpayService();
        ReflectionTestUtils.setField(razorpayService, "keyId", "rzp_test_mock_id");
        ReflectionTestUtils.setField(razorpayService, "keySecret", KEY_SECRET);
        ReflectionTestUtils.setField(razorpayService, "webhookSecret", WEBHOOK_SECRET);
        ReflectionTestUtils.setField(razorpayService, "activeProfile", "test");

        ReflectionTestUtils.setField(paymentService, "razorpayService", razorpayService);
        ReflectionTestUtils.setField(paymentService, "activeProfile", "test");
        ReflectionTestUtils.setField(paymentService, "environment", "test");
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
    @DisplayName("P2.1: Valid Checkout Signature Verification")
    void testValidCheckoutSignature() throws Exception {
        String orderId = "order_rzp_999";
        String paymentId = "pay_rzp_888";
        String validSig = calculateHmac(orderId + "|" + paymentId, KEY_SECRET);

        assertTrue(razorpayService.verifyPaymentSignature(orderId, paymentId, validSig));
    }

    @Test
    @DisplayName("P2.2: Invalid Checkout Signature Rejection")
    void testInvalidCheckoutSignature() {
        assertFalse(razorpayService.verifyPaymentSignature("order_rzp_999", "pay_rzp_888", "fake_tampered_sig"));
    }

    @Test
    @DisplayName("P2.3: Valid Webhook Signature Verification using exact raw payload")
    void testValidWebhookSignature() throws Exception {
        String rawPayload = "{\"entity\":\"event\",\"event\":\"payment.captured\",\"payload\":{}}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        assertTrue(razorpayService.verifyWebhookSignature(rawPayload, validSig));
    }

    @Test
    @DisplayName("P2.4: Invalid Webhook Signature Rejection")
    void testInvalidWebhookSignature() {
        String rawPayload = "{\"entity\":\"event\",\"event\":\"payment.captured\",\"payload\":{}}";
        ResponseEntity<?> resp = paymentService.handleRazorpayWebhook(rawPayload, "invalid_webhook_sig", "evt_1");

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        verify(paymentWebhookEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("P2.5: Duplicate Webhook Delivery is Idempotently Ignored")
    void testDuplicateWebhookIgnored() throws Exception {
        String rawPayload = "{\"id\":\"evt_duplicate_101\",\"event\":\"payment.captured\",\"payload\":{}}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        when(paymentWebhookEventRepository.existsById("evt_duplicate_101")).thenReturn(true);

        ResponseEntity<?> response = paymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_duplicate_101");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals("DUPLICATE_IGNORED", body.get("status"));
        assertEquals("evt_duplicate_101", body.get("eventId"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("P2.6: Delayed payment.failed Webhook CANNOT overwrite existing SUCCESS status")
    void testDelayedFailedWebhookCannotOverwriteSuccess() throws Exception {
        String rawPayload = "{\n" +
                "  \"id\": \"evt_delayed_fail_1\",\n" +
                "  \"event\": \"payment.failed\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_late_fail_123\",\n" +
                "        \"order_id\": \"order_rzp_late_1\",\n" +
                "        \"notes\": {\"orderId\": 205},\n" +
                "        \"error_description\": \"Bank timeout\"\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        PaymentEntity existingSuccess = new PaymentEntity();
        existingSuccess.setPaymentId(50L);
        existingSuccess.setOrderId(205L);
        existingSuccess.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);

        when(paymentWebhookEventRepository.existsById("evt_delayed_fail_1")).thenReturn(false);
        when(paymentRepository.findByOrderId(205L)).thenReturn(Optional.of(existingSuccess));

        ResponseEntity<?> response = paymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_delayed_fail_1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        // Verify payment entity was NOT altered to FAILED
        assertEquals(PaymentEntity.PaymentStatus.SUCCESS, existingSuccess.getPaymentStatus());
        // Verify order status update to FAILED was NEVER invoked
        verify(orderService, never()).updatePaymentStatus(205L, "FAILED");

        // Verify webhook event was recorded as IGNORED_ALREADY_SUCCESS
        ArgumentCaptor<PaymentWebhookEventEntity> captor = ArgumentCaptor.forClass(PaymentWebhookEventEntity.class);
        verify(paymentWebhookEventRepository).save(captor.capture());
        assertEquals("IGNORED_ALREADY_SUCCESS", captor.getValue().getStatus());
    }

    @Test
    @DisplayName("P2.7: Payment Success Webhook marks payment SUCCESS and order PAID")
    void testPaymentSuccessWebhook() throws Exception {
        String rawPayload = "{\n" +
                "  \"id\": \"evt_captured_999\",\n" +
                "  \"event\": \"payment.captured\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_captured_777\",\n" +
                "        \"order_id\": \"order_rzp_777\",\n" +
                "        \"amount\": 249900,\n" +
                "        \"notes\": {\"orderId\": 301},\n" +
                "        \"email\": \"customer@example.com\"\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        when(paymentWebhookEventRepository.existsById("evt_captured_999")).thenReturn(false);
        when(paymentRepository.findByOrderId(301L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<?> response = paymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_captured_999");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(orderService, times(1)).updatePaymentStatus(301L, "PAID");

        ArgumentCaptor<PaymentWebhookEventEntity> captor = ArgumentCaptor.forClass(PaymentWebhookEventEntity.class);
        verify(paymentWebhookEventRepository).save(captor.capture());
        assertEquals("PROCESSED", captor.getValue().getStatus());
    }

    @Test
    @DisplayName("P2.8: Payment Failure Webhook marks payment FAILED and order FAILED")
    void testPaymentFailureWebhook() throws Exception {
        String rawPayload = "{\n" +
                "  \"id\": \"evt_fail_888\",\n" +
                "  \"event\": \"payment.failed\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_failed_888\",\n" +
                "        \"order_id\": \"order_rzp_888\",\n" +
                "        \"notes\": {\"orderId\": 302},\n" +
                "        \"error_description\": \"Insufficient funds\"\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        PaymentEntity pendingPayment = new PaymentEntity();
        pendingPayment.setPaymentId(60L);
        pendingPayment.setOrderId(302L);
        pendingPayment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);

        when(paymentWebhookEventRepository.existsById("evt_fail_888")).thenReturn(false);
        when(paymentRepository.findByOrderId(302L)).thenReturn(Optional.of(pendingPayment));

        ResponseEntity<?> response = paymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_fail_888");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(PaymentEntity.PaymentStatus.FAILED, pendingPayment.getPaymentStatus());
        verify(orderService, times(1)).updatePaymentStatus(302L, "FAILED");
    }

    @Test
    @DisplayName("P2.9: Repeated Success Webhook is idempotent and causes NO duplicate side effects")
    void testRepeatedSuccessWebhookIdempotent() throws Exception {
        String rawPayload = "{\n" +
                "  \"id\": \"evt_second_captured_1\",\n" +
                "  \"event\": \"payment.captured\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_captured_777\",\n" +
                "        \"order_id\": \"order_rzp_777\",\n" +
                "        \"notes\": {\"orderId\": 303}\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
        String validSig = calculateHmac(rawPayload, WEBHOOK_SECRET);

        PaymentEntity alreadyPaid = new PaymentEntity();
        alreadyPaid.setPaymentId(70L);
        alreadyPaid.setOrderId(303L);
        alreadyPaid.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);

        when(paymentWebhookEventRepository.existsById("evt_second_captured_1")).thenReturn(false);
        when(paymentRepository.findByOrderId(303L)).thenReturn(Optional.of(alreadyPaid));

        ResponseEntity<?> response = paymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_second_captured_1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        // Verify no duplicate order status updates or cart cleanups
        verify(orderService, never()).updatePaymentStatus(eq(303L), anyString());
    }

    @Test
    @DisplayName("P2.10: Mock Signature is strictly REJECTED in production profile")
    void testMockSignatureRejectionInProduction() {
        ReflectionTestUtils.setField(razorpayService, "activeProfile", "prod");

        boolean accepted = razorpayService.verifyPaymentSignature(
                "order_mock_test123",
                "pay_mock_test456",
                "mock_signature"
        );

        assertFalse(accepted, "SECURITY REQUIREMENT: Mock signatures must be rejected in production profile");
    }

    @Test
    @DisplayName("P2.11: Payment State Consistency — Valid state transitions enforced")
    void testPaymentStateConsistency() {
        PaymentEntity payment = new PaymentEntity();
        payment.setPaymentStatus(PaymentEntity.PaymentStatus.CREATED);

        // CREATED -> PENDING (Valid)
        assertTrue(payment.canTransitionTo(PaymentEntity.PaymentStatus.PENDING));
        payment.transitionTo(PaymentEntity.PaymentStatus.PENDING);

        // PENDING -> SUCCESS (Valid)
        assertTrue(payment.canTransitionTo(PaymentEntity.PaymentStatus.SUCCESS));
        payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);

        // SUCCESS -> FAILED (Illegal!)
        assertFalse(payment.canTransitionTo(PaymentEntity.PaymentStatus.FAILED));
        assertThrows(IllegalStateException.class, () -> payment.transitionTo(PaymentEntity.PaymentStatus.FAILED));

        // SUCCESS -> PENDING (Illegal!)
        assertFalse(payment.canTransitionTo(PaymentEntity.PaymentStatus.PENDING));
        assertThrows(IllegalStateException.class, () -> payment.transitionTo(PaymentEntity.PaymentStatus.PENDING));

        // SUCCESS -> REFUNDED (Valid)
        assertTrue(payment.canTransitionTo(PaymentEntity.PaymentStatus.REFUNDED));
        payment.transitionTo(PaymentEntity.PaymentStatus.REFUNDED);

        // REFUNDED is terminal (cannot transition back)
        assertFalse(payment.canTransitionTo(PaymentEntity.PaymentStatus.SUCCESS));
        assertFalse(payment.canTransitionTo(PaymentEntity.PaymentStatus.PENDING));
    }
}
