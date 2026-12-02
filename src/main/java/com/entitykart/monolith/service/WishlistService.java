
package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.dto.response.WishlistItemDTO;
import com.entitykart.monolith.entity.WishlistItemEntity;
import com.entitykart.monolith.mapper.WishlistMapper;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.WishlistRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final WishlistMapper wishlistMapper;

    /**
     * Add a product to customer's wishlist.
     * Existing soft-deleted records are restored.
     */
    @Transactional
    public void addToWishlist(Long customerId, Long productId) {

        validateIds(customerId, productId);

        // Verify that the product exists.
        if (!productRepository.existsById(productId)) {
            throw new IllegalArgumentException(
                    "Product does not exist: " + productId
            );
        }

        // Search both active and soft-deleted records.
        Optional<WishlistItemEntity> existingItem =
                wishlistRepository.findAnyByCustomerIdAndProductId(
                        customerId,
                        productId
                );

        if (existingItem.isPresent()) {

            WishlistItemEntity item = existingItem.get();

            if (!item.isDeleted()) {
                throw new IllegalStateException(
                        "Product already exists in wishlist"
                );
            }

            // Restore previously deleted wishlist item.
            item.setDeleted(false);
            item.setDeletedAt(null);

            wishlistRepository.save(item);

            log.info(
                    "Wishlist item restored: customerId={}, productId={}",
                    customerId,
                    productId
            );

            return;
        }

        // Create a new wishlist item.
        WishlistItemEntity item = new WishlistItemEntity();

        item.setCustomerId(customerId);
        item.setProductId(productId);
        item.setDeleted(false);

        wishlistRepository.save(item);

        log.info(
                "Product added to wishlist: customerId={}, productId={}",
                customerId,
                productId
        );
    }

    /**
     * Soft-delete a product from customer's wishlist.
     */
    @Transactional
    public void removeFromWishlist(Long customerId, Long productId) {

        validateIds(customerId, productId);

        Optional<WishlistItemEntity> itemOptional =
                wishlistRepository.findByCustomerIdAndProductId(
                        customerId,
                        productId
                );

        if (itemOptional.isEmpty()) {
            log.debug(
                    "Wishlist item not found: customerId={}, productId={}",
                    customerId,
                    productId
            );
            return;
        }

        WishlistItemEntity item = itemOptional.get();

        item.setDeleted(true);
        item.setDeletedAt(LocalDateTime.now());

        wishlistRepository.save(item);

        log.info(
                "Product removed from wishlist: customerId={}, productId={}",
                customerId,
                productId
        );
    }

    /**
     * Soft-delete all active wishlist items of a customer.
     */
    @Transactional
    public void clearWishlist(Long customerId) {

        validateCustomerId(customerId);

        List<WishlistItemEntity> items =
                wishlistRepository.findByCustomerId(customerId);

        if (items.isEmpty()) {
            log.debug(
                    "Wishlist already empty for customerId={}",
                    customerId
            );
            return;
        }

        LocalDateTime deletedAt = LocalDateTime.now();

        for (WishlistItemEntity item : items) {
            item.setDeleted(true);
            item.setDeletedAt(deletedAt);
        }

        wishlistRepository.saveAll(items);

        log.info(
                "Wishlist cleared: customerId={}, removedItems={}",
                customerId,
                items.size()
        );
    }

    /**
     * Get all active wishlist items of a customer.
     */
    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getWishlist(Long customerId) {

        validateCustomerId(customerId);

        List<WishlistItemEntity> items =
                wishlistRepository.findByCustomerId(customerId);

        return items.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get paginated wishlist items.
     */
    @Transactional(readOnly = true)
    public Page<WishlistItemDTO> getWishlistPaginated(
            Long customerId,
            Pageable pageable
    ) {

        validateCustomerId(customerId);

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pageable cannot be null"
            );
        }

        Page<WishlistItemEntity> wishlistPage =
                wishlistRepository.findByCustomerIdOrderByAddedAtDesc(
                        customerId,
                        pageable
                );

        return wishlistPage.map(this::convertToDTO);
    }

    /**
     * Convert wishlist entity into response DTO.
     */
    private WishlistItemDTO convertToDTO(WishlistItemEntity entity) {

        String productName = "Unknown Product";
        String productImage = null;
        Double productPrice = null;

        try {

            ProductDTO product =
                    productService.getProduct(entity.getProductId());

            if (product != null) {

                productName = product.getProductName();
                productImage = product.getMainImageURL();

                if (product.getPrice() != null) {
                    productPrice = product.getPrice().doubleValue();
                }
            }

        } catch (RuntimeException exception) {

            log.warn(
                    "Unable to fetch product details: productId={}",
                    entity.getProductId(),
                    exception
            );
        }

        return wishlistMapper.toDTO(
                entity,
                productName,
                productImage,
                productPrice
        );
    }

    /**
     * Get a limited list of active wishlist items.
     * Intended for administrative/internal usage.
     */
    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getAllWishlistItems() {

        return wishlistRepository.findAll(
                        PageRequest.of(0, 1000)
                )
                .stream()
                .filter(item -> !item.isDeleted())
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Validate customer and product IDs.
     */
    private void validateIds(Long customerId, Long productId) {

        validateCustomerId(customerId);

        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException(
                    "Product ID must be a positive number"
            );
        }
    }

    /**
     * Validate customer ID.
     */
    private void validateCustomerId(Long customerId) {

        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be a positive number"
            );
        }
    }
}
