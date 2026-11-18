package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.*;
import com.entitykart.monolith.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Seeds realistic relational user activity across all user-related tables:
 * - Orders & Order Items
 * - Payments
 * - Cart Items
 * - Wishlist Items
 * - Product Reviews
 * - User Notifications
 * - Order Returns
 */
@Component
@Profile("!prod")
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class UserActivityDemoSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final CartRepository cartRepository;
    private final WishlistRepository wishlistRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final ReturnRepository returnRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        Optional<UserEntity> user1Opt = userRepository.findByEmail("mdsadiqueamin721786@gmail.com");
        Optional<UserEntity> user2Opt = userRepository.findByEmail("230223131018@gecpatan.ac.in");
        Optional<UserEntity> adminOpt = userRepository.findByEmail("entitykart@gmail.com");

        if (user1Opt.isEmpty() || user2Opt.isEmpty()) {
            log.warn("UserActivityDemoSeeder skipped: Customer accounts not yet seeded.");
            return;
        }

        UserEntity user1 = user1Opt.get();
        UserEntity user2 = user2Opt.get();

        List<AddressEntity> addrs1 = addressRepository.findByUserId(user1.getId());
        List<AddressEntity> addrs2 = addressRepository.findByUserId(user2.getId());

        Long addr1Id = addrs1.isEmpty() ? 1L : addrs1.get(0).getId();
        Long addr1AltId = addrs1.size() > 1 ? addrs1.get(1).getId() : addr1Id;
        Long addr2Id = addrs2.isEmpty() ? 1L : addrs2.get(0).getId();

        // 1. Seed Orders, OrderItems, Payments & Returns
        seedOrdersForUser1(user1.getId(), addr1Id, addr1AltId);
        seedOrdersForUser2(user2.getId(), addr2Id);

        // 2. Seed Cart Items (for testing selective checkout & direct buy)
        seedCartForUser1(user1.getId());
        seedCartForUser2(user2.getId());

        // 3. Seed Wishlist Items
        seedWishlistForUser1(user1.getId());
        seedWishlistForUser2(user2.getId());

        // 4. Seed Product Reviews
        seedReviewsForUser1(user1.getId());
        seedReviewsForUser2(user2.getId());

        // 5. Seed Notifications
        seedNotificationsForUser1(user1);
        seedNotificationsForUser2(user2);
        adminOpt.ifPresent(this::seedNotificationsForAdmin);

        // 6. Seed Product Returns
        seedReturns(user1.getId(), user2.getId());

        // 7. Ensure All Orders Have Linked Payments
        backfillMissingPayments();

        log.info("UserActivityDemoSeeder completed: All user-related tables populated with relational demo data.");
    }

    private void seedOrdersForUser1(Long customerId, Long addr1Id, Long addr1AltId) {
        if (!orderRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        // Order 1: DELIVERED (Phone, 2 units, Authorize.Net Card)
        OrderEntity o1 = new OrderEntity();
        o1.setCustomerId(customerId);
        o1.setAddressId(addr1Id);
        o1.setTotalAmount(35000.00);
        o1.setOrderStatus(OrderEntity.OrderStatus.DELIVERED);
        o1.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o1.setOrderDate(LocalDateTime.now().minusDays(7));
        o1.setCreatedAt(LocalDateTime.now().minusDays(7));
        o1.setUpdatedAt(LocalDateTime.now().minusDays(4));
        o1 = orderRepository.save(o1);

        OrderItemEntity item1 = new OrderItemEntity();
        item1.setOrderId(o1.getOrderId());
        item1.setProductId(1L);
        item1.setQuantity(2);
        item1.setPrice(17500.00);
        orderItemRepository.save(item1);

        PaymentEntity p1 = new PaymentEntity();
        p1.setOrderId(o1.getOrderId());
        p1.setAmount(35000.00);
        p1.setPaymentMode(PaymentEntity.PaymentMode.CARD);
        p1.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p1.setTransactionRef("AUTH-TXN-902148");
        p1.setGatewayTransactionId("SANDBOX-CARD-7821948");
        p1.setPaymentDate(LocalDateTime.now().minusDays(7));
        p1.setCreatedAt(LocalDateTime.now().minusDays(7));
        paymentRepository.save(p1);

        // Demo Return for Order 1
        if (returnRepository.findByCustomerId(customerId).isEmpty()) {
            ReturnEntity r1 = new ReturnEntity();
            r1.setOrderId(o1.getOrderId());
            r1.setCustomerId(customerId);
            r1.setProductId(1L);
            r1.setQuantity(1);
            r1.setReason("Color variant differed slightly from expectation.");
            r1.setStatus(ReturnEntity.ReturnStatus.APPROVED);
            r1.setRefundAmount(17500.00);
            r1.setAdminNote("Approved by Admin. Refund processed to original card.");
            r1.setCreatedAt(LocalDateTime.now().minusDays(3));
            r1.setUpdatedAt(LocalDateTime.now().minusDays(2));
            returnRepository.save(r1);
        }

        // Order 2: SHIPPED (Accessories + Clothing, UPI)
        OrderEntity o2 = new OrderEntity();
        o2.setCustomerId(customerId);
        o2.setAddressId(addr1Id);
        o2.setTotalAmount(4497.00);
        o2.setOrderStatus(OrderEntity.OrderStatus.SHIPPED);
        o2.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o2.setOrderDate(LocalDateTime.now().minusDays(2));
        o2.setCreatedAt(LocalDateTime.now().minusDays(2));
        o2.setUpdatedAt(LocalDateTime.now().minusDays(1));
        o2 = orderRepository.save(o2);

        OrderItemEntity item2a = new OrderItemEntity();
        item2a.setOrderId(o2.getOrderId());
        item2a.setProductId(9L);
        item2a.setQuantity(2);
        item2a.setPrice(899.00);
        orderItemRepository.save(item2a);

        OrderItemEntity item2b = new OrderItemEntity();
        item2b.setOrderId(o2.getOrderId());
        item2b.setProductId(17L);
        item2b.setQuantity(3);
        item2b.setPrice(899.66);
        orderItemRepository.save(item2b);

        PaymentEntity p2 = new PaymentEntity();
        p2.setOrderId(o2.getOrderId());
        p2.setAmount(4497.00);
        p2.setPaymentMode(PaymentEntity.PaymentMode.UPI);
        p2.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p2.setTransactionRef("UPI-TXN-773412");
        p2.setPaymentDate(LocalDateTime.now().minusDays(2));
        p2.setCreatedAt(LocalDateTime.now().minusDays(2));
        paymentRepository.save(p2);

        // Order 3: CONFIRMED (Kitchen Appliance, Razorpay)
        OrderEntity o3 = new OrderEntity();
        o3.setCustomerId(customerId);
        o3.setAddressId(addr1AltId);
        o3.setTotalAmount(1750.00);
        o3.setOrderStatus(OrderEntity.OrderStatus.CONFIRMED);
        o3.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o3.setOrderDate(LocalDateTime.now().minusHours(18));
        o3.setCreatedAt(LocalDateTime.now().minusHours(18));
        o3.setUpdatedAt(LocalDateTime.now().minusHours(16));
        o3 = orderRepository.save(o3);

        OrderItemEntity item3 = new OrderItemEntity();
        item3.setOrderId(o3.getOrderId());
        item3.setProductId(33L);
        item3.setQuantity(1);
        item3.setPrice(1750.00);
        orderItemRepository.save(item3);

        PaymentEntity p3 = new PaymentEntity();
        p3.setOrderId(o3.getOrderId());
        p3.setAmount(1750.00);
        p3.setPaymentMode(PaymentEntity.PaymentMode.RAZORPAY);
        p3.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p3.setTransactionRef("pay_Pz92318491");
        p3.setGatewayTransactionId("razorpay_order_88231");
        p3.setPaymentDate(LocalDateTime.now().minusHours(18));
        p3.setCreatedAt(LocalDateTime.now().minusHours(18));
        paymentRepository.save(p3);

        log.info("Seeded 3 orders with items and payments for user {}", customerId);
    }

    private void seedOrdersForUser2(Long customerId, Long addr2Id) {
        if (!orderRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        // Order 4: DELIVERED (Laptop, UPI)
        OrderEntity o4 = new OrderEntity();
        o4.setCustomerId(customerId);
        o4.setAddressId(addr2Id);
        o4.setTotalAmount(20000.00);
        o4.setOrderStatus(OrderEntity.OrderStatus.DELIVERED);
        o4.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o4.setOrderDate(LocalDateTime.now().minusDays(5));
        o4.setCreatedAt(LocalDateTime.now().minusDays(5));
        o4.setUpdatedAt(LocalDateTime.now().minusDays(2));
        o4 = orderRepository.save(o4);

        OrderItemEntity item4 = new OrderItemEntity();
        item4.setOrderId(o4.getOrderId());
        item4.setProductId(2L);
        item4.setQuantity(1);
        item4.setPrice(20000.00);
        orderItemRepository.save(item4);

        PaymentEntity p4 = new PaymentEntity();
        p4.setOrderId(o4.getOrderId());
        p4.setAmount(20000.00);
        p4.setPaymentMode(PaymentEntity.PaymentMode.UPI);
        p4.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p4.setTransactionRef("UPI-TXN-881249");
        p4.setPaymentDate(LocalDateTime.now().minusDays(5));
        p4.setCreatedAt(LocalDateTime.now().minusDays(5));
        paymentRepository.save(p4);

        // Order 5: PROCESSING (Books / Education, COD)
        OrderEntity o5 = new OrderEntity();
        o5.setCustomerId(customerId);
        o5.setAddressId(addr2Id);
        o5.setTotalAmount(1850.00);
        o5.setOrderStatus(OrderEntity.OrderStatus.PROCESSING);
        o5.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        o5.setOrderDate(LocalDateTime.now().minusHours(5));
        o5.setCreatedAt(LocalDateTime.now().minusHours(5));
        o5.setUpdatedAt(LocalDateTime.now().minusHours(4));
        o5 = orderRepository.save(o5);

        OrderItemEntity item5 = new OrderItemEntity();
        item5.setOrderId(o5.getOrderId());
        item5.setProductId(11L);
        item5.setQuantity(2);
        item5.setPrice(925.00);
        orderItemRepository.save(item5);

        PaymentEntity p5 = new PaymentEntity();
        p5.setOrderId(o5.getOrderId());
        p5.setAmount(1850.00);
        p5.setPaymentMode(PaymentEntity.PaymentMode.COD);
        p5.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        p5.setTransactionRef("COD-ORD-" + o5.getOrderId());
        p5.setPaymentDate(LocalDateTime.now().minusHours(5));
        p5.setCreatedAt(LocalDateTime.now().minusHours(5));
        paymentRepository.save(p5);

        log.info("Seeded 2 orders with items and payments for user {}", customerId);
    }

    private void seedCartForUser1(Long customerId) {
        if (!cartRepository.findByCustomerId(customerId).isEmpty() || !orderRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        saveCartItem(customerId, 3L, 1, 22500.00);
        saveCartItem(customerId, 10L, 2, 1099.00);
        saveCartItem(customerId, 25L, 1, 3499.00);
        log.info("Populated initial active cart items for user {}", customerId);
    }

    private void seedCartForUser2(Long customerId) {
        if (!cartRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        saveCartItem(customerId, 4L, 1, 25000.00);
        saveCartItem(customerId, 12L, 1, 899.00);
        log.info("Seeded 2 active cart items for user {}", customerId);
    }

    private void saveCartItem(Long customerId, Long productId, int qty, double price) {
        CartItemEntity item = new CartItemEntity();
        item.setCustomerId(customerId);
        item.setProductId(productId);
        item.setQuantity(qty);
        item.setPrice(price);
        item.setAddedAt(LocalDateTime.now());
        cartRepository.save(item);
    }

    private void seedWishlistForUser1(Long customerId) {
        if (!wishlistRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        saveWishlistItem(customerId, 6L);
        saveWishlistItem(customerId, 18L);
        saveWishlistItem(customerId, 42L);
        log.info("Seeded 3 wishlist items for user {}", customerId);
    }

    private void seedWishlistForUser2(Long customerId) {
        if (!wishlistRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        saveWishlistItem(customerId, 14L);
        saveWishlistItem(customerId, 35L);
        log.info("Seeded 2 wishlist items for user {}", customerId);
    }

    private void saveWishlistItem(Long customerId, Long productId) {
        WishlistItemEntity w = new WishlistItemEntity();
        w.setCustomerId(customerId);
        w.setProductId(productId);
        w.setAddedAt(LocalDateTime.now());
        wishlistRepository.save(w);
    }

    private void seedReviewsForUser1(Long customerId) {
        if (!reviewRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        ReviewEntity r1 = new ReviewEntity();
        r1.setCustomerId(customerId);
        r1.setProductId(1L);
        r1.setRating(5);
        r1.setComment("Excellent smartphone! Battery backup is fantastic and camera quality is top notch.");
        r1.setCreatedAt(LocalDateTime.now().minusDays(4));
        reviewRepository.save(r1);

        ReviewEntity r2 = new ReviewEntity();
        r2.setCustomerId(customerId);
        r2.setProductId(9L);
        r2.setRating(4);
        r2.setComment("Good quality mobile accessory, fast charging cable works well.");
        r2.setCreatedAt(LocalDateTime.now().minusDays(1));
        reviewRepository.save(r2);
        log.info("Seeded 2 verified reviews for user {}", customerId);
    }

    private void seedReviewsForUser2(Long customerId) {
        if (!reviewRepository.findByCustomerId(customerId).isEmpty()) {
            return;
        }

        ReviewEntity r1 = new ReviewEntity();
        r1.setCustomerId(customerId);
        r1.setProductId(2L);
        r1.setRating(5);
        r1.setComment("Great device for college programming, solid battery life!");
        r1.setCreatedAt(LocalDateTime.now().minusDays(2));
        reviewRepository.save(r1);
        log.info("Seeded 1 verified review for user {}", customerId);
    }

    private void seedNotificationsForUser1(UserEntity user) {
        if (!notificationRepository.findByUserId(user.getId()).isEmpty()) {
            return;
        }

        saveNotification(user.getId(), user.getEmail(), "Welcome to EntityKart!",
                "Welcome " + user.getName() + "! Your account has been verified with 100 bonus reward points.",
                NotificationEntity.NotificationType.WELCOME, true);

        saveNotification(user.getId(), user.getEmail(), "Order Delivered — #1",
                "Your package with EleganceVibe Mobiles Pro was delivered successfully to Patna.",
                NotificationEntity.NotificationType.ORDER_DELIVERED, true);

        saveNotification(user.getId(), user.getEmail(), "Shipment Dispatched — #2",
                "Your order with ApexGear Mobile Accessories has shipped via BlueDart express tracking.",
                NotificationEntity.NotificationType.ORDER_SHIPPED, false);
    }

    private void seedNotificationsForUser2(UserEntity user) {
        if (!notificationRepository.findByUserId(user.getId()).isEmpty()) {
            return;
        }

        saveNotification(user.getId(), user.getEmail(), "Welcome to EntityKart!",
                "Welcome Student User! Explore academic books, electronics and student discounts.",
                NotificationEntity.NotificationType.WELCOME, true);

        saveNotification(user.getId(), user.getEmail(), "Order Delivered — #4",
                "Your TerraBreeze Mobiles Edition 2 package has been handed over at GEC Campus Patan.",
                NotificationEntity.NotificationType.ORDER_DELIVERED, false);
    }

    private void seedNotificationsForAdmin(UserEntity admin) {
        if (!notificationRepository.findByUserId(admin.getId()).isEmpty()) {
            return;
        }

        saveNotification(admin.getId(), admin.getEmail(), "System Operational — EntityKart Monolith",
                "Monolith system running with Flyway V21 migrations, MySQL 8.0, and 560 catalog products.",
                NotificationEntity.NotificationType.SYSTEM, true);
    }

    private void saveNotification(Long userId, String email, String subject, String message,
                                  NotificationEntity.NotificationType type, boolean isRead) {
        NotificationEntity n = new NotificationEntity();
        n.setUserId(userId);
        n.setEmail(email);
        n.setSubject(subject);
        n.setMessage(message);
        n.setType(type);
        n.setStatus(NotificationEntity.NotificationStatus.SENT);
        n.setIsRead(isRead);
        n.setSentAt(LocalDateTime.now().minusHours(12));
        n.setCreatedAt(LocalDateTime.now().minusHours(12));
        notificationRepository.save(n);
    }

    private void seedReturns(Long user1Id, Long user2Id) {
        if (returnRepository.count() > 0) {
            return;
        }

        List<OrderEntity> u1Orders = orderRepository.findByCustomerId(user1Id);
        if (!u1Orders.isEmpty()) {
            OrderEntity order = u1Orders.get(0);
            ReturnEntity r1 = new ReturnEntity();
            r1.setOrderId(order.getOrderId());
            r1.setCustomerId(user1Id);
            r1.setProductId(1L);
            r1.setQuantity(1);
            r1.setReason("Color variant differed slightly from expectation.");
            r1.setStatus(ReturnEntity.ReturnStatus.APPROVED);
            r1.setRefundAmount(17500.00);
            r1.setAdminNote("Approved by Admin. Refund processed to original card.");
            r1.setCreatedAt(LocalDateTime.now().minusDays(3));
            r1.setUpdatedAt(LocalDateTime.now().minusDays(2));
            returnRepository.save(r1);
            log.info("Seeded demo return record for user {}", user1Id);
        }

        List<OrderEntity> u2Orders = orderRepository.findByCustomerId(user2Id);
        if (!u2Orders.isEmpty()) {
            OrderEntity order = u2Orders.get(0);
            ReturnEntity r2 = new ReturnEntity();
            r2.setOrderId(order.getOrderId());
            r2.setCustomerId(user2Id);
            r2.setProductId(2L);
            r2.setQuantity(1);
            r2.setReason("Requires model with 32GB RAM for programming labs.");
            r2.setStatus(ReturnEntity.ReturnStatus.REQUESTED);
            r2.setRefundAmount(20000.00);
            r2.setCreatedAt(LocalDateTime.now().minusHours(10));
            r2.setUpdatedAt(LocalDateTime.now().minusHours(10));
            returnRepository.save(r2);
            log.info("Seeded demo return record for user {}", user2Id);
        }
    }

    private void backfillMissingPayments() {
        List<OrderEntity> allOrders = orderRepository.findAll();
        for (OrderEntity ord : allOrders) {
            if (paymentRepository.findByOrderId(ord.getOrderId()).isEmpty()) {
                PaymentEntity p = new PaymentEntity();
                p.setOrderId(ord.getOrderId());
                p.setAmount(ord.getTotalAmount());
                p.setPaymentMode(PaymentEntity.PaymentMode.COD);
                p.setPaymentStatus(ord.getOrderStatus() == OrderEntity.OrderStatus.DELIVERED ? PaymentEntity.PaymentStatus.SUCCESS : PaymentEntity.PaymentStatus.PENDING);
                p.setTransactionRef("ORD-PAY-" + ord.getOrderId());
                p.setPaymentDate(ord.getOrderDate() != null ? ord.getOrderDate() : LocalDateTime.now());
                p.setCreatedAt(ord.getCreatedAt() != null ? ord.getCreatedAt() : LocalDateTime.now());
                paymentRepository.save(p);
            }
        }
    }
}
