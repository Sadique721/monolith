package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.service.InvoiceService;
import com.entitykart.monolith.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private OrderController orderController;

    private Pageable pageable;
    private OrderDTO order1;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10);
        order1 = new OrderDTO();
        order1.setOrderId(100L);
        order1.setCustomerId(5L);
        order1.setOrderStatus("PLACED");
        order1.setTotalAmount(1500.0);
    }

    @Test
    @DisplayName("Controller Test: Customer retrieves their own orders with isAdmin = false")
    void testGetCustomerOrders_CustomerSelf() {
        Page<OrderDTO> mockPage = new PageImpl<>(List.of(order1));
        when(orderService.getOrdersByCustomer(5L, pageable, false)).thenReturn(mockPage);

        Page<OrderDTO> result = orderController.getCustomerOrders(5L, pageable, 5L, "USER");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(orderService).getOrdersByCustomer(5L, pageable, false);
    }

    @Test
    @DisplayName("Controller Test: Admin retrieves customer orders with isAdmin = true")
    void testGetCustomerOrders_Admin() {
        Page<OrderDTO> mockPage = new PageImpl<>(List.of(order1));
        when(orderService.getOrdersByCustomer(5L, pageable, true)).thenReturn(mockPage);

        Page<OrderDTO> result = orderController.getCustomerOrders(5L, pageable, 1L, "ADMIN");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(orderService).getOrdersByCustomer(5L, pageable, true);
    }

    @Test
    @DisplayName("Controller Test: Unauthorized user cannot view other customer's orders")
    void testGetCustomerOrders_UnauthorizedUser() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            orderController.getCustomerOrders(5L, pageable, 9L, "USER");
        });

        assertTrue(ex.getMessage().contains("Unauthorized"));
        verify(orderService, never()).getOrdersByCustomer(anyLong(), any(), anyBoolean());
    }
}
