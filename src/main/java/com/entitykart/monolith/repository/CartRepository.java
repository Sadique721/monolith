package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.CartItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<CartItemEntity, Long> {

    List<CartItemEntity> findByCustomerId(Long customerId);

    Optional<CartItemEntity> findByCustomerIdAndProductId(Long customerId, Long productId);

    Optional<CartItemEntity> findByCustomerIdAndProductIdAndVariantId(Long customerId, Long productId, Long variantId);

    Optional<CartItemEntity> findByCustomerIdAndProductIdAndVariantIdIsNull(Long customerId, Long productId);

    void deleteByCustomerIdAndProductIdAndVariantId(Long customerId, Long productId, Long variantId);

    void deleteByCustomerIdAndProductIdAndVariantIdIsNull(Long customerId, Long productId);

    void deleteByCustomerIdAndProductId(Long customerId, Long productId);

    void deleteByCustomerId(Long customerId);

    @Query("SELECT COALESCE(SUM(c.quantity * c.price), 0) FROM CartItemEntity c WHERE c.customerId = :customerId")
    Double getCartTotal(@Param("customerId") Long customerId);

    @Query("SELECT COUNT(c) FROM CartItemEntity c WHERE c.customerId = :customerId")
    Long countItems(@Param("customerId") Long customerId);

    @Query(value = "SELECT * FROM cart_items WHERE customer_id = :customerId AND product_id = :productId AND (variant_id = :variantId OR (:variantId IS NULL AND variant_id IS NULL)) LIMIT 1", nativeQuery = true)
    Optional<CartItemEntity> findAnyByCustomerIdAndProductIdAndVariantId(@Param("customerId") Long customerId, @Param("productId") Long productId, @Param("variantId") Long variantId);
}
