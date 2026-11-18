package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.PaymentWebhookEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentWebhookEventRepository extends JpaRepository<PaymentWebhookEventEntity, String> {

    Optional<PaymentWebhookEventEntity> findByGatewayPaymentId(String gatewayPaymentId);
}
