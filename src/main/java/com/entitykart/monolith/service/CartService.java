
package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.response.CouponValidationResponse;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.CartItemEntity;
import com.entitykart.monolith.entity.CheckoutIdempotencyEntity;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.ProductVariantEntity;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.exception.IdempotencyConflictException;
import com.entitykart.monolith.exception.IdempotencyValidationException;
import com.entitykart.monolith.exception.InsufficientStockException;
import com.entitykart.monolith.mapper.CartMapper;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.CheckoutIdempotencyRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductVariantRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private final ProductVariantRepository productVariantRepository;
    private final CheckoutIdempotencyRepository checkoutIdempotencyRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    /**
     * Finds a cart item using the exact customer, product and variant combination.
     *
     * If variantId is null, only a cart item whose variant_id IS NULL is returned.
     * This prevents accidentally selecting a different product variant.
     */
    private Optional<CartItemEntity> findCartItem(
            Long customerId,
            Long productId,
            Long variantId) {

        if (variantId == null) {
            return cartRepository
                    .findByCustomerIdAndProductIdAndVariantIdIsNull(
                            customerId,
                            productId
                    );
        }

        return cartRepository
                .findByCustomerIdAndProductIdAndVariantId(
                        customerId,
                        productId,
                        variantId
                );
    }

    @Transactional
    public void addToCart(
            Long customerId,
            Long productId,
            Integer quantity,
            Double price) {

        addToCart(customerId, productId, null, quantity, price);
    }

    @Transactional
    public void addToCart(
            Long customerId,
            Long productId,
            Long variantId,
            Integer quantity,
            Double price) {

        validateQuantity(quantity);

        if (quantity > 100) {
            throw new RuntimeException(
                    "Cannot add more than 100 units of a product to cart at once"
            );
        }

        ProductDTO product = productService.getProduct(productId);

        if (product == null) {
            throw new RuntimeException(
                    "Product not found with id: " + productId
            );
        }

        if ("INACTIVE".equalsIgnoreCase(product.getStatus())) {
            throw new RuntimeException(
                    "Product '" + product.getProductName()
                            + "' is currently unavailable"
            );
        }

        Double actualPrice;
        String variantName = null;

        if (variantId != null) {

            ProductVariantEntity variant = productVariantRepository
                    .findById(variantId)
                    .orElseThrow(() -> new RuntimeException(
                            "Product variant not found: " + variantId
                    ));

            if (!variant.getProductId().equals(productId)) {
                throw new RuntimeException(
                        "Variant " + variantId
                                + " does not belong to product " + productId
                );
            }

            if (variant.getStockQuantity() != null
                    && variant.getStockQuantity() < quantity) {

                throw new InsufficientStockException(
                        "Insufficient stock for variant '"
                                + variant.getVariantName()
                                + "'. Only "
                                + variant.getStockQuantity()
                                + " items available."
                );
            }

            actualPrice = variant.getPrice() != null
                    ? variant.getPrice().doubleValue()
                    : product.getPrice().doubleValue();

            variantName = variant.getVariantName();

        } else {

            if (product.getStockQuantity() != null
                    && product.getStockQuantity() < quantity) {

                throw new InsufficientStockException(
                        "Insufficient stock for '"
                                + product.getProductName()
                                + "'. Only "
                                + product.getStockQuantity()
                                + " items available."
                );
            }

            if (product.getPrice() == null) {
                throw new RuntimeException(
                        "Product price is not configured"
                );
            }

            actualPrice = product.getPrice().doubleValue();
        }

        validatePrice(actualPrice);

        // Exact variant lookup; no ambiguous product-only lookup.
        CartItemEntity existing = findCartItem(
                customerId,
                productId,
                variantId
        ).orElse(null);

        if (existing != null) {

            existing.setQuantity(existing.getQuantity() + quantity);
            existing.setPrice(actualPrice);

            cartRepository.save(existing);

        } else {

            Optional<CartItemEntity> softDeleted = Optional.empty();

            try {
                softDeleted = cartRepository
                        .findAnyByCustomerIdAndProductIdAndVariantId(
                                customerId,
                                productId,
                                variantId
                        );
            } catch (Exception ignored) {
                // Preserve existing soft-delete recovery behavior.
            }

            if (softDeleted.isPresent()
                    && softDeleted.get().isDeleted()) {

                CartItemEntity item = softDeleted.get();

                item.setDeleted(false);
                item.setDeletedAt(null);
                item.setQuantity(quantity);
                item.setPrice(actualPrice);

                cartRepository.save(item);

            } else {

                CartItemEntity item = new CartItemEntity();

                item.setCustomerId(customerId);
                item.setProductId(productId);
                item.setVariantId(variantId);
                item.setQuantity(quantity);
                item.setPrice(actualPrice);
                item.setDeleted(false);

                try {

                    cartRepository.save(item);

                } catch (org.springframework.dao.DataIntegrityViolationException e) {

                    log.info(
                            "Concurrent cart insert race detected for customerId={} productId={} variantId={}. Merging quantity.",
                            customerId,
                            productId,
                            variantId
                    );

                    CartItemEntity raceItem = findCartItem(
                            customerId,
                            productId,
                            variantId
                    ).orElse(null);

                    if (raceItem != null) {

                        raceItem.setQuantity(
                                raceItem.getQuantity() + quantity
                        );

                        raceItem.setDeleted(false);
                        raceItem.setDeletedAt(null);

                        cartRepository.save(raceItem);
                    }
                }
            }
        }

        log.info(
                "Added product {} (variant: {}, name: {}) to cart of customer {}",
                productId,
                variantId,
                variantName != null ? variantName : "Standard",
                customerId
        );
    }

    @Transactional
    public void updateQuantity(
            Long customerId,
            Long productId,
            Integer quantity) {

        updateQuantity(customerId, productId, null, quantity);
    }

    @Transactional
    public void updateQuantity(
            Long customerId,
            Long productId,
            Long variantId,
            Integer quantity) {

        // Exact lookup. Do not fall back to product-only lookup.
        CartItemEntity item = findCartItem(
                customerId,
                productId,
                variantId
        ).orElseThrow(() -> new RuntimeException("Item not in cart"));

        if (quantity == null || quantity <= 0) {

            item.setDeleted(true);
            item.setDeletedAt(LocalDateTime.now());

            cartRepository.delete(item);

        } else {

            if (quantity > 100) {
                throw new RuntimeException(
                        "Cannot exceed 100 units of a product in cart"
                );
            }

            item.setQuantity(quantity);

            cartRepository.save(item);
        }
    }

    @Transactional
    public void removeItem(
            Long customerId,
            Long productId) {

        removeItem(customerId, productId, null);
    }

    @Transactional
    public void removeItem(
            Long customerId,
            Long productId,
            Long variantId) {

        Optional<CartItemEntity> itemOpt = findCartItem(
                customerId,
                productId,
                variantId
        );

        itemOpt.ifPresent(item -> {

            item.setDeleted(true);
            item.setDeletedAt(LocalDateTime.now());

            cartRepository.delete(item);
        });
    }

    @Transactional
    public void clearCart(Long customerId) {

        List<CartItemEntity> items =
                cartRepository.findByCustomerId(customerId);

        for (CartItemEntity item : items) {

            item.setDeleted(true);
            item.setDeletedAt(LocalDateTime.now());

            cartRepository.delete(item);
        }
    }

    @Transactional
    public List<CartItemDTO> mergeGuestCart(
            Long customerId,
            List<com.entitykart.monolith.dto.request.GuestCartItemDTO> guestItems) {

        if (guestItems == null || guestItems.isEmpty()
                || customerId == null) {

            return getCartItems(customerId);
        }

        for (com.entitykart.monolith.dto.request.GuestCartItemDTO guestItem
                : guestItems) {

            if (guestItem.getProductId() != null
                    && guestItem.getQuantity() != null
                    && guestItem.getQuantity() > 0) {

                try {

                    addToCart(
                            customerId,
                            guestItem.getProductId(),
                            guestItem.getQuantity(),
                            null
                    );

                    log.info(
                            "Merged guest item: productId={} qty={} for customer={}",
                            guestItem.getProductId(),
                            guestItem.getQuantity(),
                            customerId
                    );

                } catch (Exception e) {

                    log.warn(
                            "Skipping guest cart item productId={} during merge: {}",
                            guestItem.getProductId(),
                            e.getMessage()
                    );
                }
            }
        }

        return getCartItems(customerId);
    }

    @Transactional(readOnly = true)
    public List<CartItemDTO> getCartItems(Long customerId) {

        List<CartItemEntity> items =
                cartRepository.findByCustomerId(customerId);

        if (items.isEmpty()) {
            return java.util.Collections.emptyList();
        }

        List<Long> productIds = items.stream()
                .map(CartItemEntity::getProductId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, ProductDTO> productMap = new HashMap<>();

        try {

            List<ProductDTO> productInfos =
                    productService.getProductsByIds(productIds);

            if (productInfos != null) {

                for (ProductDTO info : productInfos) {

                    if (info != null && info.getProductId() != null) {
                        productMap.put(info.getProductId(), info);
                    }
                }
            }

        } catch (Exception e) {

            log.warn(
                    "Could not load product details in batch: {}",
                    e.getMessage()
            );
        }

        Map<Long, ProductVariantEntity> variantMap = new HashMap<>();

        List<Long> variantIds = items.stream()
                .map(CartItemEntity::getVariantId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (!variantIds.isEmpty()) {

            productVariantRepository.findAllById(variantIds)
                    .forEach(v -> variantMap.put(v.getVariantId(), v));
        }

        return items.stream()
                .map(item -> {

                    ProductDTO info =
                            productMap.get(item.getProductId());

                    ProductVariantEntity variant =
                            item.getVariantId() != null
                                    ? variantMap.get(item.getVariantId())
                                    : null;

                    String name = info != null
                            ? info.getProductName()
                            : "Product " + item.getProductId();

                    String imgUrl =
                            variant != null
                                    && variant.getImageUrl() != null
                                    && !variant.getImageUrl().isBlank()
                                    ? variant.getImageUrl()
                                    : (info != null
                                    ? info.getMainImageURL()
                                    : null);

                    Double currentPrice =
                            variant != null && variant.getPrice() != null
                                    ? variant.getPrice().doubleValue()
                                    : (info != null && info.getPrice() != null
                                    ? info.getPrice().doubleValue()
                                    : item.getPrice());

                    CartItemDTO dto =
                            cartMapper.toDTO(item, name, imgUrl);

                    if (dto != null) {

                        if (variant != null) {
                            dto.setVariantName(variant.getVariantName());
                        }

                        if (currentPrice != null) {
                            dto.setPrice(currentPrice);
                            dto.setSubtotal(
                                    dto.getQuantity() * currentPrice
                            );
                        }
                    }

                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Double getCartTotal(Long customerId) {

        List<CartItemDTO> items = getCartItems(customerId);

        if (items.isEmpty()) {
            return 0.0;
        }

        return items.stream()
                .mapToDouble(i ->
                        (i.getPrice() != null ? i.getPrice() : 0.0)
                                * (i.getQuantity() != null
                                ? i.getQuantity()
                                : 1)
                )
                .sum();
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {

        Long customerId = request.getCustomerId();

        String idempotencyKey = request.getIdempotencyKey();

        CheckoutIdempotencyEntity idempotencyRecord = null;

        // 1. Decoupled Idempotency Gate
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {

            String requestHash = computeRequestHash(request);

            Optional<CheckoutIdempotencyEntity> keyOpt =
                    checkoutIdempotencyRepository
                            .findByCustomerIdAndIdempotencyKey(
                                    customerId,
                                    idempotencyKey
                            );

            if (keyOpt.isPresent()) {

                CheckoutIdempotencyEntity existing = keyOpt.get();

                if (!requestHash.equals(existing.getRequestHash())) {

                    throw new IdempotencyValidationException(
                            "Idempotency key '" + idempotencyKey
                                    + "' has already been used with a different request payload."
                    );
                }

                if ("COMPLETED".equalsIgnoreCase(existing.getStatus())) {

                    log.info(
                            "Idempotent checkout hit: returning cached order response for customer {} key {}",
                            customerId,
                            idempotencyKey
                    );

                    try {

                        return objectMapper.readValue(
                                existing.getResponseBody(),
                                OrderResponse.class
                        );

                    } catch (Exception e) {

                        log.error(
                                "Failed to deserialize cached order response: {}",
                                e.getMessage()
                        );
                    }

                } else if ("PROCESSING".equalsIgnoreCase(existing.getStatus())) {

                    if (existing.getExpiresAt() != null
                            && existing.getExpiresAt().isAfter(LocalDateTime.now())) {

                        throw new IdempotencyConflictException(
                                "A checkout request with idempotency key '"
                                        + idempotencyKey
                                        + "' is currently being processed."
                        );
                    }

                    // Lease expired: Check whether order was committed.
                    Optional<OrderEntity> crashedOrderOpt =
                            orderRepository
                                    .findByCustomerIdAndIdempotencyKey(
                                            customerId,
                                            idempotencyKey
                                    );

                    if (crashedOrderOpt.isPresent()) {

                        OrderEntity crashedOrder = crashedOrderOpt.get();

                        OrderResponse recovered =
                                buildOrderResponse(crashedOrder);

                        try {

                            existing.setStatus("COMPLETED");
                            existing.setOrderId(crashedOrder.getOrderId());

                            existing.setResponseBody(
                                    objectMapper.writeValueAsString(recovered)
                            );

                            existing.setUpdatedAt(LocalDateTime.now());

                            checkoutIdempotencyRepository.save(existing);

                        } catch (Exception ignored) {
                        }

                        log.info(
                                "Recovered completed order #{} for crashed checkout key {}",
                                crashedOrder.getOrderId(),
                                idempotencyKey
                        );

                        return recovered;
                    }

                    // Renew processing lease for retry.
                    existing.setExpiresAt(
                            LocalDateTime.now().plusMinutes(2)
                    );

                    existing.setUpdatedAt(LocalDateTime.now());

                    idempotencyRecord =
                            checkoutIdempotencyRepository.save(existing);
                }

            } else {

                CheckoutIdempotencyEntity newKey =
                        CheckoutIdempotencyEntity.builder()
                                .customerId(customerId)
                                .idempotencyKey(idempotencyKey)
                                .requestHash(requestHash)
                                .status("PROCESSING")
                                .createdAt(LocalDateTime.now())
                                .expiresAt(
                                        LocalDateTime.now().plusMinutes(2)
                                )
                                .build();

                idempotencyRecord =
                        checkoutIdempotencyRepository.save(newKey);
            }
        }

        try {

            List<CartItemDTO> allItems = getCartItems(customerId);

            if (allItems.isEmpty()) {
                throw new RuntimeException("Cart is empty");
            }

            List<CartItemDTO> items = allItems;

            boolean isSelective =
                    request.getSelectedProductIds() != null
                            && !request.getSelectedProductIds().isEmpty();

            if (isSelective) {

                items = allItems.stream()
                        .filter(item ->
                                request.getSelectedProductIds()
                                        .contains(item.getProductId())
                        )
                        .collect(Collectors.toList());

                if (items.isEmpty()) {
                    throw new RuntimeException(
                            "None of the selected items were found in your cart"
                    );
                }
            }

            // Live product and variant price/status re-validation.
            List<Long> productIds = items.stream()
                    .map(CartItemDTO::getProductId)
                    .distinct()
                    .collect(Collectors.toList());

            List<ProductDTO> liveProducts =
                    productService.getProductsByIds(productIds);

            Map<Long, ProductDTO> productMap =
                    liveProducts != null
                            ? liveProducts.stream()
                            .collect(Collectors.toMap(
                                    ProductDTO::getProductId,
                                    p -> p,
                                    (a, b) -> a
                            ))
                            : java.util.Collections.emptyMap();

            Map<Long, ProductVariantEntity> variantMap =
                    new HashMap<>();

            List<Long> variantIds = items.stream()
                    .map(CartItemDTO::getVariantId)
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            if (!variantIds.isEmpty()) {

                productVariantRepository.findAllById(variantIds)
                        .forEach(v ->
                                variantMap.put(v.getVariantId(), v)
                        );
            }

            for (CartItemDTO item : items) {

                ProductDTO live =
                        productMap.get(item.getProductId());

                if (live == null) {
                    throw new RuntimeException(
                            "Product #" + item.getProductId()
                                    + " not found in catalog"
                    );
                }

                if ("INACTIVE".equalsIgnoreCase(live.getStatus())) {
                    throw new RuntimeException(
                            "Product '" + live.getProductName()
                                    + "' is currently unavailable"
                    );
                }

                Double livePrice;

                if (item.getVariantId() != null) {

                    ProductVariantEntity v =
                            variantMap.get(item.getVariantId());

                    if (v == null
                            || !v.getProductId().equals(item.getProductId())) {

                        throw new RuntimeException(
                                "Variant #" + item.getVariantId()
                                        + " is invalid for product '"
                                        + live.getProductName()
                                        + "'"
                        );
                    }

                    if (v.getStockQuantity() != null
                            && v.getStockQuantity() < item.getQuantity()) {

                        throw new InsufficientStockException(
                                "Insufficient stock for variant '"
                                        + v.getVariantName()
                                        + "'. Only "
                                        + v.getStockQuantity()
                                        + " available."
                        );
                    }

                    livePrice = v.getPrice() != null
                            ? v.getPrice().doubleValue()
                            : (live.getPrice() != null
                            ? live.getPrice().doubleValue()
                            : 0.0);

                } else {

                    if (live.getStockQuantity() != null
                            && live.getStockQuantity() < item.getQuantity()) {

                        throw new InsufficientStockException(
                                "Insufficient stock for '"
                                        + live.getProductName()
                                        + "'. Only "
                                        + live.getStockQuantity()
                                        + " available."
                        );
                    }

                    if (live.getPrice() == null) {
                        throw new RuntimeException(
                                "Product '" + live.getProductName()
                                        + "' has invalid price configuration"
                        );
                    }

                    livePrice = live.getPrice().doubleValue();
                }

                if (item.getPrice() == null
                        || Math.abs(item.getPrice() - livePrice) > 0.001) {

                    log.info(
                            "Price synchronized for customer {} productId {} variant {}: {} -> {}",
                            customerId,
                            item.getProductId(),
                            item.getVariantId(),
                            item.getPrice(),
                            livePrice
                    );

                    item.setPrice(livePrice);
                }
            }

            Double total = items.stream()
                    .mapToDouble(i ->
                            (i.getPrice() != null ? i.getPrice() : 0.0)
                                    * (i.getQuantity() != null
                                    ? i.getQuantity()
                                    : 1)
                    )
                    .sum();

            Double discountAmount = 0.0;

            if (request.getCouponCode() != null
                    && !request.getCouponCode().isBlank()) {

                CouponValidationResponse couponRes =
                        couponService.validateCoupon(
                                request.getCouponCode(),
                                total
                        );

                if (couponRes.isValid()) {

                    discountAmount =
                            couponService.calculateDiscount(
                                    couponRes,
                                    total
                            );

                    log.info(
                            "Coupon '{}' applied for customer {}: discount={}",
                            request.getCouponCode(),
                            customerId,
                            discountAmount
                    );

                } else {

                    throw new RuntimeException(
                            "Invalid coupon code: "
                                    + couponRes.getMessage()
                    );
                }
            }

            double finalTotal = Math.max(
                    0.0,
                    total - discountAmount
            );

            List<CartItemDTO> sharedItems = items.stream()
                    .map(item -> {

                        CartItemDTO d = new CartItemDTO();

                        d.setProductId(item.getProductId());
                        d.setVariantId(item.getVariantId());
                        d.setVariantName(item.getVariantName());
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
                    request.getPaymentMode(),
                    request.getCouponCode(),
                    discountAmount,
                    idempotencyKey
            );

            OrderDTO orderDTO = orderService.createOrder(event);

            String paymentMode = request.getPaymentMode();

            boolean isGatewayPayment =
                    "CARD".equalsIgnoreCase(paymentMode)
                            || "RAZORPAY".equalsIgnoreCase(paymentMode);

            if (!isGatewayPayment) {

                if (isSelective) {

                    for (CartItemDTO sItem : items) {
                        removeItem(
                                customerId,
                                sItem.getProductId(),
                                sItem.getVariantId()
                        );
                    }

                    log.info(
                            "Cleared selected {} items from cart for customer {} after {} order {}",
                            items.size(),
                            customerId,
                            paymentMode,
                            orderDTO.getOrderId()
                    );

                } else {

                    clearCart(customerId);

                    log.info(
                            "Cart cleared completely for customer {} after {} order {}",
                            customerId,
                            paymentMode,
                            orderDTO.getOrderId()
                    );
                }

            } else {

                log.info(
                        "Cart NOT cleared for customer {} — gateway payment {} awaiting confirmation for orderId={}",
                        customerId,
                        paymentMode,
                        orderDTO.getOrderId()
                );
            }

            OrderResponse orderResponse = new OrderResponse();

            orderResponse.setOrderId(orderDTO.getOrderId());
            orderResponse.setCustomerId(orderDTO.getCustomerId());
            orderResponse.setAddressId(orderDTO.getAddressId());
            orderResponse.setTotalAmount(orderDTO.getTotalAmount());
            orderResponse.setOrderStatus(orderDTO.getOrderStatus());
            orderResponse.setPaymentStatus(orderDTO.getPaymentStatus());
            orderResponse.setOrderDate(orderDTO.getOrderDate());

            // 3. Mark idempotency key COMPLETED.
            if (idempotencyRecord != null) {

                try {

                    idempotencyRecord.setStatus("COMPLETED");
                    idempotencyRecord.setOrderId(
                            orderResponse.getOrderId()
                    );

                    idempotencyRecord.setResponseBody(
                            objectMapper.writeValueAsString(orderResponse)
                    );

                    idempotencyRecord.setExpiresAt(
                            LocalDateTime.now().plusDays(1)
                    );

                    idempotencyRecord.setUpdatedAt(LocalDateTime.now());

                    checkoutIdempotencyRepository.save(idempotencyRecord);

                } catch (Exception e) {

                    log.warn(
                            "Failed to persist COMPLETED idempotency key: {}",
                            e.getMessage()
                    );
                }
            }

            return orderResponse;

        } catch (Exception ex) {

            if (idempotencyRecord != null
                    && !"COMPLETED".equalsIgnoreCase(
                    idempotencyRecord.getStatus()
            )) {

                try {

                    checkoutIdempotencyRepository
                            .deleteByCustomerIdAndIdempotencyKey(
                                    customerId,
                                    idempotencyKey
                            );

                } catch (Exception ignored) {
                }
            }

            throw ex;
        }
    }

    private String computeRequestHash(CheckoutRequest request) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            StringBuilder sb = new StringBuilder();

            sb.append(request.getCustomerId()).append("|")
                    .append(request.getAddressId()).append("|")
                    .append(request.getPaymentMode()).append("|")
                    .append(
                            request.getCouponCode() != null
                                    ? request.getCouponCode().trim()
                                    : ""
                    )
                    .append("|");

            if (request.getSelectedProductIds() != null) {

                List<Long> sorted =
                        new ArrayList<>(request.getSelectedProductIds());

                sorted.sort(Long::compareTo);

                sb.append(sorted);
            }

            byte[] hash = digest.digest(
                    sb.toString().getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder hexString = new StringBuilder();

            for (byte b : hash) {

                String hex = Integer.toHexString(0xff & b);

                if (hex.length() == 1) {
                    hexString.append('0');
                }

                hexString.append(hex);
            }

            return hexString.toString();

        } catch (Exception e) {

            return "HASH_" + request.hashCode();
        }
    }

    private OrderResponse buildOrderResponse(OrderEntity order) {

        OrderResponse res = new OrderResponse();

        res.setOrderId(order.getOrderId());
        res.setCustomerId(order.getCustomerId());
        res.setAddressId(order.getAddressId());
        res.setTotalAmount(order.getTotalAmount());

        res.setOrderStatus(
                order.getOrderStatus() != null
                        ? order.getOrderStatus().name()
                        : null
        );

        res.setPaymentStatus(
                order.getPaymentStatus() != null
                        ? order.getPaymentStatus().name()
                        : null
        );

        res.setOrderDate(order.getOrderDate());

        return res;
    }

    private void validateQuantity(Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new RuntimeException(
                    "Quantity must be greater than zero"
            );
        }
    }

    private void validatePrice(Double price) {

        if (price == null || price < 0) {
            throw new RuntimeException(
                    "Price must be zero or greater"
            );
        }
    }

    public CouponValidationResponse validateCoupon(
            String code,
            Double cartTotal) {

        return couponService.validateCoupon(code, cartTotal);
    }
}
