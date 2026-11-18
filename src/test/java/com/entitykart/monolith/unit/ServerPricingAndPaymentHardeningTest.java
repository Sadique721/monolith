package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.service.CouponService;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.UserService;
import com.entitykart.monolith.mapper.OrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ServerPricingAndPaymentHardeningTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserService userService;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private OrderService orderService;

    private ProductEntity mockProduct;

    @BeforeEach
    void setUp() {
        mockProduct = new ProductEntity();
        mockProduct.setProductId(10L);
        mockProduct.setProductName("Premium Noise-Cancelling Headphones");
        mockProduct.setPrice(new BigDecimal("4999.00"));
        mockProduct.setStockQuantity(50);
    }

    @Test
    @DisplayName("Financial Security: Client price tampering is discarded; DB authoritative price is enforced")
    void testClientPriceTamperingDiscarded() {
        when(productRepository.deductStockIfAvailable(10L, 2)).thenReturn(1);
        when(productRepository.findById(10L)).thenReturn(Optional.of(mockProduct));

        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            entity.setOrderId(99L);
            return entity;
        });

        when(orderMapper.toDTO(any(), any())).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(entity.getOrderId());
            dto.setTotalAmount(entity.getTotalAmount());
            dto.setOrderStatus(entity.getOrderStatus() != null ? entity.getOrderStatus().name() : null);
            return dto;
        });

        // Attacker tampers request to claim price is ₹1.00 and total is ₹2.00
        CartItemDTO tamperedItem = new CartItemDTO();
        tamperedItem.setProductId(10L);
        tamperedItem.setQuantity(2);
        tamperedItem.setPrice(1.00);

        CartCheckoutEvent tamperedEvent = new CartCheckoutEvent(
                1L,
                5L,
                List.of(tamperedItem),
                2.00,
                "COD"
        );

        OrderDTO createdOrder = orderService.createOrder(tamperedEvent);

        // Authoritative: 4999.00 * 2 = 9998.00
        assertEquals(9998.00, createdOrder.getTotalAmount(), 0.001,
                "Authoritative server price must be 9998.00 regardless of tampered client payload");
    }

    @Test
    @DisplayName("Payment Security: UPI payment orders must remain PENDING_PAYMENT until verified")
    void testUpiPaymentPendingPayment() {
        when(productRepository.deductStockIfAvailable(10L, 1)).thenReturn(1);
        when(productRepository.findById(10L)).thenReturn(Optional.of(mockProduct));

        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            entity.setOrderId(100L);
            return entity;
        });

        when(orderMapper.toDTO(any(), any())).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(entity.getOrderId());
            dto.setTotalAmount(entity.getTotalAmount());
            dto.setOrderStatus(entity.getOrderStatus() != null ? entity.getOrderStatus().name() : null);
            return dto;
        });

        CartItemDTO item = new CartItemDTO();
        item.setProductId(10L);
        item.setQuantity(1);
        item.setPrice(4999.00);

        CartCheckoutEvent upiEvent = new CartCheckoutEvent(
                1L,
                5L,
                List.of(item),
                4999.00,
                "UPI"
        );

        OrderDTO createdOrder = orderService.createOrder(upiEvent);

        assertEquals("PENDING_PAYMENT", createdOrder.getOrderStatus(),
                "UPI orders must start in PENDING_PAYMENT, preventing instant free order placement");
    }

    @Test
    @DisplayName("Payment Lifecycle: COD orders are confirmed as PLACED immediately")
    void testCodPaymentPlaced() {
        when(productRepository.deductStockIfAvailable(10L, 1)).thenReturn(1);
        when(productRepository.findById(10L)).thenReturn(Optional.of(mockProduct));

        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            entity.setOrderId(101L);
            return entity;
        });

        when(orderMapper.toDTO(any(), any())).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            OrderDTO dto = new OrderDTO();
            dto.setOrderId(entity.getOrderId());
            dto.setTotalAmount(entity.getTotalAmount());
            dto.setOrderStatus(entity.getOrderStatus() != null ? entity.getOrderStatus().name() : null);
            return dto;
        });

        CartItemDTO item = new CartItemDTO();
        item.setProductId(10L);
        item.setQuantity(1);
        item.setPrice(4999.00);

        CartCheckoutEvent codEvent = new CartCheckoutEvent(
                1L,
                5L,
                List.of(item),
                4999.00,
                "COD"
        );

        OrderDTO createdOrder = orderService.createOrder(codEvent);

        assertEquals("PLACED", createdOrder.getOrderStatus(),
                "COD orders are confirmed as PLACED upon creation");
    }
}
