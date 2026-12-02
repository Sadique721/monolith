
package com.entitykart.monolith.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.entitykart.monolith.dto.response.WishlistItemDTO;
import com.entitykart.monolith.security.UserPrincipal;
import com.entitykart.monolith.service.WishlistService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    /*
     * Resolve customer ID only from the authenticated JWT principal.
     *
     * Optional customerId is retained for backward compatibility,
     * but a customer cannot use it to access another customer's wishlist.
     */
    private Long resolveCustomerId(
            UserPrincipal principal,
            Long requestedCustomerId) {

        if (principal == null || principal.getId() == null) {
            throw new AccessDeniedException(
                    "Authentication required. User identity not available."
            );
        }

        Long authenticatedCustomerId = principal.getId();

        if (requestedCustomerId != null
                && !requestedCustomerId.equals(authenticatedCustomerId)) {

            throw new AccessDeniedException(
                    "You are not allowed to access another customer's wishlist."
            );
        }

        return authenticatedCustomerId;
    }

    // ---------------------------------------------------------
    // ADD PRODUCT TO WISHLIST
    // POST /api/wishlist/add?productId=1
    // ---------------------------------------------------------

    @PostMapping("/add")
    public ResponseEntity<Void> addToWishlist(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId) {

        Long authenticatedCustomerId =
                resolveCustomerId(principal, customerId);

        wishlistService.addToWishlist(
                authenticatedCustomerId,
                productId
        );

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    // ---------------------------------------------------------
    // REMOVE PRODUCT FROM WISHLIST
    // DELETE /api/wishlist/remove?productId=1
    // ---------------------------------------------------------

    @DeleteMapping("/remove")
    public ResponseEntity<Void> removeFromWishlist(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId) {

        Long authenticatedCustomerId =
                resolveCustomerId(principal, customerId);

        wishlistService.removeFromWishlist(
                authenticatedCustomerId,
                productId
        );

        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------
    // CLEAR CUSTOMER WISHLIST
    // DELETE /api/wishlist/clear
    // ---------------------------------------------------------

    @DeleteMapping("/clear")
    public ResponseEntity<Void> clearWishlist(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId) {

        Long authenticatedCustomerId =
                resolveCustomerId(principal, customerId);

        wishlistService.clearWishlist(authenticatedCustomerId);

        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------
    // GET CUSTOMER WISHLIST
    // GET /api/wishlist
    //
    // Without page and size: returns complete list.
    // With page and size: returns paginated result.
    // ---------------------------------------------------------

    @GetMapping
    public ResponseEntity<?> getWishlist(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {

        Long authenticatedCustomerId =
                resolveCustomerId(principal, customerId);

        // Without pagination, return complete wishlist
        if (page == null && size == null) {

            List<WishlistItemDTO> wishlist =
                    wishlistService.getWishlist(authenticatedCustomerId);

            return ResponseEntity.ok(wishlist);
        }

        if (page == null || size == null) {
            throw new IllegalArgumentException(
                    "Both page and size parameters are required."
            );
        }

        validatePagination(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "addedAt")
        );

        Page<WishlistItemDTO> wishlist =
                wishlistService.getWishlistPaginated(
                        authenticatedCustomerId,
                        pageable
                );

        return ResponseEntity.ok(wishlist);
    }

    // ---------------------------------------------------------
    // GET PAGINATED CUSTOMER WISHLIST
    // GET /api/wishlist/paginated?page=0&size=10
    // ---------------------------------------------------------

    @GetMapping("/paginated")
    public ResponseEntity<Page<WishlistItemDTO>> getWishlistPaginated(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long authenticatedCustomerId =
                resolveCustomerId(principal, customerId);

        validatePagination(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "addedAt")
        );

        Page<WishlistItemDTO> wishlist =
                wishlistService.getWishlistPaginated(
                        authenticatedCustomerId,
                        pageable
                );

        return ResponseEntity.ok(wishlist);
    }

    // ---------------------------------------------------------
    // GET ALL WISHLIST ITEMS - ADMIN ONLY
    // GET /api/wishlist/all
    // ---------------------------------------------------------

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public ResponseEntity<List<WishlistItemDTO>> getAllWishlistItems() {

        List<WishlistItemDTO> wishlist =
                wishlistService.getAllWishlistItems();

        return ResponseEntity.ok(wishlist);
    }

    // ---------------------------------------------------------
    // PAGINATION VALIDATION
    // ---------------------------------------------------------

    private void validatePagination(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }
    }
}
