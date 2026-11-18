package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.request.GuestCartItemDTO;
import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.CartItemEntity;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.service.CartService;
import com.entitykart.monolith.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.Spy;
import com.entitykart.monolith.mapper.CartMapper;

@ExtendWith(MockitoExtension.class)
public class GuestCartMergeTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductService productService;

    @Spy
    private CartMapper cartMapper = new CartMapper();

    @InjectMocks
    private CartService cartService;

    @Test
    @DisplayName("Guest Cart: Anonymous guest items merge into user DB cart upon login")
    void testMergeGuestCartIntoUserAccount() {
        Long customerId = 50L;

        GuestCartItemDTO guestItem1 = new GuestCartItemDTO();
        guestItem1.setProductId(10L);
        guestItem1.setQuantity(2);

        GuestCartItemDTO guestItem2 = new GuestCartItemDTO();
        guestItem2.setProductId(20L);
        guestItem2.setQuantity(1);

        ProductDTO prod1 = new ProductDTO();
        prod1.setProductId(10L);
        prod1.setProductName("Smart Watch");
        prod1.setPrice(new BigDecimal("2999.00"));
        prod1.setStockQuantity(50);
        prod1.setStatus("Available");

        ProductDTO prod2 = new ProductDTO();
        prod2.setProductId(20L);
        prod2.setProductName("Wireless Earbuds");
        prod2.setPrice(new BigDecimal("1499.00"));
        prod2.setStockQuantity(30);
        prod2.setStatus("Available");

        when(productService.getProduct(10L)).thenReturn(prod1);
        when(productService.getProduct(20L)).thenReturn(prod2);

        when(cartRepository.findByCustomerIdAndProductId(customerId, 10L)).thenReturn(Optional.empty());
        when(cartRepository.findByCustomerIdAndProductId(customerId, 20L)).thenReturn(Optional.empty());

        CartItemEntity savedItem1 = new CartItemEntity();
        savedItem1.setCartItemId(101L);
        savedItem1.setCustomerId(customerId);
        savedItem1.setProductId(10L);
        savedItem1.setQuantity(2);
        savedItem1.setPrice(2999.00);

        CartItemEntity savedItem2 = new CartItemEntity();
        savedItem2.setCartItemId(102L);
        savedItem2.setCustomerId(customerId);
        savedItem2.setProductId(20L);
        savedItem2.setQuantity(1);
        savedItem2.setPrice(1499.00);

        when(cartRepository.findByCustomerId(customerId)).thenReturn(List.of(savedItem1, savedItem2));

        List<CartItemDTO> merged = cartService.mergeGuestCart(customerId, List.of(guestItem1, guestItem2));

        assertNotNull(merged);
        assertEquals(2, merged.size());
        verify(cartRepository, times(2)).save(any(CartItemEntity.class));
    }
}
