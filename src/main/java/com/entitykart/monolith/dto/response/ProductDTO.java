package com.entitykart.monolith.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ProductDTO {

    private Long productId;
    private String productName;
    private String description;
    private String brand;
    private BigDecimal price;
    private BigDecimal mrp;
    private Integer stockQuantity;
    private String sku;
    private String mainImageURL;
    private Long categoryId;
    private Long subCategoryId;
    private Long sellerId;
    private BigDecimal discountPercent;
    private String status;
    private LocalDateTime createdAt;
    private String categoryName;
    private String subCategoryName;
    private Double rating;
    private Integer reviewCount;
    private java.util.List<ProductImageDTO> images = new java.util.ArrayList<>();
    private java.util.List<ProductVariantDTO> variants = new java.util.ArrayList<>();
}
