package com.entitykart.monolith.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import lombok.Data;

@Entity
@Table(name = "product_variants")
@SQLDelete(sql = "UPDATE product_variants SET deleted = true, deleted_at = NOW() WHERE variant_id = ?")
@SQLRestriction("deleted = false")
@Data
public class ProductVariantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long variantId;

    private Long productId;

    @jakarta.persistence.Column(length = 100, nullable = false)
    private String sku;

    @jakarta.persistence.Column(length = 255, nullable = false)
    private String variantName;

    @jakarta.persistence.Column(columnDefinition = "TEXT")
    private String attributeJson; // e.g. {"size":"XL","color":"Space Black","storage":"256GB"}

    private BigDecimal price;

    private BigDecimal mrp;

    private Integer stockQuantity = 0;

    @jakarta.persistence.Column(length = 1000)
    private String imageUrl;

    private LocalDateTime createdAt;

    @jakarta.persistence.Column(nullable = false)
    private boolean deleted = false;

    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (stockQuantity == null) {
            stockQuantity = 0;
        }
    }
}
