package com.entitykart.monolith.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_webhook_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentWebhookEventEntity {

    @Id
    @Column(name = "event_id", length = 120, nullable = false)
    private String eventId;

    @Column(name = "event_type", length = 60, nullable = false)
    private String eventType;

    @Column(name = "gateway_payment_id", length = 120)
    private String gatewayPaymentId;

    @Column(name = "gateway_order_id", length = 120)
    private String gatewayOrderId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(name = "status", length = 30, nullable = false)
    private String status; // PROCESSING, PROCESSED, DUPLICATE_IGNORED, FAILED, IGNORED_ALREADY_SUCCESS, UNHANDLED_EVENT, TERMINAL_ERROR

    @Column(name = "fencing_token", length = 64)
    private String fencingToken;

    @Column(name = "lease_expires_at")
    private LocalDateTime leaseExpiresAt;

    @Builder.Default
    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = LocalDateTime.now();
        }
    }
}
