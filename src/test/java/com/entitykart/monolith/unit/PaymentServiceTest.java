package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.entity.PaymentEntity;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentWebhookEventRepository paymentWebhookEventRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private UserService userService;

    @Mock
    private RazorpayService razorpayService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private com.entitykart.monolith.repository.OrderRepository orderRepository;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "environment", "test");
        ReflectionTestUtils.setField(paymentService, "activeProfile", "test");
        ReflectionTestUtils.setField(paymentService, "apiLoginId", "dummy_login");
        ReflectionTestUtils.setField(paymentService, "transactionKey", "dummy_key");
    }

    @Test
    @DisplayName("Payment Security: UPI payments start in PENDING and NEVER mark order PAID without verification")
    void testProcessOfflinePaymentUpi() {
        when(paymentRepository.findByOrderId(101L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.processOfflinePayment(101L, 999.00, "UPI", "cust@example.com", "John Doe");

        assertNotNull(result);
        assertEquals(PaymentEntity.PaymentStatus.PENDING, result.getPaymentStatus(),
                "UPI payment must remain PENDING until gateway verification");
        assertEquals(PaymentEntity.PaymentMode.UPI, result.getPaymentMode());
        assertTrue(result.getTransactionRef().startsWith("UPI_"));
        verify(orderService, never()).updatePaymentStatus(101L, "PAID");
    }

    @Test
    @DisplayName("Payment Security: NetBanking payments start in PENDING and do not mark order PAID")
    void testProcessNetBankingPaymentPending() {
        when(paymentRepository.findByOrderId(105L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.processNetBankingPayment(105L, 1999.00, "HDFC", "cust@example.com", "John Doe");

        assertNotNull(result);
        assertEquals(PaymentEntity.PaymentStatus.PENDING, result.getPaymentStatus());
        verify(orderService, never()).updatePaymentStatus(105L, "PAID");
    }

    @Test
    @DisplayName("Payment Lifecycle: Process COD Payment defaults to PENDING")
    void testProcessCodPaymentPending() {
        when(paymentRepository.findByOrderId(102L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.processOfflinePayment(102L, 499.00, "COD", "cust@example.com", "Jane Doe");

        assertNotNull(result);
        assertEquals(PaymentEntity.PaymentStatus.PENDING, result.getPaymentStatus());
        assertEquals(PaymentEntity.PaymentMode.COD, result.getPaymentMode());
        assertTrue(result.getTransactionRef().startsWith("COD_PENDING_"));
        verify(orderService, never()).updatePaymentStatus(102L, "PAID");
    }

    @Test
    @DisplayName("Payment Lifecycle: assignCodTransaction transitions COD payment to SUCCESS and marks order PAID")
    void testAssignCodTransaction() {
        PaymentEntity existingCod = new PaymentEntity();
        existingCod.setPaymentId(12L);
        existingCod.setOrderId(102L);
        existingCod.setPaymentMode(PaymentEntity.PaymentMode.COD);
        existingCod.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);

        when(paymentRepository.findByOrderId(102L)).thenReturn(Optional.of(existingCod));
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.assignCodTransaction(102L);

        assertEquals(PaymentEntity.PaymentStatus.SUCCESS, result.getPaymentStatus());
        verify(orderService, times(1)).updatePaymentStatus(102L, "PAID");
    }

    @Test
    @DisplayName("Idempotency: Reject new checkout payment if already successfully processed")
    void testRejectIfAlreadyPaid() {
        PaymentEntity existing = new PaymentEntity();
        existing.setPaymentId(5L);
        existing.setOrderId(103L);
        existing.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);

        when(paymentRepository.findByOrderId(103L)).thenReturn(Optional.of(existing));

        assertThrows(RuntimeException.class, () -> {
            paymentService.processOfflinePayment(103L, 999.00, "UPI");
        });
    }

    @Test
    @DisplayName("Payment Verification: Process verified Razorpay checkout payment")
    void testProcessRazorpayPayment() {
        when(paymentRepository.findByOrderId(104L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.processRazorpayPayment(
                104L, 1299.00, "order_rzp_12345", "pay_rzp_67890", "test@example.com", "Test User");

        assertNotNull(result);
        assertEquals(PaymentEntity.PaymentStatus.SUCCESS, result.getPaymentStatus());
        assertEquals("pay_rzp_67890", result.getGatewayTransactionId());
        assertEquals("order_rzp_12345", result.getTransactionRef());
        verify(orderService, times(1)).updatePaymentStatus(104L, "PAID");
    }

    @Test
    @DisplayName("Idempotency: Repeated verified Razorpay payment returns existing record without duplicate side-effects")
    void testProcessRazorpayPaymentIdempotent() {
        PaymentEntity existing = new PaymentEntity();
        existing.setPaymentId(20L);
        existing.setOrderId(104L);
        existing.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        existing.setGatewayTransactionId("pay_rzp_67890");

        when(paymentRepository.findByOrderId(104L)).thenReturn(Optional.of(existing));

        PaymentEntity result = paymentService.processRazorpayPayment(
                104L, 1299.00, "order_rzp_12345", "pay_rzp_67890", "test@example.com", "Test User");

        assertSame(existing, result);
        verify(orderService, never()).updatePaymentStatus(eq(104L), anyString());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("State Integrity: Transition from SUCCESS to FAILED is strictly illegal and throws IllegalStateException")
    void testIllegalTransitionSuccessToFailed() {
        PaymentEntity payment = new PaymentEntity();
        payment.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);

        assertThrows(IllegalStateException.class, () -> {
            payment.transitionTo(PaymentEntity.PaymentStatus.FAILED);
        });
    }
}
