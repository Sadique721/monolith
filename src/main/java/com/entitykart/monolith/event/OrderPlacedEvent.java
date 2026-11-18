package com.entitykart.monolith.event;

import com.entitykart.monolith.dto.response.CartItemDTO;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPlacedEvent {
    private Long orderId;
    private Long customerId;
    private Double totalAmount;
    private LocalDateTime timestamp;
    private String customerEmail;
    private String customerName;
    private String orderStatus;
    private String paymentMode;
    private String paymentStatus;
    private String upiId;
    private Long addressId;
    private String deliveryAddress;
    private List<CartItemDTO> items;

    // Backward-compatible 9-arg constructor
    public OrderPlacedEvent(Long orderId, Long customerId, Double totalAmount,
                            LocalDateTime timestamp, String customerEmail, String customerName,
                            String orderStatus, String paymentMode, String upiId) {
        this(orderId, customerId, totalAmount, timestamp, customerEmail, customerName,
             orderStatus, paymentMode, null, upiId, null, null, null);
    }
}
