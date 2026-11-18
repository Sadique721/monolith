package com.entitykart.monolith.unit;

import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.mapper.OrderMapper;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private UserService userService;

    @Mock
    private com.entitykart.monolith.repository.ProductRepository productRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderService orderService;

    private CartCheckoutEvent codEvent;
    private CartCheckoutEvent cardEvent;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        CartItemDTO item = new CartItemDTO();
        item.setProductId(101L);
        item.setQuantity(2);
        item.setPrice(500.0);

        codEvent = new CartCheckoutEvent(1L, 10L, List.of(item), 1000.0, "COD");
        cardEvent = new CartCheckoutEvent(1L, 10L, List.of(item), 1000.0, "CARD");

        userDTO = new UserDTO();
        userDTO.setId(1L);
        userDTO.setName("Test User");
        userDTO.setEmail("test@entitykart.com");
    }

    @Test
    @DisplayName("Unit: COD order creation sets order status to PLACED directly")
    void testCreateOrderCOD_SetsStatusPlaced() {
        com.entitykart.monolith.entity.ProductEntity product = new com.entitykart.monolith.entity.ProductEntity();
        product.setProductId(101L);
        product.setProductName("Test Product");
        product.setStockQuantity(50);
        lenient().when(productRepository.findById(101L)).thenReturn(Optional.of(product));
        when(productRepository.deductStockIfAvailable(eq(101L), anyInt())).thenReturn(1);

        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            e.setOrderId(100L);
            return e;
        });
        when(userService.getUserById(1L)).thenReturn(userDTO);
        when(orderMapper.toDTO(any(OrderEntity.class), anyList())).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(e.getOrderId());
            dto.setOrderStatus(e.getOrderStatus().name());
            dto.setPaymentStatus(e.getPaymentStatus().name());
            return dto;
        });

        OrderDTO result = orderService.createOrder(codEvent);

        assertNotNull(result);
        assertEquals("PLACED", result.getOrderStatus(), "COD orders must be PLACED immediately");
        assertEquals("UNPAID", result.getPaymentStatus());
        verify(orderRepository, times(1)).save(argThat(e -> e.getOrderStatus() == OrderEntity.OrderStatus.PLACED));
    }

    @Test
    @DisplayName("Unit: Card gateway order creation sets order status to PENDING_PAYMENT")
    void testCreateOrderCard_SetsStatusPendingPayment() {
        com.entitykart.monolith.entity.ProductEntity product = new com.entitykart.monolith.entity.ProductEntity();
        product.setProductId(101L);
        product.setProductName("Test Product");
        product.setStockQuantity(50);
        lenient().when(productRepository.findById(101L)).thenReturn(Optional.of(product));
        when(productRepository.deductStockIfAvailable(eq(101L), anyInt())).thenReturn(1);

        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            e.setOrderId(101L);
            return e;
        });
        when(userService.getUserById(1L)).thenReturn(userDTO);
        when(orderMapper.toDTO(any(OrderEntity.class), anyList())).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(e.getOrderId());
            dto.setOrderStatus(e.getOrderStatus().name());
            return dto;
        });

        OrderDTO result = orderService.createOrder(cardEvent);

        assertNotNull(result);
        assertEquals("PENDING_PAYMENT", result.getOrderStatus(), "Card orders must await gateway verification");
        verify(orderRepository, times(1)).save(argThat(e -> e.getOrderStatus() == OrderEntity.OrderStatus.PENDING_PAYMENT));
    }

    @Test
    @DisplayName("Unit: Payment approval upgrades PENDING_PAYMENT to PLACED")
    void testUpdatePaymentStatusPaid_UpgradesPendingPaymentToPlaced() {
        OrderEntity existing = new OrderEntity();
        existing.setOrderId(200L);
        existing.setCustomerId(1L);
        existing.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);
        existing.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);

        when(orderRepository.findById(200L)).thenReturn(Optional.of(existing));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(i -> i.getArgument(0));

        orderService.updatePaymentStatus(200L, "PAID");

        assertEquals(OrderEntity.OrderStatus.PLACED, existing.getOrderStatus(), "Order status must upgrade to PLACED on PAID");
        assertEquals(OrderEntity.PaymentStatus.PAID, existing.getPaymentStatus());
        verify(orderRepository).save(existing);
    }

    @Test
    @DisplayName("Unit: Customer view filters out PENDING_PAYMENT orders")
    void testGetOrdersByCustomer_CustomerViewExcludesPendingPayment() {
        Pageable pageable = PageRequest.of(0, 10);
        OrderEntity placedOrder = new OrderEntity();
        placedOrder.setOrderId(301L);
        placedOrder.setCustomerId(1L);
        placedOrder.setOrderStatus(OrderEntity.OrderStatus.PLACED);

        when(orderRepository.findByCustomerIdAndOrderStatusNotOrderByOrderDateDesc(
                1L, OrderEntity.OrderStatus.PENDING_PAYMENT, pageable))
                .thenReturn(new PageImpl<>(List.of(placedOrder)));
        when(orderItemRepository.findByOrderId(301L)).thenReturn(Collections.emptyList());
        when(orderMapper.toDTO(any(OrderEntity.class), anyList())).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(e.getOrderId());
            dto.setOrderStatus(e.getOrderStatus().name());
            return dto;
        });

        Page<OrderDTO> result = orderService.getOrdersByCustomer(1L, pageable, false);

        assertEquals(1, result.getTotalElements());
        assertEquals("PLACED", result.getContent().get(0).getOrderStatus());
        verify(orderRepository).findByCustomerIdAndOrderStatusNotOrderByOrderDateDesc(1L, OrderEntity.OrderStatus.PENDING_PAYMENT, pageable);
        verify(orderRepository, never()).findByCustomerIdOrderByOrderDateDesc(anyLong(), any());
    }

    @Test
    @DisplayName("Unit: Admin view includes all orders without filtering PENDING_PAYMENT")
    void testGetOrdersByCustomer_AdminViewIncludesAllOrders() {
        Pageable pageable = PageRequest.of(0, 10);
        OrderEntity pendingPaymentOrder = new OrderEntity();
        pendingPaymentOrder.setOrderId(302L);
        pendingPaymentOrder.setCustomerId(1L);
        pendingPaymentOrder.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);

        when(orderRepository.findByCustomerIdOrderByOrderDateDesc(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(pendingPaymentOrder)));
        when(orderItemRepository.findByOrderId(302L)).thenReturn(Collections.emptyList());
        when(orderMapper.toDTO(any(OrderEntity.class), anyList())).thenAnswer(i -> {
            OrderEntity e = i.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(e.getOrderId());
            dto.setOrderStatus(e.getOrderStatus().name());
            return dto;
        });

        Page<OrderDTO> result = orderService.getOrdersByCustomer(1L, pageable, true);

        assertEquals(1, result.getTotalElements());
        assertEquals("PENDING_PAYMENT", result.getContent().get(0).getOrderStatus());
        verify(orderRepository).findByCustomerIdOrderByOrderDateDesc(1L, pageable);
    }
}
