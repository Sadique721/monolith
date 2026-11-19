package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.ProductVariantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, Long> {
    List<ProductVariantEntity> findByProductId(Long productId);
    Optional<ProductVariantEntity> findBySku(String sku);
    void deleteByProductId(Long productId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query("UPDATE ProductVariantEntity v SET v.deleted = true, v.deletedAt = CURRENT_TIMESTAMP WHERE v.productId = :productId")
    void softDeleteByProductId(@org.springframework.data.repository.query.Param("productId") Long productId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query(value = "UPDATE product_variants SET deleted = false, deleted_at = NULL WHERE product_id = :productId", nativeQuery = true)
    void restoreByProductId(@org.springframework.data.repository.query.Param("productId") Long productId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("UPDATE ProductVariantEntity v SET v.stockQuantity = v.stockQuantity - :quantity " +
            "WHERE v.variantId = :variantId AND v.stockQuantity >= :quantity")
    int deductStockIfAvailable(@org.springframework.data.repository.query.Param("variantId") Long variantId,
                               @org.springframework.data.repository.query.Param("quantity") Integer quantity);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("UPDATE ProductVariantEntity v SET v.stockQuantity = v.stockQuantity + :quantity " +
            "WHERE v.variantId = :variantId")
    int restoreStock(@org.springframework.data.repository.query.Param("variantId") Long variantId,
                     @org.springframework.data.repository.query.Param("quantity") Integer quantity);
}
