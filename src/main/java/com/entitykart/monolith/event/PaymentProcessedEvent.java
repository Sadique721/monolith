package com.entitykart.monolith.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProcessedEvent {
    private Long orderId;
    private Long customerId;
    private String status;
    private String transactionRef;
    private String customerEmail;
    private String customerName;
    private Double amount;
}
