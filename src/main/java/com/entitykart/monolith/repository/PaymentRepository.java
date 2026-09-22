package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.PaymentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

    java.util.Optional<PaymentEntity> findFirstByOrderIdOrderByPaymentIdDesc(Long orderId);

    default java.util.Optional<PaymentEntity> findByOrderId(Long orderId) {
        return findFirstByOrderIdOrderByPaymentIdDesc(orderId);
    }
}
