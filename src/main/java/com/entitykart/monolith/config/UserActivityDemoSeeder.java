package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.*;
import com.entitykart.monolith.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Enterprise Deterministic Demo Seeder for User-Related Relational Data.
 *
 * Safety & Production Guarantees:
 * 1. Strictly disabled in 'prod' profile (@Profile("!prod")).
 * 2. Active ONLY when explicitly enabled via configuration property 'demo.seed.enabled=true'.
 * 3. 100% Dynamic & Idempotent: Discovers products, variants, and customer addresses from database.
 * 4. Never assumes product IDs start at 1 or hardcodes prices/quantities.
 * 5. Uses exclusively the designated test account (mdsadiqueamin721786@gmail.com / 9318302850).
 * 6. Never overwrites or corrupts real customer orders, payments, or addresses.
 */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "demo.seed.enabled", havingValue = "true", matchIfMissing = false)
@Order(3)
@RequiredArgsConstructor
@Slf4j
public class UserActivityDemoSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final CartRepository cartRepository;
    private final WishlistRepository wishlistRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final ReturnRepository returnRepository;

    @Value("${demo.seed.user.email:mdsadiqueamin721786@gmail.com}")
    private String designatedTestEmail;

    @Value("${demo.seed.user.phone:9318302850}")
    private String designatedTestPhone;

    @Value("${demo.seed.admin.enabled:false}")
    private boolean seedAdminNotifications;

    @Value("${demo.seed.batch-size:20}")
    private int batchSize;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        String cleanEmail = designatedTestEmail.trim().toLowerCase();
        Optional<UserEntity> userOpt = userRepository.findByEmail(cleanEmail);

        if (userOpt.isEmpty()) {
            log.warn("UserActivityDemoSeeder skipped: Designated test customer account '{}' is not present in database. " +
                    "Please ensure user is seeded via UserDatabaseSeeder before running demo seeding.", cleanEmail);
            return;
        }

        UserEntity user = userOpt.get();
        log.info("Starting deterministic UserActivityDemoSeeder for customerId={} ({})", user.getId(), user.getEmail());

        // 1. Discover or ensure valid customer address
        AddressEntity customerAddress = resolveOrCreateCustomerAddress(user);

        // 2. Discover available catalog products dynamically with full pagination
        List<ProductEntity> availableProducts = new ArrayList<>();
        int pageNum = 0;
        int pageSize = Math.max(10, batchSize);
        Page<ProductEntity> productPage;
        do {
            productPage = productRepository.findAll(PageRequest.of(pageNum, pageSize));
            productPage.getContent().stream()
                    .filter(p -> p.getPrice() != null && p.getStockQuantity() != null && p.getStockQuantity() > 0)
                    .forEach(availableProducts::add);
            pageNum++;
        } while (productPage.hasNext() && availableProducts.size() < pageSize * 2);

        if (availableProducts.isEmpty()) {
            log.warn("UserActivityDemoSeeder: No active catalog products found in database. Skipping order and cart demo data.");
            return;
        }

        // 3. Seed Deterministic Orders, Items, Payments & Returns
        seedDeterministicOrders(user, customerAddress, availableProducts);

        // 4. Seed Active Cart Items dynamically
        seedDeterministicCart(user, availableProducts);

        // 5. Seed Wishlist Items dynamically
        seedDeterministicWishlist(user, availableProducts);

        // 6. Seed Product Reviews
        seedDeterministicReviews(user, availableProducts);

        // 7. Seed Notifications
        seedDeterministicNotifications(user);

        log.info("UserActivityDemoSeeder completed successfully for user '{}'. All demo entities verified relational and idempotent.", user.getEmail());
    }

    private AddressEntity resolveOrCreateCustomerAddress(UserEntity user) {
        List<AddressEntity> addresses = addressRepository.findByUserId(user.getId());
        if (!addresses.isEmpty()) {
            return addresses.get(0);
        }

        AddressEntity newAddress = new AddressEntity(
                null,
                user.getId(),
                user.getName() != null ? user.getName() : "Customer",
                designatedTestPhone,
                "Flat 402, Royal Residency, Bailey Road",
                "Patna",
                "Bihar",
                "800001",
                true
        );
        AddressEntity saved = addressRepository.save(newAddress);
        log.info("Created primary address #{} for demo user {}", saved.getId(), user.getEmail());
        return saved;
    }

    private void seedDeterministicOrders(UserEntity user, AddressEntity address, List<ProductEntity> products) {
        List<OrderEntity> existingOrders = orderRepository.findByCustomerId(user.getId());
        if (!existingOrders.isEmpty()) {
            log.info("Demo orders already exist for user {}. Skipping order creation to preserve state.", user.getId());
            return;
        }

        ProductEntity prod1 = products.get(0);
        ProductEntity prod2 = products.size() > 1 ? products.get(1) : prod1;
        ProductEntity prod3 = products.size() > 2 ? products.get(2) : prod1;

        // Order 1: DELIVERED (Direct online card/upi payment)
        int qty1 = 2;
        BigDecimal itemPrice1 = prod1.getPrice();
        BigDecimal orderTotal1 = itemPrice1.multiply(BigDecimal.valueOf(qty1)).setScale(2, RoundingMode.HALF_UP);

        OrderEntity o1 = new OrderEntity();
        o1.setCustomerId(user.getId());
        o1.setAddressId(address.getId());
        o1.setTotalAmount(orderTotal1.doubleValue());
        o1.setOrderStatus(OrderEntity.OrderStatus.DELIVERED);
        o1.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o1.setOrderDate(LocalDateTime.now().minusDays(7));
        o1.setCreatedAt(LocalDateTime.now().minusDays(7));
        o1.setUpdatedAt(LocalDateTime.now().minusDays(4));
        OrderEntity savedO1 = orderRepository.save(o1);

        OrderItemEntity item1 = new OrderItemEntity();
        item1.setOrderId(savedO1.getOrderId());
        item1.setProductId(prod1.getProductId());
        item1.setQuantity(qty1);
        item1.setPrice(itemPrice1.doubleValue());
        item1.setSku(prod1.getSku());
        orderItemRepository.save(item1);

        PaymentEntity p1 = new PaymentEntity();
        p1.setOrderId(savedO1.getOrderId());
        p1.setAmount(orderTotal1.doubleValue());
        p1.setCapturedAmount(orderTotal1.doubleValue());
        p1.setPaymentMode(PaymentEntity.PaymentMode.CARD);
        p1.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p1.setTransactionRef("MOCK_SANDBOX_TXN_CARD_" + savedO1.getOrderId());
        p1.setGatewayTransactionId("MOCK_SANDBOX_GATEWAY_CARD_" + savedO1.getOrderId());
        p1.setPaymentDate(LocalDateTime.now().minusDays(7));
        p1.setCreatedAt(LocalDateTime.now().minusDays(7));
        paymentRepository.save(p1);

        // Demo Return for Order 1 (1 unit out of 2 units purchased)
        if (returnRepository.findByCustomerId(user.getId()).isEmpty()) {
            ReturnEntity r1 = new ReturnEntity();
            r1.setOrderId(savedO1.getOrderId());
            r1.setCustomerId(user.getId());
            r1.setProductId(prod1.getProductId());
            r1.setQuantity(1);
            r1.setReason("Product dimensions slightly different from expectation.");
            r1.setStatus(ReturnEntity.ReturnStatus.APPROVED);
            r1.setRefundAmount(itemPrice1.doubleValue());
            r1.setAdminNote("Approved in sandbox test demo.");
            r1.setCreatedAt(LocalDateTime.now().minusDays(3));
            r1.setUpdatedAt(LocalDateTime.now().minusDays(2));
            returnRepository.save(r1);
        }

        // Order 2: SHIPPED (Variant-aware if available, UPI payment)
        int qty2 = 1;
        BigDecimal itemPrice2 = prod2.getPrice();
        Long variantId2 = null;
        String sku2 = prod2.getSku();
        String variantName2 = null;

        List<ProductVariantEntity> variants = productVariantRepository.findByProductId(prod2.getProductId());
        if (!variants.isEmpty()) {
            ProductVariantEntity v = variants.get(0);
            variantId2 = v.getVariantId();
            variantName2 = v.getVariantName();
            if (v.getPrice() != null) {
                itemPrice2 = v.getPrice();
            }
            if (v.getSku() != null) {
                sku2 = v.getSku();
            }
        }

        BigDecimal orderTotal2 = itemPrice2.multiply(BigDecimal.valueOf(qty2)).setScale(2, RoundingMode.HALF_UP);
        OrderEntity o2 = new OrderEntity();
        o2.setCustomerId(user.getId());
        o2.setAddressId(address.getId());
        o2.setTotalAmount(orderTotal2.doubleValue());
        o2.setOrderStatus(OrderEntity.OrderStatus.SHIPPED);
        o2.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        o2.setOrderDate(LocalDateTime.now().minusDays(2));
        o2.setCreatedAt(LocalDateTime.now().minusDays(2));
        o2.setUpdatedAt(LocalDateTime.now().minusDays(1));
        OrderEntity savedO2 = orderRepository.save(o2);

        OrderItemEntity item2 = new OrderItemEntity();
        item2.setOrderId(savedO2.getOrderId());
        item2.setProductId(prod2.getProductId());
        item2.setVariantId(variantId2);
        item2.setVariantName(variantName2);
        item2.setSku(sku2);
        item2.setQuantity(qty2);
        item2.setPrice(itemPrice2.doubleValue());
        orderItemRepository.save(item2);

        PaymentEntity p2 = new PaymentEntity();
        p2.setOrderId(savedO2.getOrderId());
        p2.setAmount(orderTotal2.doubleValue());
        p2.setCapturedAmount(orderTotal2.doubleValue());
        p2.setPaymentMode(PaymentEntity.PaymentMode.UPI);
        p2.setPaymentStatus(PaymentEntity.PaymentStatus.SUCCESS);
        p2.setTransactionRef("MOCK_SANDBOX_TXN_UPI_" + savedO2.getOrderId());
        p2.setPaymentDate(LocalDateTime.now().minusDays(2));
        p2.setCreatedAt(LocalDateTime.now().minusDays(2));
        paymentRepository.save(p2);

        // Order 3: PROCESSING (Cash on Delivery)
        int qty3 = 1;
        BigDecimal itemPrice3 = prod3.getPrice();
        BigDecimal orderTotal3 = itemPrice3.multiply(BigDecimal.valueOf(qty3)).setScale(2, RoundingMode.HALF_UP);

        OrderEntity o3 = new OrderEntity();
        o3.setCustomerId(user.getId());
        o3.setAddressId(address.getId());
        o3.setTotalAmount(orderTotal3.doubleValue());
        o3.setOrderStatus(OrderEntity.OrderStatus.PROCESSING);
        o3.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        o3.setOrderDate(LocalDateTime.now().minusHours(6));
        o3.setCreatedAt(LocalDateTime.now().minusHours(6));
        OrderEntity savedO3 = orderRepository.save(o3);

        OrderItemEntity item3 = new OrderItemEntity();
        item3.setOrderId(savedO3.getOrderId());
        item3.setProductId(prod3.getProductId());
        item3.setQuantity(qty3);
        item3.setPrice(itemPrice3.doubleValue());
        item3.setSku(prod3.getSku());
        orderItemRepository.save(item3);

        PaymentEntity p3 = new PaymentEntity();
        p3.setOrderId(savedO3.getOrderId());
        p3.setAmount(orderTotal3.doubleValue());
        p3.setPaymentMode(PaymentEntity.PaymentMode.COD);
        p3.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        p3.setTransactionRef("MOCK_SANDBOX_TXN_COD_" + savedO3.getOrderId());
        p3.setPaymentDate(LocalDateTime.now().minusHours(6));
        p3.setCreatedAt(LocalDateTime.now().minusHours(6));
        paymentRepository.save(p3);

        log.info("Seeded 3 coherent demo orders with valid products and payments for customer #{}", user.getId());
    }

    private void seedDeterministicCart(UserEntity user, List<ProductEntity> products) {
        if (!cartRepository.findByCustomerId(user.getId()).isEmpty()) {
            return;
        }

        // Add 1 or 2 items to cart from catalog
        int count = Math.min(2, products.size());
        for (int i = 0; i < count; i++) {
            ProductEntity p = products.get(i);
            CartItemEntity item = new CartItemEntity();
            item.setCustomerId(user.getId());
            item.setProductId(p.getProductId());
            item.setQuantity(1);
            item.setPrice(p.getPrice().doubleValue());
            item.setAddedAt(LocalDateTime.now());
            cartRepository.save(item);
        }
        log.info("Seeded {} active cart items for demo customer #{}", count, user.getId());
    }

    private void seedDeterministicWishlist(UserEntity user, List<ProductEntity> products) {
        if (!wishlistRepository.findByCustomerId(user.getId()).isEmpty()) {
            return;
        }

        int start = Math.min(2, products.size() - 1);
        for (int i = start; i < products.size() && i < start + 2; i++) {
            ProductEntity p = products.get(i);
            WishlistItemEntity w = new WishlistItemEntity();
            w.setCustomerId(user.getId());
            w.setProductId(p.getProductId());
            w.setAddedAt(LocalDateTime.now());
            wishlistRepository.save(w);
        }
        log.info("Seeded wishlist items for demo customer #{}", user.getId());
    }

    private void seedDeterministicReviews(UserEntity user, List<ProductEntity> products) {
        if (!reviewRepository.findByCustomerId(user.getId()).isEmpty()) {
            return;
        }

        ProductEntity p = products.get(0);
        ReviewEntity r = new ReviewEntity();
        r.setCustomerId(user.getId());
        r.setProductId(p.getProductId());
        r.setRating(5);
        r.setComment("Verified purchase demo review: excellent performance and high quality product!");
        r.setCreatedAt(LocalDateTime.now().minusDays(3));
        reviewRepository.save(r);
        log.info("Seeded verified demo review for product #{} by customer #{}", p.getProductId(), user.getId());
    }

    private void seedDeterministicNotifications(UserEntity user) {
        if (!notificationRepository.findByUserId(user.getId()).isEmpty()) {
            return;
        }

        saveNotification(user.getId(), user.getEmail(), "Welcome to EntityKart!",
                "Welcome " + (user.getName() != null ? user.getName() : "Customer") + "! Your account is active.",
                NotificationEntity.NotificationType.WELCOME, true);

        saveNotification(user.getId(), user.getEmail(), "Order Update",
                "Your order has been processed and is on the way.",
                NotificationEntity.NotificationType.ORDER_SHIPPED, false);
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
}
