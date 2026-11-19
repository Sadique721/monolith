package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.RatingStatsDTO;
import com.entitykart.monolith.dto.response.ReviewDTO;
import com.entitykart.monolith.dto.request.ReviewRequest;
import com.entitykart.monolith.entity.ReviewEntity;
import com.entitykart.monolith.repository.ReviewRepository;
import com.entitykart.monolith.mapper.ReviewMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewValidator reviewValidator;
    private final ReviewMapper reviewMapper;

    @Transactional
    public ReviewDTO createReview(ReviewRequest request) {
        reviewValidator.validatePurchase(request.getCustomerId(), request.getProductId());
        reviewValidator.validateNotAlreadyReviewed(request.getCustomerId(), request.getProductId());

        ReviewEntity entity = new ReviewEntity();
        entity.setProductId(request.getProductId());
        entity.setCustomerId(request.getCustomerId());
        entity.setRating(request.getRating());
        entity.setComment(request.getComment());

        ReviewEntity saved = reviewRepository.save(entity);
        log.info("New review created for product {} by customer {}", request.getProductId(), request.getCustomerId());
        return reviewMapper.toDTO(saved);
    }

    @Transactional
    public ReviewDTO updateReview(Long reviewId, ReviewRequest request) {
        return updateReview(reviewId, request, request != null ? request.getCustomerId() : null, false);
    }

    @Transactional
    public ReviewDTO updateReview(Long reviewId, ReviewRequest request, Long customerId, boolean isAdmin) {
        ReviewEntity entity = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));

        if (!isAdmin) {
            Long effectiveCustId = customerId != null ? customerId : (request != null ? request.getCustomerId() : null);
            if (effectiveCustId == null || !entity.getCustomerId().equals(effectiveCustId)) {
                throw new RuntimeException("Unauthorized: Cannot update another user's review");
            }
        }

        if (request != null) {
            if (request.getRating() != null) {
                if (request.getRating() < 1 || request.getRating() > 5) {
                    throw new IllegalArgumentException("Rating must be between 1 and 5");
                }
                entity.setRating(request.getRating());
            }
            if (request.getComment() != null && !request.getComment().isBlank()) {
                entity.setComment(request.getComment().trim());
            }
        }
        return reviewMapper.toDTO(reviewRepository.save(entity));
    }

    @Transactional
    public void deleteReview(Long reviewId, Long customerId, boolean isAdmin) {
        ReviewEntity entity = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));
        reviewValidator.validateDeletePermission(entity, customerId, isAdmin);
        entity.setDeleted(true);
        entity.setDeletedAt(java.time.LocalDateTime.now());
        reviewRepository.delete(entity);
        log.info("Review {} soft-deleted", reviewId);
    }

    @Transactional(readOnly = true)
    public Page<ReviewDTO> getReviewsByProduct(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId, pageable).map(reviewMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<ReviewDTO> getReviewsByCustomer(Long customerId, Pageable pageable) {
        return reviewRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable).map(reviewMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<ReviewDTO> getAllReviews(Pageable pageable) {
        return reviewRepository.findAll(pageable).map(reviewMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public RatingStatsDTO getRatingStats(Long productId) {
        RatingStatsDTO stats = new RatingStatsDTO();
        stats.setAverageRating(defaultDouble(reviewRepository.getAverageRatingForProduct(productId)));
        stats.setTotalReviews(reviewRepository.getReviewCountForProduct(productId));

        List<Object[]> distribution = reviewRepository.getRatingDistributionForProduct(productId);
        Map<Integer, Long> map = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            map.put(i, 0L);
        }
        for (Object[] row : distribution) {
            map.put((Integer) row[0], (Long) row[1]);
        }
        stats.setRatingDistribution(map);
        return stats;
    }

    private Double defaultDouble(Double value) {
        return value == null ? 0.0 : value;
    }

    public Map<String, Object> getReviewStats() {
        Map<String, Object> stats = new HashMap<>();
        List<Object[]> ratingCounts = reviewRepository.getRatingDistributionAll();
        
        long totalReviews = 0;
        double sumRatings = 0.0;
        for (Object[] row : ratingCounts) {
            Integer rating = (Integer) row[0];
            Long count = (Long) row[1];
            totalReviews += count;
            sumRatings += (rating * count);
        }
        Double avgRating = totalReviews > 0 ? (sumRatings / totalReviews) : 0.0;
        long productsWithReviews = reviewRepository.countProductsWithReviews();
        long activeReviewers = reviewRepository.countDistinctCustomers();

        stats.put("totalReviews", totalReviews);
        stats.put("avgRating", avgRating);
        stats.put("productsWithReviews", productsWithReviews);
        stats.put("activeReviewers", activeReviewers);
        return stats;
    }

    public Map<String, Object> getRatingDistribution() {
        Map<String, Object> stats = getReviewStats();
        List<Object[]> ratingCounts = reviewRepository.getRatingDistributionAll();

        long oneStar = 0, twoStar = 0, threeStar = 0, fourStar = 0, fiveStar = 0;
        for (Object[] row : ratingCounts) {
            Integer rating = (Integer) row[0];
            Long count = (Long) row[1];
            switch (rating) {
                case 1: oneStar = count; break;
                case 2: twoStar = count; break;
                case 3: threeStar = count; break;
                case 4: fourStar = count; break;
                case 5: fiveStar = count; break;
            }
        }

        stats.put("oneStar", oneStar);
        stats.put("twoStar", twoStar);
        stats.put("threeStar", threeStar);
        stats.put("fourStar", fourStar);
        stats.put("fiveStar", fiveStar);
        return stats;
    }

    public Map<String, Object> getMonthlyReviews(Integer year) {
        Map<String, Object> response = new HashMap<>();
        if (year == null) {
            year = java.time.Year.now().getValue();
        }

        List<Integer> monthlyData = new java.util.ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            monthlyData.add(0);
        }

        List<Object[]> monthlyCounts = reviewRepository.getMonthlyReviewStats(year);
        for (Object[] row : monthlyCounts) {
            Integer month = (Integer) row[0];
            Long count = (Long) row[1];
            if (month >= 1 && month <= 12) {
                monthlyData.set(month - 1, count.intValue());
            }
        }

        response.put("year", year);
        response.put("monthlyData", monthlyData);
        return response;
    }

    /** Total review count across all products */
    public long getTotalReviewCount() {
        return reviewRepository.count();
    }

    /** Overall average rating across all products */
    public double getOverallAverageRating() {
        Double avg = reviewRepository.findOverallAverageRating();
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }

    /** Count reviews by star rating (1–5) */
    public long getCountByRating(int rating) {
        return reviewRepository.countByRating(rating);
    }
}
