package com.entitykart.monolith.dto.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductImageDTO {
    private Long imageId;
    private Long productId;
    private String imageUrl;
    private Integer displayOrder;
    private Boolean isPrimary;
    private LocalDateTime createdAt;
}
