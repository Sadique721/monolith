package com.entitykart.monolith.dto.response;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PaymentDTO {

    private Long paymentId;
    private Long orderId;
    private Double amount;
    private String paymentMode;
    private String paymentMethod; // alias for frontend compatibility
    private String transactionRef;
    private String transactionReference; // alias for frontend compatibility
    private String paymentStatus;
    private String status; // alias for frontend compatibility
    private LocalDateTime paymentDate;
    private LocalDateTime createdAt;
    private String gatewayTransactionId;
    private String customerName;
    private String customerEmail;
}
