package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    Page<ProductEntity> findByCategoryId(Long categoryId, Pageable pageable);

    Page<ProductEntity> findBySellerId(Long sellerId, Pageable pageable);

    @Query("SELECT p FROM ProductEntity p WHERE " +
           "(:categoryId IS NULL OR p.categoryId = :categoryId) AND " +
           "(:subCategoryId IS NULL OR p.subCategoryId = :subCategoryId) AND " +
           "(:search IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR p.price <= :maxPrice)")
    Page<ProductEntity> filterProducts(
            @Param("categoryId") Long categoryId,
            @Param("subCategoryId") Long subCategoryId,
            @Param("search") String search,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @Query("UPDATE ProductEntity p SET p.stockQuantity = p.stockQuantity - :quantity, " +
           "p.status = CASE WHEN (p.stockQuantity - :quantity) <= 0 THEN 'OutOfStock' ELSE p.status END " +
           "WHERE p.productId = :productId AND p.stockQuantity >= :quantity")
    int deductStockIfAvailable(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @Query("UPDATE ProductEntity p SET p.stockQuantity = p.stockQuantity + :quantity, " +
           "p.status = CASE WHEN p.status = 'OutOfStock' THEN 'Available' ELSE p.status END " +
           "WHERE p.productId = :productId")
    int restoreStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    @Query(value = "SELECT * FROM products WHERE deleted = true", nativeQuery = true)
    java.util.List<ProductEntity> findDeletedProducts();

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE products SET deleted = false, deleted_at = NULL, status = 'Available' WHERE product_id = :id", nativeQuery = true)
    int restoreProductById(@Param("id") Long id);
}
