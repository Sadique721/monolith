package com.entitykart.monolith.dto.response;

import lombok.Data;

@Data
public class CartItemDTO {

    private Long cartItemId;
    private Long productId;
    private Long variantId;
    private String variantName;
    private String productName;
    private String mainImageURL;
    private Integer quantity;
    private Double price;
    private Double subtotal;
}
