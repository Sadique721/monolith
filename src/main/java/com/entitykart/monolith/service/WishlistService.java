package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.dto.response.WishlistItemDTO;
import com.entitykart.monolith.entity.WishlistItemEntity;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.WishlistRepository;
import com.entitykart.monolith.mapper.WishlistMapper;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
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

    @Transactional
    public void addToWishlist(Long customerId, Long productId) {
        if (customerId == null || productId == null) {
            throw new RuntimeException("Customer ID and Product ID cannot be null");
        }
        if (!productRepository.existsById(productId)) {
            throw new RuntimeException("Cannot add non-existent or deleted product to wishlist: " + productId);
        }
        java.util.Optional<WishlistItemEntity> anyExisting = wishlistRepository.findAnyByCustomerIdAndProductId(customerId, productId);
        if (anyExisting.isPresent()) {
            WishlistItemEntity existing = anyExisting.get();
            if (existing.isDeleted()) {
                existing.setDeleted(false);
                existing.setDeletedAt(null);
                wishlistRepository.save(existing);
                log.info("Restored product {} to wishlist of customer {}", productId, customerId);
                return;
            } else {
                throw new RuntimeException("Product already in wishlist");
            }
        }

        WishlistItemEntity item = new WishlistItemEntity();
        item.setCustomerId(customerId);
        item.setProductId(productId);
        item.setDeleted(false);
        try {
            wishlistRepository.save(item);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            log.info("Concurrent wishlist add/restore race handled for customerId={} productId={}", customerId, productId);
        }

        log.info("Added product {} to wishlist of customer {}", productId, customerId);
    }

    @Transactional
    public void removeFromWishlist(Long customerId, Long productId) {
        java.util.Optional<WishlistItemEntity> itemOpt = wishlistRepository.findByCustomerIdAndProductId(customerId, productId);
        itemOpt.ifPresent(item -> {
            item.setDeleted(true);
            item.setDeletedAt(java.time.LocalDateTime.now());
            wishlistRepository.delete(item);
        });
        log.info("Removed product {} from wishlist of customer {}", productId, customerId);
    }

    @Transactional
    public void clearWishlist(Long customerId) {
        List<WishlistItemEntity> items = wishlistRepository.findByCustomerId(customerId);
        for (WishlistItemEntity item : items) {
            item.setDeleted(true);
            item.setDeletedAt(java.time.LocalDateTime.now());
            wishlistRepository.delete(item);
        }
        log.info("Cleared wishlist for customer {}", customerId);
    }

    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getWishlist(Long customerId) {
        List<WishlistItemEntity> items = wishlistRepository.findByCustomerId(customerId);
        return items.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<WishlistItemDTO> getWishlistPaginated(Long customerId, Pageable pageable) {
        Page<WishlistItemEntity> page = wishlistRepository.findByCustomerIdOrderByAddedAtDesc(customerId, pageable);
        return page.map(this::convertToDTO);
    }

    private WishlistItemDTO convertToDTO(WishlistItemEntity entity) {
        String prodName = "Unknown Product";
        String prodImage = null;
        Double price = null;

        try {
            ProductDTO product = productService.getProduct(entity.getProductId());
            if (product != null) {
                prodName = product.getProductName();
                prodImage = product.getMainImageURL();
                if (product.getPrice() != null) {
                    price = product.getPrice().doubleValue();
                }
            }
        } catch (Exception exception) {
            log.error("Failed to fetch product details for id: {}", entity.getProductId(), exception);
        }

        return wishlistMapper.toDTO(entity, prodName, prodImage, price);
    }

    @Transactional(readOnly = true)
    public List<WishlistItemDTO> getAllWishlistItems() {
        return wishlistRepository.findAll(
                org.springframework.data.domain.PageRequest.of(0, 1000))
                .stream().map(this::convertToDTO).collect(Collectors.toList());
    }
}
