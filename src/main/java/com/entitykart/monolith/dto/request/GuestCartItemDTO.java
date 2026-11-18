package com.entitykart.monolith.dto.request;

import lombok.Data;

/**
 * Represents a single guest cart item sent from the frontend
 * when merging the LocalStorage guest cart into the DB cart after login.
 */
@Data
public class GuestCartItemDTO {
    private Long productId;
    private Integer quantity;
}
