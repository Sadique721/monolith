package com.entitykart.monolith.dto;

import lombok.Data;

@Data
public class OrderItemDTO {

    private Long productId;
    private String productName;
    private String productImageURL;
    private Integer quantity;
    private Double price;
    private Double subtotal;
}
