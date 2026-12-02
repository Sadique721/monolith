
package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.response.CouponValidationResponse;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.dto.request.GuestCartItemDTO;
import com.entitykart.monolith.exception.UnauthorizedException;
import com.entitykart.monolith.security.UserPrincipal;
import com.entitykart.monolith.service.CartService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /**
     * Checks whether the authenticated principal has ROLE_ADMIN authority.
     */
    private boolean isAdmin(UserPrincipal principal) {
        return principal != null
                && principal.getAuthorities() != null
                && principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    /**
     * Resolves the customer ID from the authenticated principal.
     *
     * Normal customers can access only their own cart.
     * Admins can access another customer's cart when customerId is supplied.
     * Client-supplied identity headers are deliberately not trusted.
     */
    private Long resolveCustomerId(UserPrincipal principal, Long requestedId) {

        if (principal == null || principal.getId() == null) {
            throw new UnauthorizedException("Unauthorized: Missing authentication");
        }

        Long authenticatedCustomerId = principal.getId();
        boolean admin = isAdmin(principal);

        if (requestedId != null
                && !requestedId.equals(authenticatedCustomerId)
                && !admin) {
            throw new UnauthorizedException(
                    "Unauthorized: cannot access another customer's cart"
            );
        }

        if (requestedId != null && admin) {
            return requestedId;
        }

        return authenticatedCustomerId;
    }

    @PostMapping("/add")
    public void addToCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId,
            @RequestParam Integer quantity) {

        Long targetId = resolveCustomerId(principal, customerId);

        cartService.addToCart(
                targetId,
                productId,
                variantId,
                quantity,
                null
        );
    }

    @PatchMapping("/update")
    public void updateQuantity(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId,
            @RequestParam Integer quantity) {

        Long targetId = resolveCustomerId(principal, customerId);

        cartService.updateQuantity(
                targetId,
                productId,
                variantId,
                quantity
        );
    }

    @DeleteMapping("/remove")
    public void removeItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId,
            @RequestParam(required = false) Long variantId) {

        Long targetId = resolveCustomerId(principal, customerId);

        cartService.removeItem(
                targetId,
                productId,
                variantId
        );
    }

    @DeleteMapping("/clear")
    public void clearCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId) {

        Long targetId = resolveCustomerId(principal, customerId);

        cartService.clearCart(targetId);
    }

    @GetMapping
    public List<CartItemDTO> getCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId) {

        Long targetId = resolveCustomerId(principal, customerId);

        return cartService.getCartItems(targetId);
    }

    @GetMapping("/{customerId}")
    public List<CartItemDTO> getCartByPath(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long customerId) {

        Long targetId = resolveCustomerId(principal, customerId);

        return cartService.getCartItems(targetId);
    }

    @GetMapping("/total")
    public Double getCartTotal(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId) {

        Long targetId = resolveCustomerId(principal, customerId);

        return cartService.getCartTotal(targetId);
    }

    @PostMapping("/checkout")
    public OrderResponse checkout(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @RequestBody CheckoutRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Checkout request cannot be null");
        }

        Long targetId = resolveCustomerId(
                principal,
                request.getCustomerId()
        );

        // Never trust customerId supplied in the request body.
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
     * POST /api/cart/merge
     * POST /api/cart/sync
     *
     * Merges guest cart items into the authenticated customer's DB cart.
     */
    @PostMapping({"/merge", "/sync"})
    public void mergeGuestCart(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestBody List<GuestCartItemDTO> guestItems) {

        Long targetId = resolveCustomerId(principal, customerId);

        cartService.mergeGuestCart(targetId, guestItems);
    }
}
