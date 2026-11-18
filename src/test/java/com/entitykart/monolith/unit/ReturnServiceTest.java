package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.request.ReturnRequest;
import com.entitykart.monolith.dto.response.ReturnResponse;
import com.entitykart.monolith.entity.ReturnEntity;
import com.entitykart.monolith.repository.ReturnRepository;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.ReturnService;
import com.entitykart.monolith.service.UserService;
import com.entitykart.monolith.service.RefundProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReturnServiceTest {

    @Mock
    private ReturnRepository returnRepository;

    @Mock
    private OrderService orderService;

    @Mock
    private UserService userService;

    @Mock
    private RefundProcessor refundProcessor;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ReturnService returnService;

    private OrderDTO deliveredOrder;
    private ReturnRequest returnRequest;

    @BeforeEach
    void setUp() {
        OrderDTO.OrderItemDTO item = new OrderDTO.OrderItemDTO();
        item.setProductId(101L);
        item.setPrice(499.00);
        item.setQuantity(1);

        deliveredOrder = new OrderDTO();
        deliveredOrder.setOrderId(1L);
        deliveredOrder.setCustomerId(50L);
        deliveredOrder.setOrderStatus("DELIVERED");
        deliveredOrder.setOrderDate(LocalDateTime.now().minusDays(5));
        deliveredOrder.setItems(List.of(item));

        returnRequest = new ReturnRequest();
        returnRequest.setOrderId(1L);
        returnRequest.setProductId(101L);
        returnRequest.setQuantity(1);
        returnRequest.setReason("Item defective");
    }

    @Test
    @DisplayName("Unit Test: Successfully create return for delivered order")
    void testCreateReturnSuccess() {
        when(orderService.getOrder(1L)).thenReturn(deliveredOrder);
        when(returnRepository.existsByOrderIdAndProductIdAndStatusNot(anyLong(), anyLong(), any())).thenReturn(false);

        ReturnEntity savedEntity = new ReturnEntity();
        savedEntity.setReturnId(77L);
        savedEntity.setOrderId(1L);
        savedEntity.setCustomerId(50L);
        savedEntity.setProductId(101L);
        savedEntity.setStatus(ReturnEntity.ReturnStatus.PENDING);
        savedEntity.setRefundAmount(499.00);
        savedEntity.setCreatedAt(LocalDateTime.now());

        when(returnRepository.save(any(ReturnEntity.class))).thenReturn(savedEntity);

        ReturnResponse response = returnService.createReturn(50L, returnRequest);

        assertNotNull(response);
        assertEquals(77L, response.getReturnId());
        assertEquals("PENDING", response.getStatus());
        assertEquals(499.00, response.getRefundAmount());
    }

    @Test
    @DisplayName("Unit Test: Reject return if order is not delivered")
    void testRejectIfNotDelivered() {
        deliveredOrder.setOrderStatus("PLACED");
        when(orderService.getOrder(1L)).thenReturn(deliveredOrder);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            returnService.createReturn(50L, returnRequest);
        });
        assertTrue(ex.getMessage().contains("Return can only be requested for delivered orders"));
    }

    @Test
    @DisplayName("Unit Test: Reject return if order does not belong to customer")
    void testRejectIfWrongCustomer() {
        when(orderService.getOrder(1L)).thenReturn(deliveredOrder);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            returnService.createReturn(999L, returnRequest);
        });
        assertTrue(ex.getMessage().contains("Order does not belong to this customer"));
    }

    @Test
    @DisplayName("Unit Test: Correctly prorate refund amount when coupon/discount was applied")
    void testCreateReturnWithProratedCouponRefund() {
        OrderDTO.OrderItemDTO item1 = new OrderDTO.OrderItemDTO();
        item1.setProductId(101L);
        item1.setPrice(1000.00);
        item1.setQuantity(1);

        OrderDTO.OrderItemDTO item2 = new OrderDTO.OrderItemDTO();
        item2.setProductId(102L);
        item2.setPrice(1000.00);
        item2.setQuantity(1);

        OrderDTO discountedOrder = new OrderDTO();
        discountedOrder.setOrderId(2L);
        discountedOrder.setCustomerId(50L);
        discountedOrder.setOrderStatus("DELIVERED");
        discountedOrder.setOrderDate(LocalDateTime.now().minusDays(2));
        discountedOrder.setItems(List.of(item1, item2));
        discountedOrder.setTotalAmount(1600.00); // 20% discount coupon applied (gross: 2000 -> paid: 1600)

        ReturnRequest req = new ReturnRequest();
        req.setOrderId(2L);
        req.setProductId(101L);
        req.setQuantity(1);
        req.setReason("Item defective");

        when(orderService.getOrder(2L)).thenReturn(discountedOrder);
        when(returnRepository.existsByOrderIdAndProductIdAndStatusNot(2L, 101L, ReturnEntity.ReturnStatus.REJECTED)).thenReturn(false);
        when(returnRepository.save(any(ReturnEntity.class))).thenAnswer(invocation -> {
            ReturnEntity saved = invocation.getArgument(0);
            saved.setReturnId(99L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });

        ReturnResponse response = returnService.createReturn(50L, req);

        assertNotNull(response);
        assertEquals(99L, response.getReturnId());
        // Prorated refund should be 1000 * (1600 / 2000) = 800.00
        assertEquals(800.00, response.getRefundAmount());
    }
}
