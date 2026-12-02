
package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.WishlistItemEntity;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WishlistRepository
        extends JpaRepository<WishlistItemEntity, Long> {

    /**
     * Find all active wishlist items of a customer.
     */
    @Query("""
        SELECT w
        FROM WishlistItemEntity w
        WHERE w.customerId = :customerId
        ORDER BY w.addedAt DESC
        """)
    List<WishlistItemEntity> findByCustomerId(
            @Param("customerId") Long customerId
    );

    /**
     * Find paginated active wishlist items.
     */
    @Query(
            value = """
            SELECT w
            FROM WishlistItemEntity w
            WHERE w.customerId = :customerId
            """,
            countQuery = """
            SELECT COUNT(w)
            FROM WishlistItemEntity w
            WHERE w.customerId = :customerId
            """
    )
    Page<WishlistItemEntity> findByCustomerIdOrderByAddedAtDesc(
            @Param("customerId") Long customerId,
            Pageable pageable
    );

    /**
     * Find one active wishlist item.
     */
    @Query("""
        SELECT w
        FROM WishlistItemEntity w
        WHERE w.customerId = :customerId
          AND w.productId = :productId
        """)
    Optional<WishlistItemEntity> findByCustomerIdAndProductId(
            @Param("customerId") Long customerId,
            @Param("productId") Long productId
    );

    /**
     * Find active OR soft-deleted item.
     * Native query intentionally bypasses @SQLRestriction.
     */
    @Query(
            value = """
            SELECT *
            FROM wishlist_items
            WHERE customer_id = :customerId
              AND product_id = :productId
            LIMIT 1
            """,
            nativeQuery = true
    )
    Optional<WishlistItemEntity> findAnyByCustomerIdAndProductId(
            @Param("customerId") Long customerId,
            @Param("productId") Long productId
    );

    /**
     * Check if active wishlist item exists.
     */
    @Query("""
        SELECT CASE WHEN COUNT(w) > 0 THEN true ELSE false END
        FROM WishlistItemEntity w
        WHERE w.customerId = :customerId
          AND w.productId = :productId
        """)
    boolean existsByCustomerIdAndProductId(
            @Param("customerId") Long customerId,
            @Param("productId") Long productId
    );

    /**
     * Count active wishlist items.
     */
    @Query("""
        SELECT COUNT(w)
        FROM WishlistItemEntity w
        WHERE w.customerId = :customerId
        """)
    Long countByCustomerId(
            @Param("customerId") Long customerId
    );

    /**
     * Restore a soft-deleted item.
     * Native SQL bypasses @SQLRestriction.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = """
            UPDATE wishlist_items
            SET deleted = false,
                deleted_at = NULL
            WHERE wishlist_id = :wishlistId
              AND deleted = true
            """,
            nativeQuery = true
    )
    int restoreDeletedItem(
            @Param("wishlistId") Long wishlistId
    );

    /**
     * Soft-delete one item directly.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = """
            UPDATE wishlist_items
            SET deleted = true,
                deleted_at = CURRENT_TIMESTAMP
            WHERE customer_id = :customerId
              AND product_id = :productId
              AND deleted = false
            """,
            nativeQuery = true
    )
    int softDeleteByCustomerIdAndProductId(
            @Param("customerId") Long customerId,
            @Param("productId") Long productId
    );

    /**
     * Soft-delete all active items of a customer.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = """
            UPDATE wishlist_items
            SET deleted = true,
                deleted_at = CURRENT_TIMESTAMP
            WHERE customer_id = :customerId
              AND deleted = false
            """,
            nativeQuery = true
    )
    int softDeleteByCustomerId(
            @Param("customerId") Long customerId
    );
}
