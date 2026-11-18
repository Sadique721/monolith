package com.entitykart.monolith.dto.response;

import lombok.Data;

@Data
public class OrderItemDTO {

    private Long productId;
    private Long variantId;
    private String variantName;
    private String productName;
    private String productImageURL;
    private Integer quantity;
    private Double price;
    private Double subtotal;
}
