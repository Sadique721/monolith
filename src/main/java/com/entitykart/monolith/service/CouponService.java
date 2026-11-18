package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.CouponValidationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class CouponService {

    public CouponValidationResponse validateCoupon(String code, Double cartTotal) {
        if (code == null || code.isBlank()) {
            return new CouponValidationResponse(
                    false, code, null, null, null, "Invalid coupon code");
        }

        String upper = code.trim().toUpperCase();

        return switch (upper) {
            case "SAVE10" -> new CouponValidationResponse(
                    true, upper, "PERCENT", 10.0, 500.0, "10% off (max ₹500)");
            case "FLAT100" -> {
                if (cartTotal == null || cartTotal < 500) {
                    yield new CouponValidationResponse(
                            false, upper, "FIXED", 100.0, null, "Minimum order ₹500 required");
                }
                yield new CouponValidationResponse(
                        true, upper, "FIXED", 100.0, null, "Flat ₹100 off");
            }
            case "ENTITYKART20" -> {
                if (cartTotal == null || cartTotal < 1000) {
                    yield new CouponValidationResponse(
                            false, upper, "PERCENT", 20.0, 1000.0, "Minimum order ₹1000 required");
                }
                yield new CouponValidationResponse(
                        true, upper, "PERCENT", 20.0, 1000.0, "20% off (max ₹1000)");
            }
            default -> new CouponValidationResponse(
                    false, code, null, null, null, "Coupon not found or expired");
        };
    }

    public double calculateDiscount(CouponValidationResponse couponRes, double total) {
        if (couponRes == null || !couponRes.isValid()) {
            return 0.0;
        }
        if ("PERCENT".equalsIgnoreCase(couponRes.getType())) {
            double pctDiscount = total * (couponRes.getDiscountValue() / 100.0);
            if (couponRes.getMaxDiscount() != null && pctDiscount > couponRes.getMaxDiscount()) {
                pctDiscount = couponRes.getMaxDiscount();
            }
            return pctDiscount;
        } else if ("FIXED".equalsIgnoreCase(couponRes.getType())) {
            return Math.min(total, couponRes.getDiscountValue());
        }
        return 0.0;
    }
}
