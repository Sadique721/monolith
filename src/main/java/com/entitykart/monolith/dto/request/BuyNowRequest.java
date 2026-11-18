package com.entitykart.monolith.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for Direct Purchase ("⚡ Buy Now").
 * Bypasses the shopping cart so that active cart items are neither affected nor cleared.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BuyNowRequest {
    private Long customerId;
    private Long productId;
    private Long variantId;
    private Integer quantity = 1;
    private Long addressId;
    private String paymentMode; // COD | CARD | UPI | RAZORPAY
    private String couponCode;
}
