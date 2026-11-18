package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.WishlistItemDTO;
import com.entitykart.monolith.service.WishlistService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    private Long resolveCustomerId(Long loggedInId, String role, Long requestedId) {
        if (loggedInId != null) {
            if (requestedId != null && !requestedId.equals(loggedInId) && !"ADMIN".equalsIgnoreCase(role)) {
                throw new RuntimeException("Unauthorized: cannot access another customer's wishlist");
            }
            return requestedId != null ? requestedId : loggedInId;
        }
        if (requestedId != null) {
            return requestedId;
        }
        throw new RuntimeException("Unauthorized: Missing authentication or customer ID");
    }

    @PostMapping("/add")
    public void addToWishlist(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        wishlistService.addToWishlist(targetId, productId);
    }

    @DeleteMapping("/remove")
    public void removeFromWishlist(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam Long productId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        wishlistService.removeFromWishlist(targetId, productId);
    }

    @DeleteMapping("/clear")
    public void clearWishlist(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        wishlistService.clearWishlist(targetId);
    }

    @GetMapping
    public Object getWishlist(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            Pageable pageable) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        if (page != null || size != null || (pageable != null && pageable.isPaged())) {
            int p = page != null ? page : (pageable != null && pageable.isPaged() ? pageable.getPageNumber() : 0);
            int s = size != null ? size : (pageable != null && pageable.isPaged() ? pageable.getPageSize() : 20);
            return wishlistService.getWishlistPaginated(targetId, org.springframework.data.domain.PageRequest.of(p, s));
        }
        return wishlistService.getWishlist(targetId);
    }

    @GetMapping("/paginated")
    public Page<WishlistItemDTO> getWishlistPaginated(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
            @RequestParam(required = false) Long customerId,
            Pageable pageable) {
        Long targetId = resolveCustomerId(loggedInCustomerId, loggedInUserRole, customerId);
        return wishlistService.getWishlistPaginated(targetId, pageable);
    }

    @GetMapping("/all")
    public List<WishlistItemDTO> getAllWishlistItems(
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (!"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access Denied: Admin role required");
        }
        return wishlistService.getAllWishlistItems();
    }
}
