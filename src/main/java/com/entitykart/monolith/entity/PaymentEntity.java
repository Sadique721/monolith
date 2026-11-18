package com.entitykart.monolith.entity;

import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Data;

@Entity
@Table(name = "payments")
@Data
public class PaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    private Long orderId;
    private Integer attemptNumber = 1;
    private Double amount;
    private Double expectedAmount;
    private Double capturedAmount;
    private String currency = "INR";

    @Convert(converter = PaymentModeConverter.class)
    private PaymentMode paymentMode;

    private String gatewayOrderId;
    private String transactionRef;

    @Convert(converter = PaymentStatusConverter.class)
    private PaymentStatus paymentStatus;

    private LocalDateTime paymentDate;
    private LocalDateTime createdAt;
    private String gatewayTransactionId;
    private String gatewayResponseCode;
    private String gatewayResponseText;

    public enum PaymentMode {
        CARD,
        DEBIT_CARD,
        CREDIT_CARD,
        AUTHORIZE_NET,
        COD,
        UPI,
        NET_BANKING,
        WALLET,
        EMI,
        RAZORPAY,
        REFUND
    }

    public enum PaymentStatus {
        CREATED,
        PENDING,
        GATEWAY_PENDING,
        SUCCESS,
        FAILED,
        REFUNDED
    }

    public boolean canTransitionTo(PaymentStatus newStatus) {
        if (this.paymentStatus == newStatus) {
            return true;
        }
        if (this.paymentStatus == null) {
            return true;
        }
        switch (this.paymentStatus) {
            case CREATED:
                return newStatus == PaymentStatus.PENDING 
                    || newStatus == PaymentStatus.GATEWAY_PENDING
                    || newStatus == PaymentStatus.SUCCESS 
                    || newStatus == PaymentStatus.FAILED;
            case PENDING:
            case GATEWAY_PENDING:
                return newStatus == PaymentStatus.GATEWAY_PENDING
                    || newStatus == PaymentStatus.SUCCESS 
                    || newStatus == PaymentStatus.FAILED;
            case FAILED:
                // Customer retry flow
                return newStatus == PaymentStatus.PENDING 
                    || newStatus == PaymentStatus.SUCCESS;
            case SUCCESS:
                // Terminal: SUCCESS can only transition to REFUNDED, never FAILED or PENDING
                return newStatus == PaymentStatus.REFUNDED;
            case REFUNDED:
                return false;
            default:
                return false;
        }
    }

    public void transitionTo(PaymentStatus newStatus) {
        if (!canTransitionTo(newStatus)) {
            throw new IllegalStateException("Illegal payment status transition from " + this.paymentStatus + " to " + newStatus);
        }
        this.paymentStatus = newStatus;
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class PaymentModeConverter implements jakarta.persistence.AttributeConverter<PaymentMode, String> {
        @Override
        public String convertToDatabaseColumn(PaymentMode attribute) {
            return attribute != null ? attribute.name() : null;
        }

        @Override
        public PaymentMode convertToEntityAttribute(String dbData) {
            if (dbData == null || dbData.trim().isEmpty()) {
                return null;
            }
            try {
                return PaymentMode.valueOf(dbData.trim().toUpperCase());
            } catch (Exception e) {
                // Fallback for custom or legacy database strings
                String upper = dbData.trim().toUpperCase();
                if (upper.contains("DEBIT") || upper.contains("CREDIT") || upper.contains("CARD") || upper.contains("AUTHORIZE")) {
                    return PaymentMode.CARD;
                }
                if (upper.contains("UPI")) return PaymentMode.UPI;
                if (upper.contains("COD")) return PaymentMode.COD;
                if (upper.contains("RAZOR")) return PaymentMode.RAZORPAY;
                return PaymentMode.CARD;
            }
        }
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class PaymentStatusConverter implements jakarta.persistence.AttributeConverter<PaymentStatus, String> {
        @Override
        public String convertToDatabaseColumn(PaymentStatus attribute) {
            return attribute != null ? attribute.name() : null;
        }

        @Override
        public PaymentStatus convertToEntityAttribute(String dbData) {
            if (dbData == null || dbData.trim().isEmpty()) {
                return PaymentStatus.PENDING;
            }
            try {
                return PaymentStatus.valueOf(dbData.trim().toUpperCase());
            } catch (Exception e) {
                String upper = dbData.trim().toUpperCase();
                if (upper.contains("SUCC") || upper.contains("PAID")) return PaymentStatus.SUCCESS;
                if (upper.contains("FAIL") || upper.contains("DECL")) return PaymentStatus.FAILED;
                if (upper.contains("REFUND")) return PaymentStatus.REFUNDED;
                if (upper.contains("CREAT")) return PaymentStatus.CREATED;
                return PaymentStatus.PENDING;
            }
        }
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (paymentStatus == null) {
            paymentStatus = PaymentStatus.PENDING;
        }
    }
}
