package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.CheckoutIdempotencyEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CheckoutIdempotencyRepository extends JpaRepository<CheckoutIdempotencyEntity, CheckoutIdempotencyEntity.CheckoutIdempotencyId> {

    Optional<CheckoutIdempotencyEntity> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    @Modifying
    @Query("DELETE FROM CheckoutIdempotencyEntity c WHERE c.customerId = :customerId AND c.idempotencyKey = :idempotencyKey")
    void deleteByCustomerIdAndIdempotencyKey(@Param("customerId") Long customerId, @Param("idempotencyKey") String idempotencyKey);
}
