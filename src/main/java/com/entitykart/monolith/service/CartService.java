package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.CartItemDTO;
import com.entitykart.monolith.dto.CheckoutRequest;
import com.entitykart.monolith.dto.OrderResponse;
import com.entitykart.monolith.dto.ProductDTO;
import com.entitykart.monolith.entity.CartItemEntity;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.mapper.CartMapper;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.dto.CouponValidationResponse;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartService {

    private final CartRepository cartRepository;
    private final ProductService productService;
    private final OrderService orderService;
    private final CartMapper cartMapper;
    private final CouponService couponService;

    @Transactional
    public void addToCart(Long customerId, Long productId, Integer quantity, Double price) {
        validateQuantity(quantity);
        if (quantity > 100) {
            throw new RuntimeException("Cannot add more than 100 units of a product to cart at once");
        }

        Double actualPrice;
        try {
            ProductDTO product = productService.getProduct(productId);
            if (product == null) {
                throw new RuntimeException("Product not found");
            }
            if ("INACTIVE".equalsIgnoreCase(product.getStatus())) {
                throw new RuntimeException("Product is currently unavailable");
            }
            if (product.getStockQuantity() != null && product.getStockQuantity() < quantity) {
                throw new RuntimeException("Insufficient stock. Only " + product.getStockQuantity() + " items available.");
            }
            if (product.getPrice() == null) {
                throw new RuntimeException("Product price is not configured");
            }
            actualPrice = product.getPrice().doubleValue();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Could not validate product info: {}", e.getMessage());
            throw new RuntimeException("Product validation failed: " + e.getMessage());
        }

        validatePrice(actualPrice);

        CartItemEntity existing = cartRepository.findByCustomerIdAndProductId(customerId, productId).orElse(null);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + quantity);
            cartRepository.save(existing);
        } else {
            CartItemEntity item = new CartItemEntity();
            item.setCustomerId(customerId);
            item.setProductId(productId);
            item.setQuantity(quantity);
            item.setPrice(actualPrice);
            cartRepository.save(item);
        }

        log.info("Added product {} to cart of customer {}", productId, customerId);
    }

    @Transactional
    public void updateQuantity(Long customerId, Long productId, Integer quantity) {
        CartItemEntity item = cartRepository.findByCustomerIdAndProductId(customerId, productId)
                .orElseThrow(() -> new RuntimeException("Item not in cart"));

        if (quantity == null || quantity <= 0) {
            cartRepository.delete(item);
        } else {
            if (quantity > 100) {
                throw new RuntimeException("Cannot exceed 100 units of a product in cart");
            }
            item.setQuantity(quantity);
            cartRepository.save(item);
        }
    }

    @Transactional
    public void removeItem(Long customerId, Long productId) {
        cartRepository.deleteByCustomerIdAndProductId(customerId, productId);
    }

    @Transactional
    public void clearCart(Long customerId) {
        cartRepository.deleteByCustomerId(customerId);
    }

    /**
     * Merges guest cart items (from LocalStorage) into the authenticated customer's DB cart.
     * Called from POST /api/cart/merge after user logs in.
     * Uses addToCart logic — existing items get their quantities incremented.
     */
    @Transactional
    public List<CartItemDTO> mergeGuestCart(Long customerId, List<com.entitykart.monolith.dto.GuestCartItemDTO> guestItems) {
        if (guestItems == null || guestItems.isEmpty() || customerId == null) {
            return getCartItems(customerId);
        }
        for (com.entitykart.monolith.dto.GuestCartItemDTO guestItem : guestItems) {
            if (guestItem.getProductId() != null && guestItem.getQuantity() != null && guestItem.getQuantity() > 0) {
                try {
                    addToCart(customerId, guestItem.getProductId(), guestItem.getQuantity(), null);
                    log.info("Merged guest item: productId={} qty={} for customer={}", guestItem.getProductId(), guestItem.getQuantity(), customerId);
                } catch (Exception e) {
                    // Skip invalid/unavailable products silently during merge
                    log.warn("Skipping guest cart item productId={} during merge: {}", guestItem.getProductId(), e.getMessage());
                }
            }
        }
        return getCartItems(customerId);
    }

    @Transactional(readOnly = true)
    public List<CartItemDTO> getCartItems(Long customerId) {
        List<CartItemEntity> items = cartRepository.findByCustomerId(customerId);
        if (items.isEmpty()) {
            return java.util.Collections.emptyList();
        }

        List<Long> productIds = items.stream()
                .map(CartItemEntity::getProductId)
                .distinct()
                .collect(Collectors.toList());

        java.util.Map<Long, ProductDTO> productMap = new java.util.HashMap<>();
        try {
            List<ProductDTO> productInfos = productService.getProductsByIds(productIds);
            if (productInfos != null) {
                for (ProductDTO info : productInfos) {
                    if (info != null && info.getProductId() != null) {
                        productMap.put(info.getProductId(), info);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Could not load product details in batch: {}", e.getMessage());
        }

        return items.stream()
                .map(item -> {
                    ProductDTO info = productMap.get(item.getProductId());
                    String name = info != null ? info.getProductName() : "Product " + item.getProductId();
                    String imgUrl = info != null ? info.getMainImageURL() : null;
                    Double currentPrice = (info != null && info.getPrice() != null) ? info.getPrice().doubleValue() : item.getPrice();
                    CartItemDTO dto = cartMapper.toDTO(item, name, imgUrl);
                    if (dto != null && currentPrice != null) {
                        dto.setPrice(currentPrice);
                        dto.setSubtotal(dto.getQuantity() * currentPrice);
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Double getCartTotal(Long customerId) {
        List<CartItemDTO> items = getCartItems(customerId);
        if (items.isEmpty()) return 0.0;
        return items.stream()
                .mapToDouble(i -> (i.getPrice() != null ? i.getPrice() : 0.0) * (i.getQuantity() != null ? i.getQuantity() : 1))
                .sum();
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        Long customerId = request.getCustomerId();
        List<CartItemDTO> allItems = getCartItems(customerId);
        if (allItems.isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        List<CartItemDTO> items = allItems;
        boolean isSelective = request.getSelectedProductIds() != null && !request.getSelectedProductIds().isEmpty();
        if (isSelective) {
            items = allItems.stream()
                    .filter(item -> request.getSelectedProductIds().contains(item.getProductId()))
                    .collect(Collectors.toList());
            if (items.isEmpty()) {
                throw new RuntimeException("None of the selected items were found in your cart");
            }
        }

        // Live product price and status re-validation from catalog
        List<Long> productIds = items.stream().map(CartItemDTO::getProductId).distinct().collect(Collectors.toList());
        List<ProductDTO> liveProducts = productService.getProductsByIds(productIds);
        java.util.Map<Long, ProductDTO> productMap = liveProducts != null 
                ? liveProducts.stream().collect(Collectors.toMap(ProductDTO::getProductId, p -> p, (a, b) -> a))
                : java.util.Collections.emptyMap();

        for (CartItemDTO item : items) {
            ProductDTO live = productMap.get(item.getProductId());
            if (live == null) {
                throw new RuntimeException("Product #" + item.getProductId() + " not found in catalog");
            }
            if ("INACTIVE".equalsIgnoreCase(live.getStatus())) {
                throw new RuntimeException("Product '" + live.getProductName() + "' is currently unavailable");
            }
            if (live.getStockQuantity() != null && live.getStockQuantity() < item.getQuantity()) {
                throw new RuntimeException("Insufficient stock for '" + live.getProductName() + "'. Only " + live.getStockQuantity() + " available.");
            }
            if (live.getPrice() == null) {
                throw new RuntimeException("Product '" + live.getProductName() + "' has invalid price configuration");
            }

            Double livePrice = live.getPrice().doubleValue();
            if (item.getPrice() == null || Math.abs(item.getPrice() - livePrice) > 0.001) {
                log.info("Price synchronized for customer {} productId {}: {} -> {}", customerId, item.getProductId(), item.getPrice(), livePrice);
                item.setPrice(livePrice);
                cartRepository.findByCustomerIdAndProductId(customerId, item.getProductId())
                        .ifPresent(entity -> {
                            entity.setPrice(livePrice);
                            cartRepository.save(entity);
                        });
            }
        }

        Double total = items.stream()
                .mapToDouble(i -> (i.getPrice() != null ? i.getPrice() : 0.0) * (i.getQuantity() != null ? i.getQuantity() : 1))
                .sum();

        Double discountAmount = 0.0;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            CouponValidationResponse couponRes = couponService.validateCoupon(request.getCouponCode(), total);
            if (couponRes.isValid()) {
                discountAmount = couponService.calculateDiscount(couponRes, total);
                log.info("Coupon '{}' applied for customer {}: discount={}", request.getCouponCode(), customerId, discountAmount);
            } else {
                throw new RuntimeException("Invalid coupon code: " + couponRes.getMessage());
            }
        }
        double finalTotal = Math.max(0.0, total - discountAmount);
        
        List<CartItemDTO> sharedItems = items.stream()
                .map(item -> {
                    CartItemDTO d = new CartItemDTO();
                    d.setProductId(item.getProductId());
                    d.setQuantity(item.getQuantity());
                    d.setPrice(item.getPrice());
                    return d;
                })
                .collect(Collectors.toList());

        CartCheckoutEvent event = new CartCheckoutEvent(
                customerId,
                request.getAddressId(),
                sharedItems,
                finalTotal,
                request.getPaymentMode()
        );

        com.entitykart.monolith.dto.OrderDTO orderDTO = orderService.createOrder(event);

        // For CARD and RAZORPAY: DO NOT clear the cart yet.
        // The frontend will call DELETE /api/cart/clear only after the payment gateway
        // confirms the charge (via PaymentService callback). This prevents the cart
        // from being wiped on a declined/failed payment.
        String paymentMode = request.getPaymentMode();
        boolean isGatewayPayment = "CARD".equalsIgnoreCase(paymentMode) || "RAZORPAY".equalsIgnoreCase(paymentMode);
        if (!isGatewayPayment) {
            if (isSelective) {
                for (Long pId : request.getSelectedProductIds()) {
                    cartRepository.deleteByCustomerIdAndProductId(customerId, pId);
                }
                log.info("Cleared selected {} items from cart for customer {} after {} order {}",
                        request.getSelectedProductIds().size(), customerId, paymentMode, orderDTO.getOrderId());
            } else {
                clearCart(customerId);
                log.info("Cart cleared completely for customer {} after {} order {}", customerId, paymentMode, orderDTO.getOrderId());
            }
        } else {
            log.info("Cart NOT cleared for customer {} — gateway payment {} awaiting confirmation for orderId={}",
                    customerId, paymentMode, orderDTO.getOrderId());
        }

        log.info("Synchronous order creation completed for customer {} -> orderId: {}", customerId, orderDTO.getOrderId());
        
        OrderResponse orderResponse = new OrderResponse();
        orderResponse.setOrderId(orderDTO.getOrderId());
        orderResponse.setCustomerId(orderDTO.getCustomerId());
        orderResponse.setAddressId(orderDTO.getAddressId());
        orderResponse.setTotalAmount(orderDTO.getTotalAmount());
        orderResponse.setOrderStatus(orderDTO.getOrderStatus());
        orderResponse.setPaymentStatus(orderDTO.getPaymentStatus());
        orderResponse.setOrderDate(orderDTO.getOrderDate());
        return orderResponse;
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException("Quantity must be greater than zero");
        }
    }

    private void validatePrice(Double price) {
        if (price == null || price < 0) {
            throw new RuntimeException("Price must be zero or greater");
        }
    }

    public CouponValidationResponse validateCoupon(String code, Double cartTotal) {
        return couponService.validateCoupon(code, cartTotal);
    }
}
