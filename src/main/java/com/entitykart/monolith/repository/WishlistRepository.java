package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.WishlistItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<WishlistItemEntity, Long> {

    List<WishlistItemEntity> findByCustomerId(Long customerId);

    Page<WishlistItemEntity> findByCustomerIdOrderByAddedAtDesc(Long customerId, Pageable pageable);

    Optional<WishlistItemEntity> findByCustomerIdAndProductId(Long customerId, Long productId);

    void deleteByCustomerIdAndProductId(Long customerId, Long productId);

    void deleteByCustomerId(Long customerId);

    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);

    Long countByCustomerId(Long customerId);

    @org.springframework.data.jpa.repository.Query(value = "SELECT * FROM wishlist_items WHERE customer_id = :customerId AND product_id = :productId LIMIT 1", nativeQuery = true)
    Optional<WishlistItemEntity> findAnyByCustomerIdAndProductId(@org.springframework.data.repository.query.Param("customerId") Long customerId, @org.springframework.data.repository.query.Param("productId") Long productId);
}
