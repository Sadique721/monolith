package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.request.BuyNowRequest;
import com.entitykart.monolith.dto.response.CartItemDTO;
import com.entitykart.monolith.dto.response.CouponValidationResponse;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.PaymentRefundTaskEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.ProductVariantEntity;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.event.OrderPlacedEvent;
import com.entitykart.monolith.exception.InsufficientStockException;
import com.entitykart.monolith.mapper.OrderMapper;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.PaymentRefundTaskRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.ProductVariantRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final UserService userService;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final CouponService couponService;
    private final AddressRepository addressRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentRefundTaskRepository paymentRefundTaskRepository;

    @Transactional(readOnly = true)
    public OrderDTO getOrder(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + orderId));
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
        return orderMapper.toDTO(order, items);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrdersByCustomer(Long customerId, Pageable pageable, boolean isAdmin) {
        Page<OrderEntity> ordersPage;
        if (isAdmin) {
            ordersPage = orderRepository.findByCustomerIdOrderByOrderDateDesc(customerId, pageable);
        } else {
            ordersPage = orderRepository.findByCustomerIdAndOrderStatusNotOrderByOrderDateDesc(
                    customerId, OrderEntity.OrderStatus.PENDING_PAYMENT, pageable);
        }
        return ordersPage.map(order -> {
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
            return orderMapper.toDTO(order, items);
        });
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getOrdersByCustomer(Long customerId, Pageable pageable) {
        return getOrdersByCustomer(customerId, pageable, false);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getAllOrders(Pageable pageable) {
        return orderRepository.findAllByOrderByOrderDateDesc(pageable)
                .map(order -> {
                    List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
                    return orderMapper.toDTO(order, items);
                });
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderDTO createOrder(CartCheckoutEvent event) {
        log.info("Creating order synchronously for customer: {} with paymentMode: {}, idempotencyKey: {}",
                event.getCustomerId(), event.getPaymentMode(), event.getIdempotencyKey());

        if (event.getItems() == null || event.getItems().isEmpty()) {
            throw new RuntimeException("Cannot place order with empty items");
        }

        // Sort items by canonical global lock hierarchy to eliminate circular-wait deadlocks:
        // Priority 1: VARIANT by variantId ASC
        // Priority 2: PRODUCT by productId ASC
        List<CartItemDTO> sortedItems = new ArrayList<>(event.getItems());
        sortedItems.sort(Comparator.comparing(item -> {
            if (item.getVariantId() != null) {
                return "1_VARIANT_" + String.format("%019d", item.getVariantId());
            } else {
                return "2_PRODUCT_" + String.format("%019d", item.getProductId());
            }
        }));

        double calculatedSubtotal = 0.0;
        Map<Long, ProductEntity> productMap = new HashMap<>();
        Map<Long, ProductVariantEntity> variantMap = new HashMap<>();

        for (CartItemDTO item : sortedItems) {
            ProductEntity product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + item.getProductId()));
            productMap.put(item.getProductId(), product);

            double authoritativePrice;

            if (item.getVariantId() != null) {
                ProductVariantEntity variant = productVariantRepository.findById(item.getVariantId())
                        .orElseThrow(() -> new RuntimeException("Product variant not found: " + item.getVariantId()));
                if (!variant.getProductId().equals(item.getProductId())) {
                    throw new RuntimeException("Variant " + item.getVariantId() + " does not belong to product " + item.getProductId());
                }
                variantMap.put(item.getVariantId(), variant);

                // Atomic conditional variant stock deduction
                int varUpdated = productVariantRepository.deductStockIfAvailable(item.getVariantId(), item.getQuantity());
                if (varUpdated == 0) {
                    throw new InsufficientStockException("Insufficient stock for variant '" + variant.getVariantName() +
                            "'. Requested: " + item.getQuantity() + ", Available: " + variant.getStockQuantity());
                }

                // Atomic parent product stock deduction to keep aggregate catalog in sync
                int parentUpdated = productRepository.deductStockIfAvailable(item.getProductId(), item.getQuantity());
                if (parentUpdated == 0) {
                    productVariantRepository.restoreStock(item.getVariantId(), item.getQuantity());
                    throw new InsufficientStockException("Insufficient aggregate stock for product '" + product.getProductName() + "'");
                }

                authoritativePrice = variant.getPrice() != null ? variant.getPrice().doubleValue()
                        : (product.getPrice() != null ? product.getPrice().doubleValue() : 0.0);
            } else {
                // Atomic non-variant product stock deduction
                int updated = productRepository.deductStockIfAvailable(item.getProductId(), item.getQuantity());
                if (updated == 0) {
                    int avail = product.getStockQuantity() != null ? product.getStockQuantity() : 0;
                    throw new InsufficientStockException("Insufficient stock for product '" + product.getProductName() +
                            "'. Requested: " + item.getQuantity() + ", Available: " + avail);
                }
                authoritativePrice = product.getPrice() != null ? product.getPrice().doubleValue() : 0.0;
            }

            calculatedSubtotal += authoritativePrice * item.getQuantity();
        }

        double discountAmount = 0.0;
        if (event.getCouponCode() != null && !event.getCouponCode().isBlank()) {
            CouponValidationResponse couponRes = couponService.validateCoupon(event.getCouponCode(), calculatedSubtotal);
            if (couponRes.isValid()) {
                discountAmount = couponService.calculateDiscount(couponRes, calculatedSubtotal);
                log.info("Coupon '{}' applied for customer {}: discount={}", event.getCouponCode(), event.getCustomerId(), discountAmount);
            }
        }
        double authoritativeTotalAmount = Math.max(0.0, calculatedSubtotal - discountAmount);

        OrderEntity order = new OrderEntity();
        order.setCustomerId(event.getCustomerId());
        order.setAddressId(event.getAddressId());
        order.setTotalAmount(authoritativeTotalAmount);
        order.setIdempotencyKey(event.getIdempotencyKey());

        boolean isCod = "COD".equalsIgnoreCase(event.getPaymentMode()) || "CASH_ON_DELIVERY".equalsIgnoreCase(event.getPaymentMode());
        if (isCod) {
            order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
            order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        } else {
            order.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);
            order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        }

        order.setOrderDate(LocalDateTime.now());
        OrderEntity savedOrder = orderRepository.save(order);

        List<OrderItemEntity> orderItems = sortedItems.stream().map(item -> {
            OrderItemEntity orderItem = new OrderItemEntity();
            orderItem.setOrderId(savedOrder.getOrderId());
            orderItem.setProductId(item.getProductId());
            orderItem.setVariantId(item.getVariantId());
            orderItem.setQuantity(item.getQuantity());

            ProductEntity prod = productMap.get(item.getProductId());
            if (item.getVariantId() != null) {
                ProductVariantEntity var = variantMap.get(item.getVariantId());
                orderItem.setVariantName(var != null ? var.getVariantName() : item.getVariantName());
                orderItem.setSku(var != null ? var.getSku() : (prod != null ? prod.getSku() : null));
                double authoritativePrice = (var != null && var.getPrice() != null)
                        ? var.getPrice().doubleValue()
                        : (item.getPrice() != null ? item.getPrice() : 0.0);
                orderItem.setPrice(authoritativePrice);
            } else {
                orderItem.setSku(prod != null ? prod.getSku() : null);
                double authoritativePrice = (prod != null && prod.getPrice() != null)
                        ? prod.getPrice().doubleValue()
                        : (item.getPrice() != null ? item.getPrice() : 0.0);
                orderItem.setPrice(authoritativePrice);
            }
            return orderItem;
        }).collect(Collectors.toList());

        orderItemRepository.saveAll(orderItems);

        UserDTO userInfo = null;
        try {
            userInfo = userService.getUserById(event.getCustomerId());
        } catch (Exception e) {
            log.error("Could not fetch customerId={} from UserService — order-placed email will be SKIPPED: {}",
                    event.getCustomerId(), e.getMessage());
        }

        if (userInfo != null && userInfo.getEmail() != null && !userInfo.getEmail().isBlank()) {
            String deliveryAddressStr = resolveDeliveryAddress(savedOrder.getAddressId(), userInfo);
            OrderPlacedEvent placedEvent = new OrderPlacedEvent(
                    savedOrder.getOrderId(),
                    savedOrder.getCustomerId(),
                    savedOrder.getTotalAmount(),
                    LocalDateTime.now(),
                    userInfo.getEmail(),
                    userInfo.getName() != null ? userInfo.getName() : "Customer",
                    savedOrder.getOrderStatus().name(),
                    event.getPaymentMode(),
                    savedOrder.getPaymentStatus() != null ? savedOrder.getPaymentStatus().name() : "UNPAID",
                    null,
                    savedOrder.getAddressId(),
                    deliveryAddressStr,
                    event.getItems()
            );

            try {
                eventPublisher.publishEvent(placedEvent);
                log.info("Order placed event published for orderId={} to email={}", savedOrder.getOrderId(), userInfo.getEmail());
            } catch (Exception e) {
                log.error("Failed to publish order-events for orderId={}: {}", savedOrder.getOrderId(), e.getMessage());
            }
        }

        return orderMapper.toDTO(savedOrder, orderItems);
    }

    public static boolean isValidOrderTransition(OrderEntity.OrderStatus from, OrderEntity.OrderStatus to) {
        if (from == to) return true;
        if (from == null || to == null) return false;

        return switch (from) {
            case PENDING_PAYMENT -> to == OrderEntity.OrderStatus.PLACED
                    || to == OrderEntity.OrderStatus.CONFIRMED
                    || to == OrderEntity.OrderStatus.CANCELLED;
            case PENDING -> to == OrderEntity.OrderStatus.PLACED
                    || to == OrderEntity.OrderStatus.CONFIRMED
                    || to == OrderEntity.OrderStatus.CANCELLED;
            case PLACED -> to == OrderEntity.OrderStatus.CONFIRMED
                    || to == OrderEntity.OrderStatus.PROCESSING
                    || to == OrderEntity.OrderStatus.CANCELLED;
            case CONFIRMED -> to == OrderEntity.OrderStatus.PROCESSING
                    || to == OrderEntity.OrderStatus.SHIPPED
                    || to == OrderEntity.OrderStatus.CANCEL_REQUESTED
                    || to == OrderEntity.OrderStatus.CANCELLED;
            case PROCESSING -> to == OrderEntity.OrderStatus.SHIPPED
                    || to == OrderEntity.OrderStatus.CANCEL_REQUESTED
                    || to == OrderEntity.OrderStatus.CANCELLED;
            case CANCEL_REQUESTED -> to == OrderEntity.OrderStatus.CANCELLED
                    || to == OrderEntity.OrderStatus.PROCESSING;
            case SHIPPED -> to == OrderEntity.OrderStatus.DELIVERED
                    || to == OrderEntity.OrderStatus.CANCEL_REQUESTED;
            case DELIVERED -> to == OrderEntity.OrderStatus.RETURNED;
            case CANCELLED, RETURNED -> false;
        };
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateOrderStatus(Long orderId, String status) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + orderId));

        if (isPaymentStatus(status)) {
            updatePaymentStatus(orderId, status);
            return;
        }

        OrderEntity.OrderStatus newStatus;
        try {
            newStatus = OrderEntity.OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid order status: " + status);
        }

        OrderEntity.OrderStatus oldStatus = order.getOrderStatus();
        if (oldStatus == newStatus) {
            log.info("Idempotent order status update: order #{} already in status {}", orderId, newStatus);
            return;
        }

        if (!isValidOrderTransition(oldStatus, newStatus)) {
            throw new IllegalStateException("Invalid order status transition from " + oldStatus + " to " + newStatus);
        }

        if (newStatus == OrderEntity.OrderStatus.CANCELLED && oldStatus != OrderEntity.OrderStatus.CANCELLED) {
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
            restoreInventoryInCanonicalOrder(items);
            log.info("Restored stock for {} items after order #{} status updated to CANCELLED", items.size(), orderId);
        }

        order.setOrderStatus(newStatus);
        orderRepository.save(order);
        publishOrderStatusEvent(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePaymentStatus(Long orderId, String paymentStatus) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        OrderEntity.PaymentStatus ps;
        try {
            ps = OrderEntity.PaymentStatus.valueOf(paymentStatus.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid payment status: " + paymentStatus);
        }

        OrderEntity.PaymentStatus currentPs = order.getPaymentStatus();
        if (currentPs == OrderEntity.PaymentStatus.PAID && (ps == OrderEntity.PaymentStatus.FAILED || ps == OrderEntity.PaymentStatus.UNPAID)) {
            log.warn("PROTECTED: Attempted to overwrite PAID paymentStatus to {} for orderId={}. Ignoring.", ps, orderId);
            return;
        }
        if (currentPs == ps) {
            log.info("Idempotent updatePaymentStatus: orderId={} already in status {}.", orderId, ps);
            return;
        }

        if (currentPs == OrderEntity.PaymentStatus.UNPAID && ps == OrderEntity.PaymentStatus.REFUNDED) {
            throw new IllegalStateException("Cannot transition payment to REFUNDED from UNPAID without payment record");
        }
        if (currentPs == OrderEntity.PaymentStatus.REFUNDED && ps != OrderEntity.PaymentStatus.REFUNDED) {
            throw new IllegalStateException("Cannot transition out of terminal payment state REFUNDED");
        }

        order.setPaymentStatus(ps);
        if (ps == OrderEntity.PaymentStatus.PAID
                && order.getOrderStatus() == OrderEntity.OrderStatus.PENDING_PAYMENT) {
            order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
        }
        orderRepository.save(order);
        publishOrderStatusEvent(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderDTO cancelOrder(Long orderId, Long customerId, boolean isAdmin) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        if (!isAdmin && (customerId == null || !order.getCustomerId().equals(customerId))) {
            throw new RuntimeException("Unauthorized: You do not own this order");
        }

        if (order.getOrderStatus() == OrderEntity.OrderStatus.CANCELLED) {
            throw new RuntimeException("Order is already cancelled");
        }

        if (order.getOrderStatus() == OrderEntity.OrderStatus.DELIVERED || order.getOrderStatus() == OrderEntity.OrderStatus.SHIPPED) {
            throw new RuntimeException("Delivered or Shipped orders cannot be cancelled directly. Please request a return instead.");
        }

        // Warehouse boundary: If order is actively in PROCESSING at fulfillment center,
        // it cannot immediately restore inventory until warehouse physical un-pick confirmation.
        if (order.getOrderStatus() == OrderEntity.OrderStatus.PROCESSING) {
            order.setOrderStatus(OrderEntity.OrderStatus.CANCEL_REQUESTED);
            OrderEntity saved = orderRepository.save(order);
            log.info("Order #{} is in PROCESSING: transitioned to CANCEL_REQUESTED awaiting warehouse un-pick", orderId);
            publishOrderStatusEvent(saved);
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
            return orderMapper.toDTO(saved, items);
        }

        // Atomic CAS transition to CANCELLED for cancellable states
        List<OrderEntity.OrderStatus> allowedStates = List.of(
                OrderEntity.OrderStatus.PENDING_PAYMENT,
                OrderEntity.OrderStatus.PENDING,
                OrderEntity.OrderStatus.PLACED,
                OrderEntity.OrderStatus.CONFIRMED
        );

        int updated = orderRepository.updateOrderStatusIfIn(orderId, OrderEntity.OrderStatus.CANCELLED, allowedStates, LocalDateTime.now());
        if (updated == 0) {
            throw new RuntimeException("Order status was concurrently modified. Could not cancel order #" + orderId);
        }

        // Restore stock in deterministic canonical lock order
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        restoreInventoryInCanonicalOrder(items);

        // If prepaid, enroll durable refund outbox task and set order status to REFUND_PENDING
        if (order.getPaymentStatus() == OrderEntity.PaymentStatus.PAID) {
            enrollRefundOutboxTask(order, "CUSTOMER_CANCELLATION");
            orderRepository.updatePaymentStatus(orderId, OrderEntity.PaymentStatus.REFUND_PENDING, LocalDateTime.now());
            order.setPaymentStatus(OrderEntity.PaymentStatus.REFUND_PENDING);
        }

        order.setOrderStatus(OrderEntity.OrderStatus.CANCELLED);
        publishOrderStatusEvent(order);
        return orderMapper.toDTO(order, items);
    }

    /**
     * Warehouse supervisor un-pick confirmation: completes cancellation of orders that were in PROCESSING.
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderDTO confirmWarehouseUnpick(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        int updated = orderRepository.updateOrderStatusIfIn(
                orderId,
                OrderEntity.OrderStatus.CANCELLED,
                List.of(OrderEntity.OrderStatus.CANCEL_REQUESTED),
                LocalDateTime.now()
        );

        if (updated == 0) {
            throw new RuntimeException("Order #" + orderId + " is not in CANCEL_REQUESTED state");
        }

        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        restoreInventoryInCanonicalOrder(items);

        if (order.getPaymentStatus() == OrderEntity.PaymentStatus.PAID) {
            enrollRefundOutboxTask(order, "WAREHOUSE_UNPICK_CONFIRMED");
            orderRepository.updatePaymentStatus(orderId, OrderEntity.PaymentStatus.REFUND_PENDING, LocalDateTime.now());
            order.setPaymentStatus(OrderEntity.PaymentStatus.REFUND_PENDING);
        }

        order.setOrderStatus(OrderEntity.OrderStatus.CANCELLED);
        log.info("Warehouse un-pick confirmed for order #{}: stock restored and cancellation finalized", orderId);
        publishOrderStatusEvent(order);
        return orderMapper.toDTO(order, items);
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse buyNow(BuyNowRequest request) {
        if (request.getProductId() == null) {
            throw new RuntimeException("Product ID is required for direct purchase");
        }
        int qty = (request.getQuantity() != null && request.getQuantity() > 0) ? request.getQuantity() : 1;

        ProductEntity product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + request.getProductId()));

        double itemPrice;
        String variantName = null;

        if (request.getVariantId() != null) {
            ProductVariantEntity variant = productVariantRepository.findById(request.getVariantId())
                    .orElseThrow(() -> new RuntimeException("Product variant not found: " + request.getVariantId()));
            if (!variant.getProductId().equals(request.getProductId())) {
                throw new RuntimeException("Variant " + request.getVariantId() + " does not belong to product " + request.getProductId());
            }
            if (variant.getStockQuantity() != null && variant.getStockQuantity() < qty) {
                throw new InsufficientStockException("Insufficient stock for variant '" + variant.getVariantName() + "'. Available: " + variant.getStockQuantity());
            }
            itemPrice = variant.getPrice() != null ? variant.getPrice().doubleValue() : (product.getPrice() != null ? product.getPrice().doubleValue() : 0.0);
            variantName = variant.getVariantName();
        } else {
            int available = product.getStockQuantity() != null ? product.getStockQuantity() : 0;
            if (available < qty) {
                throw new InsufficientStockException("Insufficient stock for product '" + product.getProductName() + "'. Available: " + available);
            }
            itemPrice = product.getPrice() != null ? product.getPrice().doubleValue() : 0.0;
        }

        double total = itemPrice * qty;
        double discountAmount = 0.0;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            CouponValidationResponse couponRes = couponService.validateCoupon(request.getCouponCode(), total);
            if (couponRes.isValid()) {
                discountAmount = couponService.calculateDiscount(couponRes, total);
                log.info("Coupon '{}' applied for direct buy customer {}: discount={}",
                        request.getCouponCode(), request.getCustomerId(), discountAmount);
            } else {
                throw new RuntimeException("Invalid coupon code: " + couponRes.getMessage());
            }
        }
        double finalTotal = Math.max(0.0, total - discountAmount);

        CartItemDTO singleItem = new CartItemDTO();
        singleItem.setProductId(product.getProductId());
        singleItem.setVariantId(request.getVariantId());
        singleItem.setVariantName(variantName);
        singleItem.setQuantity(qty);
        singleItem.setPrice(itemPrice);

        CartCheckoutEvent event = new CartCheckoutEvent(
                request.getCustomerId(),
                request.getAddressId(),
                List.of(singleItem),
                finalTotal,
                request.getPaymentMode(),
                request.getCouponCode(),
                discountAmount,
                null
        );

        OrderDTO orderDTO = createOrder(event);
        log.info("Direct buy completed for customer {} product {} variant {} -> orderId: {}",
                request.getCustomerId(), request.getProductId(), request.getVariantId(), orderDTO.getOrderId());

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

    /**
     * Real-time Enterprise Inventory Protection:
     * Scans for orders stuck in PENDING_PAYMENT older than 15 minutes,
     * uses atomic CAS to cancel, and restores inventory in canonical sorted order.
     */
    @Scheduled(fixedDelay = 60000)
    @Transactional(rollbackFor = Exception.class)
    public void releaseAbandonedPendingOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(15);
        List<OrderEntity> abandoned = orderRepository.findByOrderStatusAndOrderDateBefore(
                OrderEntity.OrderStatus.PENDING_PAYMENT, cutoff);

        if (abandoned == null || abandoned.isEmpty()) {
            return;
        }

        log.info("⏰ Stock Reconciler: Found {} abandoned PENDING_PAYMENT orders older than 15 minutes. Reclaiming inventory...", abandoned.size());

        for (OrderEntity order : abandoned) {
            int updated = orderRepository.updateOrderStatusIfIn(
                    order.getOrderId(),
                    OrderEntity.OrderStatus.CANCELLED,
                    List.of(OrderEntity.OrderStatus.PENDING_PAYMENT),
                    LocalDateTime.now()
            );

            if (updated == 1) {
                List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
                restoreInventoryInCanonicalOrder(items);
                log.info("✅ Reclaimed stock for abandoned order #{}. Status changed to CANCELLED.", order.getOrderId());
            }
        }
    }

    private void restoreInventoryInCanonicalOrder(List<OrderItemEntity> items) {
        if (items == null || items.isEmpty()) return;

        List<OrderItemEntity> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(item -> {
            if (item.getVariantId() != null) {
                return "1_VARIANT_" + String.format("%019d", item.getVariantId());
            } else {
                return "2_PRODUCT_" + String.format("%019d", item.getProductId());
            }
        }));

        for (OrderItemEntity item : sorted) {
            if (item.getVariantId() != null) {
                productVariantRepository.restoreStock(item.getVariantId(), item.getQuantity());
            }
            productRepository.restoreStock(item.getProductId(), item.getQuantity());
        }
    }

    public void enrollRefundOutboxTask(OrderEntity order, String reason) {
        Optional<PaymentEntity> paymentOpt = paymentRepository.findByOrderId(order.getOrderId());
        Long paymentId = paymentOpt.map(PaymentEntity::getPaymentId).orElse(null);
        String gatewayPaymentId = paymentOpt.map(PaymentEntity::getGatewayTransactionId).orElse("OFFLINE_" + order.getOrderId());

        String idempotencyKey = "REFUND_ORD_" + order.getOrderId() + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        PaymentRefundTaskEntity task = PaymentRefundTaskEntity.builder()
                .orderId(order.getOrderId())
                .paymentId(paymentId)
                .gatewayPaymentId(gatewayPaymentId)
                .amount(BigDecimal.valueOf(order.getTotalAmount()))
                .reason(reason)
                .status("PENDING")
                .retryCount(0)
                .maxRetries(5)
                .nextRetryAt(LocalDateTime.now())
                .idempotencyKey(idempotencyKey)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        paymentRefundTaskRepository.save(task);
        log.info("Enrolled refund task for order #{} amount {} reason '{}'", order.getOrderId(), order.getTotalAmount(), reason);
    }

    private void publishOrderStatusEvent(OrderEntity order) {
        UserDTO userInfo = null;
        try {
            userInfo = userService.getUserById(order.getCustomerId());
        } catch (Exception e) {
            log.error("Could not fetch customerId={} from UserService: {}", order.getCustomerId(), e.getMessage());
        }

        if (userInfo == null || userInfo.getEmail() == null || userInfo.getEmail().isBlank()) {
            return;
        }

        String deliveryAddressStr = resolveDeliveryAddress(order.getAddressId(), userInfo);
        List<CartItemDTO> itemDTOs = null;
        try {
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
            if (items != null && !items.isEmpty()) {
                itemDTOs = items.stream().map(i -> {
                    CartItemDTO dto = new CartItemDTO();
                    dto.setProductId(i.getProductId());
                    dto.setVariantId(i.getVariantId());
                    dto.setVariantName(i.getVariantName());
                    dto.setQuantity(i.getQuantity());
                    dto.setPrice(i.getPrice());
                    return dto;
                }).collect(Collectors.toList());
            }
        } catch (Exception ignored) {}

        String resolvedPaymentMode = null;
        try {
            var payOpt = paymentRepository.findByOrderId(order.getOrderId());
            if (payOpt.isPresent() && payOpt.get().getPaymentMode() != null) {
                resolvedPaymentMode = payOpt.get().getPaymentMode().name();
            }
        } catch (Exception ignored) {}

        OrderPlacedEvent event = new OrderPlacedEvent(
                order.getOrderId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                LocalDateTime.now(),
                userInfo.getEmail(),
                userInfo.getName() != null ? userInfo.getName() : "Customer",
                order.getOrderStatus().name(),
                resolvedPaymentMode,
                order.getPaymentStatus() != null ? order.getPaymentStatus().name() : null,
                null,
                order.getAddressId(),
                deliveryAddressStr,
                itemDTOs
        );

        try {
            eventPublisher.publishEvent(event);
            log.info("Published order status event: orderId={}, status={}, email={}",
                    order.getOrderId(), order.getOrderStatus(), userInfo.getEmail());
        } catch (Exception e) {
            log.error("Failed to publish order status event for orderId={}: {}", order.getOrderId(), e.getMessage());
        }
    }

    private String resolveDeliveryAddress(Long addressId, UserDTO userInfo) {
        if (addressId != null && addressRepository != null) {
            try {
                var addrOpt = addressRepository.findById(addressId);
                if (addrOpt.isPresent()) {
                    var a = addrOpt.get();
                    return (a.getFullName() != null && !a.getFullName().isBlank() ? a.getFullName() : (userInfo.getName() != null ? userInfo.getName() : "Customer"))
                            + ", " + a.getStreetAddress() + ", " + a.getCity() + ", " + a.getState() + " - " + a.getZipCode();
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private boolean isPaymentStatus(String status) {
        try {
            OrderEntity.PaymentStatus.valueOf(status.toUpperCase());
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    @Transactional(readOnly = true)
    public boolean hasCustomerPurchasedProduct(Long customerId, Long productId) {
        List<OrderEntity> orders = orderRepository.findByCustomerIdOrderByOrderDateDesc(customerId, Pageable.unpaged()).getContent();
        for (OrderEntity order : orders) {
            if (order.getOrderStatus() == OrderEntity.OrderStatus.DELIVERED) {
                List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
                for (OrderItemEntity item : items) {
                    if (item.getProductId().equals(productId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
