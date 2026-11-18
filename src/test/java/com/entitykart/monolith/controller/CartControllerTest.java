package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.request.GuestCartItemDTO;
import com.entitykart.monolith.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    @Mock
    private CartService cartService;

    @InjectMocks
    private CartController cartController;

    private List<GuestCartItemDTO> sampleGuestItems;

    @BeforeEach
    void setUp() {
        GuestCartItemDTO item1 = new GuestCartItemDTO();
        item1.setProductId(10L);
        item1.setQuantity(2);

        GuestCartItemDTO item2 = new GuestCartItemDTO();
        item2.setProductId(20L);
        item2.setQuantity(1);

        sampleGuestItems = List.of(item1, item2);
    }

    @Test
    @DisplayName("Controller Test: Customer merges their own guest cart successfully")
    void testMergeGuestCart_Success() {
        assertDoesNotThrow(() -> {
            cartController.mergeGuestCart(5L, "USER", 5L, sampleGuestItems);
        });

        verify(cartService, times(1)).mergeGuestCart(5L, sampleGuestItems);
    }

    @Test
    @DisplayName("Controller Test: Admin can merge guest cart on behalf of any customer")
    void testMergeGuestCart_AdminAllowed() {
        assertDoesNotThrow(() -> {
            cartController.mergeGuestCart(1L, "ADMIN", 5L, sampleGuestItems);
        });

        verify(cartService, times(1)).mergeGuestCart(5L, sampleGuestItems);
    }

    @Test
    @DisplayName("Controller Test: Unauthorized customer cannot merge into another customer's cart")
    void testMergeGuestCart_UnauthorizedCustomerRejected() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            cartController.mergeGuestCart(8L, "USER", 5L, sampleGuestItems);
        });

        assertTrue(ex.getMessage().contains("Unauthorized"));
        verify(cartService, never()).mergeGuestCart(anyLong(), any());
    }
}
