package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.ReviewDTO;
import com.entitykart.monolith.dto.request.ReviewRequest;
import com.entitykart.monolith.entity.ReviewEntity;
import com.entitykart.monolith.mapper.ReviewMapper;
import com.entitykart.monolith.repository.ReviewRepository;
import com.entitykart.monolith.service.ReviewService;
import com.entitykart.monolith.service.ReviewValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewValidator reviewValidator;

    @Mock
    private ReviewMapper reviewMapper;

    @InjectMocks
    private ReviewService reviewService;

    private ReviewRequest request;
    private ReviewEntity entity;
    private ReviewDTO dto;

    @BeforeEach
    void setUp() {
        request = new ReviewRequest();
        request.setProductId(1L);
        request.setCustomerId(100L);
        request.setRating(5);
        request.setComment("Excellent product!");

        entity = new ReviewEntity();
        entity.setReviewId(10L);
        entity.setProductId(1L);
        entity.setCustomerId(100L);
        entity.setRating(5);
        entity.setComment("Excellent product!");

        dto = new ReviewDTO();
        dto.setReviewId(10L);
        dto.setProductId(1L);
        dto.setCustomerId(100L);
        dto.setRating(5);
        dto.setComment("Excellent product!");
    }

    @Test
    @DisplayName("Unit Test: Create review successfully")
    void testCreateReview() {
        doNothing().when(reviewValidator).validatePurchase(100L, 1L);
        doNothing().when(reviewValidator).validateNotAlreadyReviewed(100L, 1L);
        when(reviewRepository.save(any(ReviewEntity.class))).thenReturn(entity);
        when(reviewMapper.toDTO(entity)).thenReturn(dto);

        ReviewDTO result = reviewService.createReview(request);

        assertNotNull(result);
        assertEquals(5, result.getRating());
        assertEquals("Excellent product!", result.getComment());
        verify(reviewRepository, times(1)).save(any(ReviewEntity.class));
    }

    @Test
    @DisplayName("Unit Test: Delete review when review not found throws exception")
    void testDeleteReviewNotFound() {
        when(reviewRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> {
            reviewService.deleteReview(999L, 100L, false);
        });
    }
}
