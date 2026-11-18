package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.PaymentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

    java.util.Optional<PaymentEntity> findFirstByOrderIdOrderByPaymentIdDesc(Long orderId);

    default java.util.Optional<PaymentEntity> findByOrderId(Long orderId) {
        return findFirstByOrderIdOrderByPaymentIdDesc(orderId);
    }

    java.util.Optional<PaymentEntity> findByGatewayTransactionId(String gatewayTransactionId);

    java.util.Optional<PaymentEntity> findByTransactionRef(String transactionRef);

    java.util.Optional<PaymentEntity> findByGatewayOrderId(String gatewayOrderId);

    java.util.Optional<PaymentEntity> findByOrderIdAndAttemptNumber(Long orderId, Integer attemptNumber);

    java.util.List<PaymentEntity> findAllByOrderIdOrderByAttemptNumberAsc(Long orderId);

    java.util.Optional<PaymentEntity> findFirstByOrderIdAndPaymentStatus(Long orderId, PaymentEntity.PaymentStatus paymentStatus);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(SUM(p.amount), 0) FROM PaymentEntity p WHERE p.orderId = :orderId AND p.paymentStatus IN ('SUCCESS', 'REFUNDED')")
    java.math.BigDecimal sumCapturedAmountByOrderId(@org.springframework.data.repository.query.Param("orderId") Long orderId);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(MAX(p.attemptNumber), 0) FROM PaymentEntity p WHERE p.orderId = :orderId")
    Integer findMaxAttemptNumberByOrderId(@org.springframework.data.repository.query.Param("orderId") Long orderId);
}
