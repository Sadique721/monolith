package com.entitykart.monolith.event;

import com.entitykart.monolith.dto.response.CartItemDTO;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartCheckoutEvent {
    private Long customerId;
    private Long addressId;
    private List<CartItemDTO> items;
    private Double totalAmount;
    private String paymentMode;
    private String couponCode;
    private Double discountAmount;
    private String idempotencyKey;

    public CartCheckoutEvent(Long customerId, Long addressId, List<CartItemDTO> items, Double totalAmount, String paymentMode) {
        this.customerId = customerId;
        this.addressId = addressId;
        this.items = items;
        this.totalAmount = totalAmount;
        this.paymentMode = paymentMode;
    }

    public CartCheckoutEvent(Long customerId, Long addressId, List<CartItemDTO> items, Double totalAmount, String paymentMode, String idempotencyKey) {
        this.customerId = customerId;
        this.addressId = addressId;
        this.items = items;
        this.totalAmount = totalAmount;
        this.paymentMode = paymentMode;
        this.idempotencyKey = idempotencyKey;
    }
}
