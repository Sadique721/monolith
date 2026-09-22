package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.ProductVariantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, Long> {
    List<ProductVariantEntity> findByProductId(Long productId);
    Optional<ProductVariantEntity> findBySku(String sku);
    void deleteByProductId(Long productId);
}
