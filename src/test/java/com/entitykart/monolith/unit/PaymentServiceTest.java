package com.entitykart.monolith.unit;

import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.PaymentService;
import com.entitykart.monolith.service.UserService;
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
    private OrderService orderService;

    @Mock
    private UserService userService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "environment", "test");
        ReflectionTestUtils.setField(paymentService, "apiLoginId", "dummy_login");
        ReflectionTestUtils.setField(paymentService, "transactionKey", "dummy_key");
    }

    @Test
    @DisplayName("Unit Test: Process Offline Payment (UPI)")
    void testProcessOfflinePaymentUpi() {
        when(paymentRepository.findByOrderId(101L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(PaymentEntity.class))).thenAnswer(i -> i.getArgument(0));

        PaymentEntity result = paymentService.processOfflinePayment(101L, 999.00, "UPI", "cust@example.com", "John Doe");

        assertNotNull(result);
        assertEquals(PaymentEntity.PaymentStatus.SUCCESS, result.getPaymentStatus());
        assertEquals(PaymentEntity.PaymentMode.UPI, result.getPaymentMode());
        assertTrue(result.getTransactionRef().startsWith("UPI_"));
        verify(orderService, times(1)).updatePaymentStatus(101L, "PAID");
    }

    @Test
    @DisplayName("Unit Test: Process COD Payment defaults to PENDING")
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
    @DisplayName("Unit Test: Reject payment if already successfully processed")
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
    @DisplayName("Unit Test: Process Razorpay Payment")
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
}
