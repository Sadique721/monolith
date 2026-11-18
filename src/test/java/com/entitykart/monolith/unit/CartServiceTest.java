package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.CartItemEntity;
import com.entitykart.monolith.mapper.CartMapper;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.service.CartService;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductService productService;

    @Mock
    private OrderService orderService;

    @Mock
    private CartMapper cartMapper;

    @InjectMocks
    private CartService cartService;

    private ProductDTO product;

    @BeforeEach
    void setUp() {
        product = new ProductDTO();
        product.setProductId(10L);
        product.setProductName("Smart Headphones");
        product.setPrice(BigDecimal.valueOf(1999.00));
        product.setStockQuantity(25);
        product.setStatus("ACTIVE");
    }

    @Test
    @DisplayName("Unit Test: Successfully add item to empty cart")
    void testAddToCartNewItem() {
        when(productService.getProduct(10L)).thenReturn(product);
        when(cartRepository.findByCustomerIdAndProductId(1L, 10L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(CartItemEntity.class))).thenAnswer(i -> i.getArgument(0));

        assertDoesNotThrow(() -> {
            cartService.addToCart(1L, 10L, 2, 1999.00);
        });

        verify(cartRepository, times(1)).save(any(CartItemEntity.class));
    }

    @Test
    @DisplayName("Unit Test: Reject adding product when stock is insufficient")
    void testAddToCartInsufficientStock() {
        product.setStockQuantity(1);
        when(productService.getProduct(10L)).thenReturn(product);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            cartService.addToCart(1L, 10L, 5, 1999.00);
        });

        assertTrue(ex.getMessage().contains("Insufficient stock"));
    }

    @Test
    @DisplayName("Unit Test: Reject invalid quantity <= 0")
    void testAddToCartInvalidQuantity() {
        assertThrows(RuntimeException.class, () -> {
            cartService.addToCart(1L, 10L, 0, 1999.00);
        });
        assertThrows(RuntimeException.class, () -> {
            cartService.addToCart(1L, 10L, -2, 1999.00);
        });
    }

    @Test
    @DisplayName("Unit Test: Successfully merge guest cart items into customer cart")
    void testMergeGuestCartSuccess() {
        when(productService.getProduct(10L)).thenReturn(product);
        when(cartRepository.findByCustomerIdAndProductId(1L, 10L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(CartItemEntity.class))).thenAnswer(i -> i.getArgument(0));

        com.entitykart.monolith.dto.request.GuestCartItemDTO guestItem = new com.entitykart.monolith.dto.request.GuestCartItemDTO();
        guestItem.setProductId(10L);
        guestItem.setQuantity(3);

        assertDoesNotThrow(() -> {
            cartService.mergeGuestCart(1L, java.util.List.of(guestItem));
        });

        verify(cartRepository, times(1)).save(any(CartItemEntity.class));
    }

    @Test
    @DisplayName("Unit Test: Merge guest cart handles empty list gracefully")
    void testMergeGuestCartEmptyList() {
        assertDoesNotThrow(() -> {
            cartService.mergeGuestCart(1L, java.util.Collections.emptyList());
            cartService.mergeGuestCart(1L, null);
        });
        verify(cartRepository, never()).save(any(CartItemEntity.class));
    }
}
