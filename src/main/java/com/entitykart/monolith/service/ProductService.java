package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.event.ProductCreatedEvent;
import com.entitykart.monolith.exception.EntityNotFoundException;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.CategoryRepository;
import com.entitykart.monolith.repository.SubCategoryRepository;
import com.entitykart.monolith.repository.ReviewRepository;
import com.entitykart.monolith.mapper.ProductMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private static final int MAX_UNBOUNDED_FETCH = 500;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final ReviewRepository reviewRepository;
    private final com.entitykart.monolith.repository.ProductImageRepository productImageRepository;
    private final com.entitykart.monolith.repository.ProductVariantRepository productVariantRepository;
    private final ProductMapper productMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ProductDTO createProduct(ProductDTO dto) {
        ProductEntity product = new ProductEntity();
        product.setProductName(dto.getProductName());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setPrice(dto.getPrice());
        product.setMrp(dto.getMrp());
        product.setStockQuantity(dto.getStockQuantity());
        product.setSku(dto.getSku());
        product.setMainImageURL(dto.getMainImageURL());
        product.setCategoryId(dto.getCategoryId());
        product.setSubCategoryId(dto.getSubCategoryId());
        product.setSellerId(dto.getSellerId());
        if (dto.getStatus() != null) {
            product.setStatus(dto.getStatus());
        }

        ProductEntity saved = productRepository.save(product);

        ProductCreatedEvent event = new ProductCreatedEvent(
                saved.getProductId(),
                saved.getProductName(),
                saved.getSellerId(),
                LocalDateTime.now());
        eventPublisher.publishEvent(event);

        return enrichProductDTO(productMapper.toDTO(saved));
    }

    @Transactional(readOnly = true)
    public ProductDTO getProduct(Long id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
        ProductDTO dto = enrichProductDTO(productMapper.toDTO(product));

        if (productImageRepository != null) {
            var images = productImageRepository.findByProductIdOrderByDisplayOrderAsc(id)
                    .stream()
                    .map(img -> new com.entitykart.monolith.dto.response.ProductImageDTO(
                            img.getImageId(), img.getProductId(), img.getImageUrl(),
                            img.getDisplayOrder(), img.getIsPrimary(), img.getCreatedAt()))
                    .collect(Collectors.toList());
            if (images.isEmpty() && product.getMainImageURL() != null && !product.getMainImageURL().isBlank()) {
                images.add(new com.entitykart.monolith.dto.response.ProductImageDTO(
                        0L, id, product.getMainImageURL(), 0, true, null));
            }
            dto.setImages(images);
        }

        if (productVariantRepository != null) {
            var variants = productVariantRepository.findByProductId(id)
                    .stream()
                    .map(v -> new com.entitykart.monolith.dto.response.ProductVariantDTO(
                            v.getVariantId(), v.getProductId(), v.getSku(), v.getVariantName(),
                            v.getAttributeJson(), v.getPrice(), v.getMrp(), v.getStockQuantity(),
                            v.getImageUrl(), v.getCreatedAt()))
                    .collect(Collectors.toList());
            dto.setVariants(variants);
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        List<ProductDTO> dtos = productRepository.findAllById(ids).stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        return enrichProductDTOs(dtos);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProducts(Pageable pageable) {
        Page<ProductEntity> entityPage = productRepository.findAll(pageable);
        List<ProductDTO> dtos = entityPage.getContent().stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        enrichProductDTOs(dtos);
        return new PageImpl<>(dtos, pageable, entityPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByCategory(Long categoryId, Pageable pageable) {
        Page<ProductEntity> entityPage = productRepository.findByCategoryId(categoryId, pageable);
        List<ProductDTO> dtos = entityPage.getContent().stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        enrichProductDTOs(dtos);
        return new PageImpl<>(dtos, pageable, entityPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsBySeller(Long sellerId, Pageable pageable) {
        Page<ProductEntity> entityPage = productRepository.findBySellerId(sellerId, pageable);
        List<ProductDTO> dtos = entityPage.getContent().stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        enrichProductDTOs(dtos);
        return new PageImpl<>(dtos, pageable, entityPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<ProductDTO> getAllProducts() {
        long total = productRepository.count();
        if (total > MAX_UNBOUNDED_FETCH) {
            log.warn("getAllProducts() fetched only first {} of {} total products. Use paginated endpoint instead.",
                    MAX_UNBOUNDED_FETCH, total);
        }
        List<ProductDTO> dtos = productRepository.findAll(PageRequest.of(0, MAX_UNBOUNDED_FETCH))
                .stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        return enrichProductDTOs(dtos);
    }

    @Transactional
    public ProductDTO updateProduct(Long id, ProductDTO dto) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
        if (dto.getProductName() != null && !dto.getProductName().isBlank()) {
            product.setProductName(dto.getProductName().trim());
        }
        if (dto.getDescription() != null) {
            product.setDescription(dto.getDescription());
        }
        if (dto.getBrand() != null && !dto.getBrand().isBlank()) {
            product.setBrand(dto.getBrand().trim());
        }
        if (dto.getPrice() != null) {
            if (dto.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Product price cannot be negative");
            }
            product.setPrice(dto.getPrice());
        }
        if (dto.getMrp() != null) {
            if (dto.getMrp().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("MRP cannot be negative");
            }
            product.setMrp(dto.getMrp());
        }
        if (dto.getStockQuantity() != null) {
            if (dto.getStockQuantity() < 0) {
                throw new IllegalArgumentException("Stock quantity cannot be negative");
            }
            product.setStockQuantity(dto.getStockQuantity());
            if (dto.getStockQuantity() == 0) {
                product.setStatus("OutOfStock");
            } else if ("OutOfStock".equalsIgnoreCase(product.getStatus())) {
                product.setStatus("Available");
            }
        }
        if (dto.getSku() != null && !dto.getSku().isBlank()) {
            product.setSku(dto.getSku().trim());
        }
        if (dto.getMainImageURL() != null && !dto.getMainImageURL().isBlank()) {
            product.setMainImageURL(dto.getMainImageURL().trim());
        }
        if (dto.getCategoryId() != null) {
            product.setCategoryId(dto.getCategoryId());
        }
        if (dto.getSubCategoryId() != null) {
            product.setSubCategoryId(dto.getSubCategoryId());
        }
        if (dto.getSellerId() != null) {
            product.setSellerId(dto.getSellerId());
        }
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            product.setStatus(dto.getStatus().trim());
        }
        ProductEntity saved = productRepository.save(product);
        return enrichProductDTO(productMapper.toDTO(saved));
    }

    @Transactional
    public ProductDTO adjustStock(Long id, Integer adjustment) {
        if (adjustment == null) {
            throw new IllegalArgumentException("Adjustment amount cannot be null");
        }
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
        int current = (product.getStockQuantity() != null ? product.getStockQuantity() : 0);
        int newStock = current + adjustment;
        if (newStock < 0) {
            throw new IllegalArgumentException("Resulting stock quantity cannot be negative. Current: " + current + ", adjustment: " + adjustment);
        }
        product.setStockQuantity(newStock);
        if (newStock == 0) {
            product.setStatus("OutOfStock");
        } else if ("OutOfStock".equalsIgnoreCase(product.getStatus())) {
            product.setStatus("Available");
        }
        ProductEntity saved = productRepository.save(product);
        return enrichProductDTO(productMapper.toDTO(saved));
    }

    @Transactional
    public void deleteProduct(Long id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
        product.setDeleted(true);
        product.setDeletedAt(java.time.LocalDateTime.now());
        product.setStatus("DELETED");
        productRepository.save(product);

        // Cascade soft delete to associated variants
        productVariantRepository.softDeleteByProductId(id);
    }

    @Transactional
    public void restoreProduct(Long id) {
        productRepository.restoreProductById(id);
        productVariantRepository.restoreByProductId(id);
    }

    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsFiltered(
            Long categoryId,
            Long subCategoryId,
            String search,
            java.math.BigDecimal minPrice,
            java.math.BigDecimal maxPrice,
            Pageable pageable) {
        Pageable sanitized = sanitizePageable(pageable);
        Page<ProductEntity> entityPage = productRepository.filterProducts(categoryId, subCategoryId, search, minPrice, maxPrice, sanitized);
        List<ProductDTO> dtos = entityPage.getContent().stream()
                .map(productMapper::toDTO)
                .collect(Collectors.toList());
        enrichProductDTOs(dtos);
        return new PageImpl<>(dtos, sanitized, entityPage.getTotalElements());
    }

    public List<ProductDTO> enrichProductDTOs(List<ProductDTO> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return dtos != null ? dtos : java.util.Collections.emptyList();
        }

        java.util.Set<Long> categoryIds = dtos.stream()
                .map(ProductDTO::getCategoryId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        java.util.Set<Long> subCategoryIds = dtos.stream()
                .map(ProductDTO::getSubCategoryId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        java.util.Set<Long> productIds = dtos.stream()
                .map(ProductDTO::getProductId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        java.util.Map<Long, String> categoryMap = new java.util.HashMap<>();
        if (!categoryIds.isEmpty()) {
            categoryRepository.findAllById(categoryIds)
                    .forEach(cat -> categoryMap.put(cat.getCategoryId(), cat.getCategoryName()));
        }

        java.util.Map<Long, String> subCategoryMap = new java.util.HashMap<>();
        if (!subCategoryIds.isEmpty()) {
            subCategoryRepository.findAllById(subCategoryIds)
                    .forEach(sub -> subCategoryMap.put(sub.getSubCategoryId(), sub.getChildCategory()));
        }

        java.util.Map<Long, Double> avgRatingMap = new java.util.HashMap<>();
        java.util.Map<Long, Integer> reviewCountMap = new java.util.HashMap<>();
        if (!productIds.isEmpty()) {
            try {
                List<Object[]> statsList = reviewRepository.getRatingStatsForProducts(productIds);
                if (statsList != null) {
                    for (Object[] row : statsList) {
                        if (row != null && row.length >= 3 && row[0] != null) {
                            Long pId = ((Number) row[0]).longValue();
                            Double avg = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
                            Long count = row[2] != null ? ((Number) row[2]).longValue() : 0L;
                            avgRatingMap.put(pId, Math.round(avg * 10.0) / 10.0);
                            reviewCountMap.put(pId, count.intValue());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Could not batch load review stats: {}", e.getMessage());
            }
        }

        for (ProductDTO dto : dtos) {
            if (dto == null) continue;
            if (dto.getCategoryId() != null && categoryMap.containsKey(dto.getCategoryId())) {
                dto.setCategoryName(categoryMap.get(dto.getCategoryId()));
            }
            if (dto.getSubCategoryId() != null && subCategoryMap.containsKey(dto.getSubCategoryId())) {
                dto.setSubCategoryName(subCategoryMap.get(dto.getSubCategoryId()));
            }
            if (dto.getProductId() != null) {
                dto.setRating(avgRatingMap.getOrDefault(dto.getProductId(), 0.0));
                dto.setReviewCount(reviewCountMap.getOrDefault(dto.getProductId(), 0));
            }
        }

        return dtos;
    }

    public ProductDTO enrichProductDTO(ProductDTO dto) {
        if (dto == null) return null;
        enrichProductDTOs(java.util.Collections.singletonList(dto));
        return dto;
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            boolean hasDiscount = pageable.getSort().stream()
                    .anyMatch(order -> order.getProperty().equalsIgnoreCase("discount") || 
                                       order.getProperty().equalsIgnoreCase("discountPercent"));
            if (hasDiscount) {
                return org.springframework.data.domain.PageRequest.of(
                        pageable.getPageNumber(),
                        pageable.getPageSize(),
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, 
                                "mrp"
                        )
                );
            }
        }
        return pageable;
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getProductStats() {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalProducts", productRepository.count());
        stats.put("totalCategories", categoryRepository.count());
        stats.put("totalSubCategories", subCategoryRepository.count());
        return stats;
    }
}
