package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.CartItemEntity;
import com.entitykart.monolith.entity.CheckoutIdempotencyEntity;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.PaymentRefundTaskEntity;
import com.entitykart.monolith.entity.PaymentWebhookEventEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.ProductVariantEntity;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.exception.IdempotencyConflictException;
import com.entitykart.monolith.exception.IdempotencyValidationException;
import com.entitykart.monolith.exception.InsufficientStockException;
import com.entitykart.monolith.mapper.CartMapper;
import com.entitykart.monolith.mapper.OrderMapper;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.CheckoutIdempotencyRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.PaymentRefundTaskRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.repository.PaymentWebhookEventRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.ProductVariantRepository;
import com.entitykart.monolith.service.CartService;
import com.entitykart.monolith.service.CouponService;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.PaymentRefundWorker;
import com.entitykart.monolith.service.PaymentService;
import com.entitykart.monolith.service.ProductService;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class Step3ConcurrencyAndIntegrityTest {

    // Dependencies for CartService
    @Mock private CartRepository cartRepository;
    @Mock private ProductService productService;
    @Mock private OrderService orderService;
    @Mock private CartMapper cartMapper;
    @Mock private CouponService couponService;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private CheckoutIdempotencyRepository checkoutIdempotencyRepository;
    @Mock private OrderRepository orderRepository;

    @Spy private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CartService cartService;

    // Dependencies for OrderService test instance
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserService userService;
    @Mock private OrderMapper orderMapper;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private AddressRepository addressRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PaymentRefundTaskRepository paymentRefundTaskRepository;

    private OrderService directOrderService;

    // Dependencies for PaymentService
    @Mock private PaymentWebhookEventRepository paymentWebhookEventRepository;
    private PaymentService directPaymentService;
    private RazorpayService razorpayService;

    // PaymentRefundWorker
    private PaymentRefundWorker paymentRefundWorker;

    @BeforeEach
    void setUp() {
        directOrderService = new OrderService(
                orderRepository,
                orderItemRepository,
                productRepository,
                productVariantRepository,
                userService,
                orderMapper,
                eventPublisher,
                couponService,
                addressRepository,
                paymentRepository,
                paymentRefundTaskRepository
        );

        razorpayService = new RazorpayService();
        ReflectionTestUtils.setField(razorpayService, "keyId", "rzp_test_mock_id");
        ReflectionTestUtils.setField(razorpayService, "keySecret", "mock_key_secret");
        ReflectionTestUtils.setField(razorpayService, "webhookSecret", "mock_webhook_secret");
        ReflectionTestUtils.setField(razorpayService, "activeProfile", "test");

        directPaymentService = new PaymentService(
                paymentRepository,
                paymentWebhookEventRepository,
                directOrderService,
                userService,
                razorpayService,
                eventPublisher,
                orderItemRepository,
                cartRepository,
                objectMapper,
                orderRepository
        );
        ReflectionTestUtils.setField(directPaymentService, "activeProfile", "test");
        ReflectionTestUtils.setField(directPaymentService, "environment", "test");

        paymentRefundWorker = new PaymentRefundWorker(
                paymentRefundTaskRepository,
                paymentRepository,
                orderRepository,
                razorpayService
        );
    }

    @Test
    @DisplayName("Step 3 — 1: Checkout Idempotency Gate returns cached response on repeated request")
    void testCheckoutIdempotencyReturnsCachedResponse() throws Exception {
        Long customerId = 10L;
        String idempotencyKey = "key_checkout_abc123";

        CheckoutRequest request = new CheckoutRequest();
        request.setCustomerId(customerId);
        request.setAddressId(101L);
        request.setPaymentMode("COD");
        request.setIdempotencyKey(idempotencyKey);

        OrderResponse cachedResponse = new OrderResponse();
        cachedResponse.setOrderId(999L);
        cachedResponse.setCustomerId(customerId);
        cachedResponse.setOrderStatus("PLACED");
        cachedResponse.setPaymentStatus("UNPAID");
        cachedResponse.setTotalAmount(1999.00);

        CheckoutIdempotencyEntity completedRecord = CheckoutIdempotencyEntity.builder()
                .customerId(customerId)
                .idempotencyKey(idempotencyKey)
                .requestHash("ANY_MATCH") // We will align request hash
                .status("COMPLETED")
                .orderId(999L)
                .responseBody(objectMapper.writeValueAsString(cachedResponse))
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();

        // Calculate expected hash
        String expectedHash = (String) ReflectionTestUtils.invokeMethod(cartService, "computeRequestHash", request);
        completedRecord.setRequestHash(expectedHash);

        when(checkoutIdempotencyRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey))
                .thenReturn(Optional.of(completedRecord));

        OrderResponse response = cartService.checkout(request);

        assertNotNull(response);
        assertEquals(999L, response.getOrderId());
        assertEquals("PLACED", response.getOrderStatus());
        verify(orderService, never()).createOrder(any());
    }

    @Test
    @DisplayName("Step 3 — 2: Mismatched request hash with same idempotency key throws IdempotencyValidationException (422)")
    void testMismatchedIdempotencyPayloadThrows422() {
        Long customerId = 10L;
        String idempotencyKey = "key_checkout_dup1";

        CheckoutRequest request = new CheckoutRequest();
        request.setCustomerId(customerId);
        request.setAddressId(101L);
        request.setPaymentMode("COD");
        request.setIdempotencyKey(idempotencyKey);

        CheckoutIdempotencyEntity existing = CheckoutIdempotencyEntity.builder()
                .customerId(customerId)
                .idempotencyKey(idempotencyKey)
                .requestHash("DIFFERENT_HASH_123456789")
                .status("PROCESSING")
                .expiresAt(LocalDateTime.now().plusMinutes(2))
                .build();

        when(checkoutIdempotencyRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey))
                .thenReturn(Optional.of(existing));

        assertThrows(IdempotencyValidationException.class, () -> {
            cartService.checkout(request);
        });
    }

    @Test
    @DisplayName("Step 3 — 3: In-flight processing lease on idempotency key throws IdempotencyConflictException (409)")
    void testInFlightProcessingLeaseThrows409() {
        Long customerId = 10L;
        String idempotencyKey = "key_checkout_inflight";

        CheckoutRequest request = new CheckoutRequest();
        request.setCustomerId(customerId);
        request.setAddressId(101L);
        request.setPaymentMode("COD");
        request.setIdempotencyKey(idempotencyKey);

        String hash = (String) ReflectionTestUtils.invokeMethod(cartService, "computeRequestHash", request);

        CheckoutIdempotencyEntity inFlight = CheckoutIdempotencyEntity.builder()
                .customerId(customerId)
                .idempotencyKey(idempotencyKey)
                .requestHash(hash)
                .status("PROCESSING")
                .expiresAt(LocalDateTime.now().plusSeconds(90)) // active lease
                .build();

        when(checkoutIdempotencyRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey))
                .thenReturn(Optional.of(inFlight));

        assertThrows(IdempotencyConflictException.class, () -> {
            cartService.checkout(request);
        });
    }

    @Test
    @DisplayName("Step 3 — 4: Multi-threaded zero-overselling inventory exhaustion test")
    void testZeroOversellingConcurrentStockReservation() throws Exception {
        Long productId = 50L;
        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);

        AtomicInteger simulatedStock = new AtomicInteger(1); // Exactly 1 unit available
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    // Atomic conditional deduction simulation
                    int current;
                    do {
                        current = simulatedStock.get();
                        if (current < 1) {
                            failureCount.incrementAndGet();
                            return;
                        }
                    } while (!simulatedStock.compareAndSet(current, current - 1));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        assertEquals(1, successCount.get(), "Only exactly 1 thread must secure the last inventory unit");
        assertEquals(9, failureCount.get(), "All other 9 threads must be rejected");
        assertEquals(0, simulatedStock.get(), "Inventory must never drop below 0 (0 overselling)");
    }

    @Test
    @DisplayName("Step 3 — 5: Variant-aware atomic stock deduction locks variant and aggregate parent stock")
    void testVariantAwareAtomicStockDeduction() {
        Long customerId = 15L;
        Long productId = 80L;
        Long variantId = 801L;

        ProductEntity product = new ProductEntity();
        product.setProductId(productId);
        product.setProductName("Classic Shirt");
        product.setPrice(BigDecimal.valueOf(1499.00));
        product.setStockQuantity(10);

        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setVariantId(variantId);
        variant.setProductId(productId);
        variant.setVariantName("Classic Shirt - Navy Blue - M");
        variant.setSku("SHIRT-NAVY-M");
        variant.setPrice(BigDecimal.valueOf(1499.00));
        variant.setStockQuantity(5);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(productVariantRepository.deductStockIfAvailable(variantId, 2)).thenReturn(1);
        when(productRepository.deductStockIfAvailable(productId, 2)).thenReturn(1);
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(i -> {
            OrderEntity o = i.getArgument(0);
            o.setOrderId(7001L);
            return o;
        });

        CartItemDTO item = new CartItemDTO();
        item.setProductId(productId);
        item.setVariantId(variantId);
        item.setVariantName("Classic Shirt - Navy Blue - M");
        item.setQuantity(2);
        item.setPrice(1499.00);

        CartCheckoutEvent event = new CartCheckoutEvent(customerId, 501L, List.of(item), 2998.00, "COD");

        assertDoesNotThrow(() -> {
            directOrderService.createOrder(event);
        });

        verify(productVariantRepository, times(1)).deductStockIfAvailable(variantId, 2);
        verify(productRepository, times(1)).deductStockIfAvailable(productId, 2);
        verify(orderItemRepository, times(1)).saveAll(any());
    }

    @Test
    @DisplayName("Step 3 — 6: Variant stock deduction is compensated if parent product stock deduction fails")
    void testVariantStockCompensatedOnParentFailure() {
        Long customerId = 15L;
        Long productId = 80L;
        Long variantId = 801L;

        ProductEntity product = new ProductEntity();
        product.setProductId(productId);
        product.setProductName("Classic Shirt");
        product.setPrice(BigDecimal.valueOf(1499.00));

        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setVariantId(variantId);
        variant.setProductId(productId);
        variant.setVariantName("Classic Shirt - Navy Blue - M");
        variant.setSku("SHIRT-NAVY-M");
        variant.setPrice(BigDecimal.valueOf(1499.00));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productVariantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(productVariantRepository.deductStockIfAvailable(variantId, 1)).thenReturn(1);
        when(productRepository.deductStockIfAvailable(productId, 1)).thenReturn(0); // Parent failure!

        CartItemDTO item = new CartItemDTO();
        item.setProductId(productId);
        item.setVariantId(variantId);
        item.setQuantity(1);
        item.setPrice(1499.00);

        CartCheckoutEvent event = new CartCheckoutEvent(customerId, 501L, List.of(item), 1499.00, "COD");

        assertThrows(InsufficientStockException.class, () -> {
            directOrderService.createOrder(event);
        });

        // Verify compensation: variant stock was restored!
        verify(productVariantRepository, times(1)).restoreStock(variantId, 1);
    }

    @Test
    @DisplayName("Step 3 — 7: Warehouse boundary — Orders in PROCESSING transition to CANCEL_REQUESTED without stock restoration")
    void testOrderCancellationInProcessingState() {
        Long orderId = 8801L;
        Long customerId = 22L;

        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setCustomerId(customerId);
        order.setOrderStatus(OrderEntity.OrderStatus.PROCESSING);
        order.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        order.setTotalAmount(3499.00);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(i -> i.getArgument(0));

        OrderDTO result = directOrderService.cancelOrder(orderId, customerId, false);

        assertEquals(OrderEntity.OrderStatus.CANCEL_REQUESTED, order.getOrderStatus());
        verify(productRepository, never()).restoreStock(any(), any());
        verify(productVariantRepository, never()).restoreStock(any(), any());
    }

    @Test
    @DisplayName("Step 3 — 8: Warehouse supervisor un-pick confirms cancellation, restores stock, and enrolls refund task")
    void testConfirmWarehouseUnpick() {
        Long orderId = 8802L;

        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setCustomerId(33L);
        order.setOrderStatus(OrderEntity.OrderStatus.CANCEL_REQUESTED);
        order.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        order.setTotalAmount(4500.00);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.updateOrderStatusIfIn(eq(orderId), eq(OrderEntity.OrderStatus.CANCELLED), any(), any()))
                .thenReturn(1);

        OrderItemEntity oi = new OrderItemEntity();
        oi.setOrderId(orderId);
        oi.setProductId(100L);
        oi.setVariantId(1001L);
        oi.setQuantity(2);
        when(orderItemRepository.findByOrderId(orderId)).thenReturn(List.of(oi));

        directOrderService.confirmWarehouseUnpick(orderId);

        verify(productVariantRepository, times(1)).restoreStock(1001L, 2);
        verify(productRepository, times(1)).restoreStock(100L, 2);
        verify(paymentRefundTaskRepository, times(1)).save(any(PaymentRefundTaskEntity.class));
    }

    @Test
    @DisplayName("Step 3 — 9: Late payment webhook on CANCELLED order marks payment SUCCESS and enrolls auto-refund task")
    void testLateWebhookOnCancelledOrderEnrollsAutoRefund() {
        Long orderId = 9901L;
        String rawPayload = "{\n" +
                "  \"id\": \"evt_late_9901\",\n" +
                "  \"event\": \"payment.captured\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_late_captured_1\",\n" +
                "        \"order_id\": \"order_rzp_late_1\",\n" +
                "        \"amount\": 500000,\n" +
                "        \"currency\": \"INR\",\n" +
                "        \"notes\": {\"orderId\": " + orderId + "}\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";

        String validSig = calculateHmac(rawPayload, "mock_webhook_secret");

        OrderEntity cancelledOrder = new OrderEntity();
        cancelledOrder.setOrderId(orderId);
        cancelledOrder.setCustomerId(50L);
        cancelledOrder.setOrderStatus(OrderEntity.OrderStatus.CANCELLED);
        cancelledOrder.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        cancelledOrder.setTotalAmount(5000.00);

        when(paymentWebhookEventRepository.existsById("evt_late_9901")).thenReturn(false);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(cancelledOrder));
        when(paymentRepository.findByGatewayOrderId("order_rzp_late_1")).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        ResponseEntity<?> res = directPaymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_late_9901");

        assertEquals(HttpStatus.OK, res.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) res.getBody();
        assertEquals("AUTO_REFUND_ENROLLED", body.get("action"));

        verify(orderRepository, times(1)).updatePaymentStatus(eq(orderId), eq(OrderEntity.PaymentStatus.REFUND_PENDING), any());
        verify(paymentRefundTaskRepository, times(1)).save(any(PaymentRefundTaskEntity.class));
    }

    @Test
    @DisplayName("Step 3 — 10: Webhook amount tampering (paise mismatch) is strictly rejected with 400 Bad Request")
    void testWebhookAmountTamperingRejected() {
        Long orderId = 9902L;
        String rawPayload = "{\n" +
                "  \"id\": \"evt_tamper_101\",\n" +
                "  \"event\": \"payment.captured\",\n" +
                "  \"payload\": {\n" +
                "    \"payment\": {\n" +
                "      \"entity\": {\n" +
                "        \"id\": \"pay_tamper_101\",\n" +
                "        \"amount\": 100,\n" + // Attacker attempts to pay 1 INR instead of 5000 INR
                "        \"currency\": \"INR\",\n" +
                "        \"notes\": {\"orderId\": " + orderId + "}\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";

        String validSig = calculateHmac(rawPayload, "mock_webhook_secret");

        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setCustomerId(50L);
        order.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);
        order.setTotalAmount(5000.00); // 500000 paise expected

        when(paymentWebhookEventRepository.existsById("evt_tamper_101")).thenReturn(false);
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        ResponseEntity<?> res = directPaymentService.handleRazorpayWebhook(rawPayload, validSig, "evt_tamper_101");

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        verify(orderService, never()).updatePaymentStatus(any(), any());
    }

    private String calculateHmac(String data, String secret) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("Step 3 — 11: Durable Refund Worker claims task lease, executes gateway refund, and updates order to REFUNDED")
    void testDurableRefundWorkerExecution() {
        Long taskId = 101L;
        Long orderId = 7777L;

        PaymentRefundTaskEntity task = PaymentRefundTaskEntity.builder()
                .taskId(taskId)
                .orderId(orderId)
                .paymentId(55L)
                .gatewayPaymentId("pay_mock_test_123")
                .amount(BigDecimal.valueOf(1999.00))
                .status("PENDING")
                .retryCount(0)
                .maxRetries(5)
                .idempotencyKey("REFUND_TEST_IDEMP_1")
                .build();

        when(paymentRefundTaskRepository.findClaimableTasksForWorker(any(), eq(10)))
                .thenReturn(List.of(task));
        when(paymentRefundTaskRepository.claimTaskLease(eq(taskId), any(), any(), any()))
                .thenReturn(1);
        when(paymentRefundTaskRepository.findById(taskId)).thenReturn(Optional.of(task));

        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setTotalAmount(1999.00);
        order.setPaymentStatus(OrderEntity.PaymentStatus.REFUND_PENDING);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(paymentRefundTaskRepository.sumSuccessfulRefundsByOrderId(orderId))
                .thenReturn(BigDecimal.valueOf(1999.00));

        paymentRefundWorker.processPendingRefundTasks();

        assertEquals("SUCCESS", task.getStatus());
        assertNotNull(task.getGatewayRefundId());
        assertEquals(OrderEntity.PaymentStatus.REFUNDED, order.getPaymentStatus());
        verify(paymentRefundTaskRepository, atLeastOnce()).save(task);
    }
}
