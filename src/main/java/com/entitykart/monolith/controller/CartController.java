package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.response.CouponValidationResponse;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.service.CartService;
import com.entitykart.monolith.exception.UnauthorizedException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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

    private Long resolveCustomerId(Long loggedInId, String role, Long requestedId) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
        if (loggedInId != null) {
            if (requestedId != null && !requestedId.equals(loggedInId) && !isAdmin) {
                throw new UnauthorizedException("Unauthorized: cannot access another customer's cart");
            }
            return (requestedId != null && isAdmin) ? requestedId : loggedInId;
        }
        throw new UnauthorizedException("Unauthorized: Missing authentication");
    }

    @PostMapping("/add")
    public void addToCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId,
            @RequestParam Integer quantity) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.addToCart(targetId, productId, variantId, quantity, null);
    }

    @PatchMapping("/update")
    public void updateQuantity(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId,
            @RequestParam Integer quantity) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.updateQuantity(targetId, productId, variantId, quantity);
    }

    @DeleteMapping("/remove")
    public void removeItem(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.removeItem(targetId, productId, variantId);
    }

    @DeleteMapping("/clear")
    public void clearCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.clearCart(targetId);
    }

    @GetMapping
    public List<CartItemDTO> getCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartItems(targetId);
    }

    @GetMapping("/{customerId}")
    public List<CartItemDTO> getCartByPath(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @org.springframework.web.bind.annotation.PathVariable Long customerId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartItems(targetId);
    }

    @GetMapping("/total")
    public Double getCartTotal(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        return cartService.getCartTotal(targetId);
    }

    @PostMapping("/checkout")
    public OrderResponse checkout(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CheckoutRequest request) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, request.getCustomerId());
        request.setCustomerId(targetId);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            request.setIdempotencyKey(idempotencyKey.trim());
        }
        return cartService.checkout(request);
    }

    @PostMapping("/validate-coupon")
    public CouponValidationResponse validateCoupon(
            @RequestParam String code,
            @RequestParam Double cartTotal) {
        return cartService.validateCoupon(code, cartTotal);
    }

    /**
     * POST /api/cart/merge & /api/cart/sync
     * Merges guest cart (localStorage) items into the authenticated customer's DB cart.
     * Called automatically after a user logs in if they had items in the guest cart.
     */
    @PostMapping({"/merge", "/sync"})
    public void mergeGuestCart(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestBody java.util.List<com.entitykart.monolith.dto.request.GuestCartItemDTO> guestItems) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        cartService.mergeGuestCart(targetId, guestItems);
    }
}
