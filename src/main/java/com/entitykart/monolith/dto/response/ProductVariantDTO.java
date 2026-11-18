package com.entitykart.monolith.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductVariantDTO {
    private Long variantId;
    private Long productId;
    private String sku;
    private String variantName;
    private String attributeJson;
    private BigDecimal price;
    private BigDecimal mrp;
    private Integer stockQuantity;
    private String imageUrl;
    private LocalDateTime createdAt;
}
