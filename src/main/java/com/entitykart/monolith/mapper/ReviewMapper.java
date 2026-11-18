package com.entitykart.monolith.mapper;

import com.entitykart.monolith.dto.response.ReviewDTO;
import com.entitykart.monolith.entity.ReviewEntity;
import com.entitykart.monolith.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReviewMapper {

    private final UserRepository userRepository;

    public ReviewDTO toDTO(ReviewEntity entity) {
        if (entity == null) {
            return null;
        }
        ReviewDTO dto = new ReviewDTO();
        dto.setReviewId(entity.getReviewId());
        dto.setProductId(entity.getProductId());
        dto.setCustomerId(entity.getCustomerId());
        dto.setRating(entity.getRating());
        dto.setComment(entity.getComment());
        dto.setCreatedAt(entity.getCreatedAt());
        if (entity.getCustomerId() != null) {
            userRepository.findById(entity.getCustomerId())
                    .ifPresent(u -> dto.setCustomerName(u.getName()));
        }
        return dto;
    }

    public ReviewEntity toEntity(ReviewDTO dto) {
        if (dto == null) {
            return null;
        }
        ReviewEntity entity = new ReviewEntity();
        entity.setReviewId(dto.getReviewId());
        entity.setProductId(dto.getProductId());
        entity.setCustomerId(dto.getCustomerId());
        entity.setRating(dto.getRating());
        entity.setComment(dto.getComment());
        return entity;
    }
}
