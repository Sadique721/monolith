package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.CartItemDTO;
import com.entitykart.monolith.dto.CheckoutRequest;
import com.entitykart.monolith.dto.CouponValidationResponse;
import com.entitykart.monolith.dto.OrderResponse;
import com.entitykart.monolith.service.CartService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    private void verifyOwnership(Long loggedInId, String role, Long requestedId) {
        if (loggedInId != null && !requestedId.equals(loggedInId) && !"ADMIN".equalsIgnoreCase(role)) {
            throw new RuntimeException("Unauthorized: cannot access another customer's cart");
        }
    }

    @PostMapping("/add")
    public void addToCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId,
            @RequestParam Long productId,
            @RequestParam Integer quantity) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.addToCart(customerId, productId, quantity, null);
    }

    @PutMapping("/update")
    public void updateQuantity(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId,
            @RequestParam Long productId,
            @RequestParam Integer quantity) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.updateQuantity(customerId, productId, quantity);
    }

    @DeleteMapping("/remove")
    public void removeItem(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId,
            @RequestParam Long productId) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.removeItem(customerId, productId);
    }

    @DeleteMapping("/clear")
    public void clearCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.clearCart(customerId);
    }

    @GetMapping
    public List<CartItemDTO> getCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartItems(customerId);
    }

    @GetMapping("/{customerId}")
    public List<CartItemDTO> getCartByPath(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @org.springframework.web.bind.annotation.PathVariable Long customerId) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartItems(customerId);
    }

    @GetMapping("/total")
    public Double getCartTotal(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam Long customerId) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartTotal(customerId);
    }

    @PostMapping("/checkout")
    public OrderResponse checkout(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestBody CheckoutRequest request) {
        verifyOwnership(loggedInCustomerId, loggedInUserRole, request.getCustomerId());
        return cartService.checkout(request);
    }

    @PostMapping("/validate-coupon")
    public CouponValidationResponse validateCoupon(
            @RequestParam String code,
            @RequestParam Double cartTotal) {
        return cartService.validateCoupon(code, cartTotal);
    }
}
