package com.entitykart.monolith.dto.response;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class WishlistItemDTO {

    private Long wishlistId;
    private Long productId;
    private String productName;
    private String productImage;
    private Double price;
    private LocalDateTime addedAt;
}
