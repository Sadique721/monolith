package com.entitykart.monolith.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDTO {
    private Long orderId;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private Long addressId;
    private String shippingAddress;
    private String paymentMethod;
    private Double totalAmount;
    private String orderStatus;
    private String paymentStatus;
    private LocalDateTime orderDate;
    private LocalDateTime createdAt;
    private List<OrderItemDTO> items;

    @Data
    public static class OrderItemDTO {
        private Long productId;
        private Long variantId;
        private String variantName;
        private String productName;
        private String productImageURL;
        private Integer quantity;
        private Double price;
        private Double subtotal;
    }
}
