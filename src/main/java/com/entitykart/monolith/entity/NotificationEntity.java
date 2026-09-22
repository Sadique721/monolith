package com.entitykart.monolith.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * JPA entity representing a persisted notification record.
 * Originally from notification-service — table name retained as "notifications".
 */
@Entity
@Table(name = "notifications")
@Data
public class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    private Long userId;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status;

    private String errorMessage;

    @Column(nullable = false)
    private Boolean isRead = false;

    private LocalDateTime readAt;

    private Long orderId;
    private Double amount;
    private String paymentMethod;
    private String transactionRef;

    @Column(columnDefinition = "TEXT")
    private String metadataJson;

    private LocalDateTime sentAt;
    private LocalDateTime createdAt;

    public enum NotificationType {
        ORDER_PLACED,
        ORDER_CONFIRMED,
        ORDER_SHIPPED,
        ORDER_DELIVERED,
        ORDER_CANCELLED,
        PAYMENT_SUCCESS,
        PAYMENT_FAILED,
        RETURN_REQUESTED,
        RETURN_APPROVED,
        RETURN_REJECTED,
        REFUND_PROCESSED,
        WELCOME,
        PASSWORD_RESET,
        SECURITY_ALERT,
        SMS,
        EMAIL,
        IN_APP,
        WISHLIST,
        CART,
        SYSTEM,
        GENERAL
    }

    public enum NotificationStatus {
        PENDING,
        SENT,
        FAILED
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = NotificationStatus.PENDING;
        }
    }
}
