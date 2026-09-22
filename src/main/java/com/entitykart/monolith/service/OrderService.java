package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.BuyNowRequest;
import com.entitykart.monolith.dto.CartItemDTO;
import com.entitykart.monolith.dto.CouponValidationResponse;
import com.entitykart.monolith.dto.OrderDTO;
import com.entitykart.monolith.dto.OrderResponse;
import com.entitykart.monolith.dto.UserDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.event.OrderPlacedEvent;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.event.CartCheckoutEvent;
import com.entitykart.monolith.mapper.OrderMapper;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.repository.ProductRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final UserService userService;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final CouponService couponService;
    private final com.entitykart.monolith.repository.AddressRepository addressRepository;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.entitykart.monolith.repository.PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public OrderDTO getOrder(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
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
        log.info("Creating order synchronously for customer: {} with paymentMode: {}", event.getCustomerId(), event.getPaymentMode());

        if (event.getItems() == null || event.getItems().isEmpty()) {
            throw new RuntimeException("Cannot place order with empty items");
        }

        // 1. Atomic race-safe stock validation and authoritative DB price lookup
        double calculatedSubtotal = 0.0;
        java.util.Map<Long, ProductEntity> productMap = new java.util.HashMap<>();

        for (com.entitykart.monolith.dto.CartItemDTO item : event.getItems()) {
            int updated = productRepository.deductStockIfAvailable(item.getProductId(), item.getQuantity());
            if (updated == 0) {
                ProductEntity p = productRepository.findById(item.getProductId()).orElse(null);
                String pName = p != null ? p.getProductName() : ("ID " + item.getProductId());
                int avail = (p != null && p.getStockQuantity() != null) ? p.getStockQuantity() : 0;
                throw new RuntimeException("Insufficient stock for product '" + pName + "'. Requested: " + item.getQuantity() + ", Available: " + avail);
            }
            ProductEntity product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + item.getProductId()));
            productMap.put(item.getProductId(), product);

            double authoritativePrice = product.getPrice() != null ? product.getPrice().doubleValue() : 0.0;
            calculatedSubtotal += authoritativePrice * item.getQuantity();
        }

        // 2. Canonical server-side discount validation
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

        boolean isCod = "COD".equalsIgnoreCase(event.getPaymentMode()) || "CASH_ON_DELIVERY".equalsIgnoreCase(event.getPaymentMode());
        if (isCod) {
            order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
            order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        } else {
            // Online payments (CARD, RAZORPAY, UPI, NETBANKING, WALLET) require gateway capture/verification
            order.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);
            order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        }

        order.setOrderDate(LocalDateTime.now());
        OrderEntity savedOrder = orderRepository.save(order);

        List<OrderItemEntity> orderItems = event.getItems().stream().map(item -> {
            OrderItemEntity orderItem = new OrderItemEntity();
            orderItem.setOrderId(savedOrder.getOrderId());
            orderItem.setProductId(item.getProductId());
            orderItem.setQuantity(item.getQuantity());
            ProductEntity prod = productMap.get(item.getProductId());
            double authoritativePrice = (prod != null && prod.getPrice() != null)
                    ? prod.getPrice().doubleValue()
                    : (item.getPrice() != null ? item.getPrice() : 0.0);
            orderItem.setPrice(authoritativePrice);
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

        if (userInfo == null || userInfo.getEmail() == null || userInfo.getEmail().isBlank()) {
            log.error("No valid email resolved for customerId={} — NOT publishing order-events for orderId={}",
                    event.getCustomerId(), savedOrder.getOrderId());
        } else {
            String deliveryAddressStr = null;
            if (savedOrder.getAddressId() != null && addressRepository != null) {
                try {
                    var addrOpt = addressRepository.findById(savedOrder.getAddressId());
                    if (addrOpt.isPresent()) {
                        var a = addrOpt.get();
                        deliveryAddressStr = (a.getFullName() != null && !a.getFullName().isBlank() ? a.getFullName() : (userInfo.getName() != null ? userInfo.getName() : "Customer"))
                                + ", " + a.getStreetAddress() + ", " + a.getCity() + ", " + a.getState() + " - " + a.getZipCode();
                    }
                } catch (Exception e) {
                    log.warn("Could not resolve addressId={}: {}", savedOrder.getAddressId(), e.getMessage());
                }
            }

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
                log.info("Order placed event published via ApplicationEventPublisher for orderId={} to email={}", savedOrder.getOrderId(), userInfo.getEmail());
            } catch (Exception e) {
                log.error("Failed to publish order-events for orderId={}: {}", savedOrder.getOrderId(), e.getMessage());
            }
        }

        return orderMapper.toDTO(savedOrder, orderItems);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateOrderStatus(Long orderId, String status) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (isPaymentStatus(status)) {
            OrderEntity.PaymentStatus paymentStatus = OrderEntity.PaymentStatus.valueOf(status.toUpperCase());
            order.setPaymentStatus(paymentStatus);
            if (paymentStatus == OrderEntity.PaymentStatus.PAID
                    && order.getOrderStatus() == OrderEntity.OrderStatus.PENDING_PAYMENT) {
                order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
            }
        } else {
            try {
                OrderEntity.OrderStatus newStatus = OrderEntity.OrderStatus.valueOf(status.toUpperCase());
                OrderEntity.OrderStatus oldStatus = order.getOrderStatus();

                // If transitioning to CANCELLED and was not already cancelled, restore stock atomically
                if (newStatus == OrderEntity.OrderStatus.CANCELLED && oldStatus != OrderEntity.OrderStatus.CANCELLED) {
                    List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
                    for (OrderItemEntity item : items) {
                        productRepository.restoreStock(item.getProductId(), item.getQuantity());
                    }
                    log.info("Restored stock for {} items after order #{} status updated to CANCELLED", items.size(), orderId);
                }

                order.setOrderStatus(newStatus);
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid order status: " + status);
            }
        }

        orderRepository.save(order);
        publishOrderStatusEvent(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updatePaymentStatus(Long orderId, String paymentStatus) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        OrderEntity.PaymentStatus ps = OrderEntity.PaymentStatus.valueOf(paymentStatus.toUpperCase());
        order.setPaymentStatus(ps);
        if (ps == OrderEntity.PaymentStatus.PAID
                && order.getOrderStatus() == OrderEntity.OrderStatus.PENDING_PAYMENT) {
            order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
        }
        orderRepository.save(order);
        publishOrderStatusEvent(order);
    }

    private void publishOrderStatusEvent(OrderEntity order) {
        UserDTO userInfo = null;
        try {
            userInfo = userService.getUserById(order.getCustomerId());
        } catch (Exception e) {
            log.error("Could not fetch customerId={} from UserService — status-change email will be SKIPPED: {}",
                    order.getCustomerId(), e.getMessage());
        }

        if (userInfo == null || userInfo.getEmail() == null || userInfo.getEmail().isBlank()) {
            log.error("No valid email resolved for customerId={} — NOT publishing order-events for orderId={}",
                    order.getCustomerId(), order.getOrderId());
            return;
        }

        String deliveryAddressStr = null;
        if (order.getAddressId() != null && addressRepository != null) {
            try {
                var addrOpt = addressRepository.findById(order.getAddressId());
                if (addrOpt.isPresent()) {
                    var a = addrOpt.get();
                    deliveryAddressStr = (a.getFullName() != null && !a.getFullName().isBlank() ? a.getFullName() : (userInfo.getName() != null ? userInfo.getName() : "Customer"))
                            + ", " + a.getStreetAddress() + ", " + a.getCity() + ", " + a.getState() + " - " + a.getZipCode();
                }
            } catch (Exception e) {
                log.warn("Could not resolve addressId={}: {}", order.getAddressId(), e.getMessage());
            }
        }

        List<com.entitykart.monolith.dto.CartItemDTO> itemDTOs = null;
        try {
            List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
            if (items != null && !items.isEmpty()) {
                itemDTOs = items.stream().map(i -> {
                    com.entitykart.monolith.dto.CartItemDTO dto = new com.entitykart.monolith.dto.CartItemDTO();
                    dto.setProductId(i.getProductId());
                    dto.setQuantity(i.getQuantity());
                    dto.setPrice(i.getPrice());
                    return dto;
                }).collect(Collectors.toList());
            }
        } catch (Exception e) {
            log.warn("Could not fetch items for orderId={}: {}", order.getOrderId(), e.getMessage());
        }

        String resolvedPaymentMode = null;
        if (paymentRepository != null) {
            try {
                var payOpt = paymentRepository.findByOrderId(order.getOrderId());
                if (payOpt.isPresent() && payOpt.get().getPaymentMode() != null) {
                    resolvedPaymentMode = payOpt.get().getPaymentMode().name();
                }
            } catch (Exception ignored) {}
        }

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
        // Fetch all orders of customer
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

        if (order.getOrderStatus() == OrderEntity.OrderStatus.DELIVERED) {
            throw new RuntimeException("Delivered orders cannot be cancelled. Please request a return instead.");
        }

        // Restore stock atomically
        List<OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
        for (OrderItemEntity item : items) {
            productRepository.restoreStock(item.getProductId(), item.getQuantity());
        }

        order.setOrderStatus(OrderEntity.OrderStatus.CANCELLED);
        OrderEntity savedOrder = orderRepository.save(order);
        publishOrderStatusEvent(savedOrder);

        return orderMapper.toDTO(savedOrder, items);
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse buyNow(BuyNowRequest request) {
        if (request.getProductId() == null) {
            throw new RuntimeException("Product ID is required for direct purchase");
        }
        int qty = (request.getQuantity() != null && request.getQuantity() > 0) ? request.getQuantity() : 1;

        ProductEntity product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + request.getProductId()));

        int available = product.getStockQuantity() != null ? product.getStockQuantity() : 0;
        if (available < qty) {
            throw new RuntimeException("Insufficient stock for product '" + product.getProductName() +
                    "'. Requested: " + qty + ", Available: " + available);
        }

        double itemPrice = product.getPrice() != null ? product.getPrice().doubleValue() : 0.0;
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
        singleItem.setQuantity(qty);
        singleItem.setPrice(itemPrice);

        CartCheckoutEvent event = new CartCheckoutEvent(
                request.getCustomerId(),
                request.getAddressId(),
                List.of(singleItem),
                finalTotal,
                request.getPaymentMode()
        );

        OrderDTO orderDTO = createOrder(event);
        log.info("Direct buy completed for customer {} product {} -> orderId: {} (User cart untouched)",
                request.getCustomerId(), request.getProductId(), orderDTO.getOrderId());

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
}
