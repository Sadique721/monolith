
package com.entitykart.monolith.mapper;

import com.entitykart.monolith.dto.response.WishlistItemDTO;
import com.entitykart.monolith.entity.WishlistItemEntity;

import org.springframework.stereotype.Component;

@Component
public class WishlistMapper {

    /*
     * Convert Wishlist Entity into Wishlist DTO.
     *
     * Product information is passed from the service layer.
     * This mapper does not perform database queries.
     */

    public WishlistItemDTO toDTO(
            WishlistItemEntity entity,
            String productName,
            String productImage,
            Double price) {

        if (entity == null) {
            return null;
        }

        WishlistItemDTO dto = new WishlistItemDTO();

        dto.setWishlistId(entity.getWishlistId());
        dto.setProductId(entity.getProductId());

        dto.setProductName(productName);
        dto.setProductImage(productImage);
        dto.setPrice(price);

        dto.setAddedAt(entity.getAddedAt());

        return dto;
    }

    /*
     * Convert Wishlist DTO into Wishlist Entity.
     *
     * Customer ID must come from the authenticated service/controller
     * flow, never from a client-provided DTO.
     *
     * Database-generated wishlistId and addedAt are not copied
     * from the incoming DTO.
     */

    public WishlistItemEntity toEntity(
            WishlistItemDTO dto,
            Long customerId) {

        if (dto == null) {
            return null;
        }

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null."
            );
        }

        if (dto.getProductId() == null) {
            throw new IllegalArgumentException(
                    "Product ID cannot be null."
            );
        }

        WishlistItemEntity entity = new WishlistItemEntity();

        entity.setCustomerId(customerId);
        entity.setProductId(dto.getProductId());

        return entity;
    }
}
