package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.OrderDTO;
import com.entitykart.monolith.dto.ReturnRequest;
import com.entitykart.monolith.dto.ReturnResponse;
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
}
