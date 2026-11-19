package com.entitykart.monolith.integration;

import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.request.ReviewRequest;
import com.entitykart.monolith.dto.response.AddressDTO;
import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.entity.*;
import com.entitykart.monolith.repository.*;
import com.entitykart.monolith.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class PatchMappingAndSoftDeleteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private WishlistRepository wishlistRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    private String adminToken;
    private String customerToken;
    private Long customerId;
    private Long adminId;

    private static final String TEST_EMAIL = "mdsadiqueamin721786@gmail.com";
    private static final String TEST_PHONE = "9318302850";

    @BeforeEach
    void setUp() {
        // Ensure test user exists with exact required phone and email
        UserEntity customer = userRepository.findByEmail(TEST_EMAIL).orElseGet(() -> {
            UserEntity u = new UserEntity();
            u.setName("Test Customer");
            u.setEmail(TEST_EMAIL);
            u.setPassword(passwordEncoder.encode("Pass@12345"));
            u.setRole("USER");
            u.setActive(true);
            u.setDeleted(false);
            u.setContactNum(TEST_PHONE);
            return userRepository.save(u);
        });
        customer.setDeleted(false);
        customer.setActive(true);
        customer.setContactNum(TEST_PHONE);
        customer = userRepository.save(customer);
        customerId = customer.getId();
        customerToken = jwtService.generateToken(customerId, TEST_EMAIL, "USER");

        UserEntity admin = userRepository.findByEmail("admin@entitykart.com").orElseGet(() -> {
            UserEntity a = new UserEntity();
            a.setName("EntityKart Admin");
            a.setEmail("admin@entitykart.com");
            a.setPassword(passwordEncoder.encode("Admin@12345"));
            a.setRole("ADMIN");
            a.setActive(true);
            a.setDeleted(false);
            a.setContactNum("9876500001");
            return userRepository.save(a);
        });
        admin.setDeleted(false);
        admin.setActive(true);
        admin.setContactNum("9876500001");
        admin = userRepository.save(admin);
        adminId = admin.getId();
        adminToken = jwtService.generateToken(adminId, admin.getEmail(), "ADMIN");
    }

    // =========================================================================
    // 1. PATCH Endpoints & Partial Update Verification
    // =========================================================================

    @Test
    @DisplayName("PATCH /api/users/{id} performs partial update without wiping other fields")
    void testUserPatchPartialUpdate() throws Exception {
        Map<String, Object> patchPayload = Map.of(
                "gender", "Male",
                "name", "Updated Customer Name"
        );

        mockMvc.perform(patch("/api/users/" + customerId)
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Customer-Id", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Customer Name"))
                .andExpect(jsonPath("$.gender").value("Male"))
                .andExpect(jsonPath("$.contactNum").value(TEST_PHONE))
                .andExpect(jsonPath("$.email").value(TEST_EMAIL));

        UserEntity refreshed = userRepository.findById(customerId).orElseThrow();
        assertEquals("Updated Customer Name", refreshed.getName());
        assertEquals("Male", refreshed.getGender());
        assertEquals(TEST_PHONE, refreshed.getContactNum());
        assertEquals(TEST_EMAIL, refreshed.getEmail());
    }

    @Test
    @DisplayName("PATCH /api/users/addresses/{id} updates only specified address fields")
    void testAddressPatchPartialUpdate() throws Exception {
        AddressEntity address = new AddressEntity(null, customerId, "Old Name", TEST_PHONE,
                "123 Old Street", "Old City", "Old State", "110001", true);
        address = addressRepository.save(address);

        Map<String, Object> patchPayload = Map.of(
                "city", "New Delhi",
                "streetAddress", "456 Connaught Place"
        );

        mockMvc.perform(patch("/api/users/addresses/" + address.getId())
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Customer-Id", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("New Delhi"))
                .andExpect(jsonPath("$.streetAddress").value("456 Connaught Place"))
                .andExpect(jsonPath("$.fullName").value("Old Name"))
                .andExpect(jsonPath("$.phone").value(TEST_PHONE))
                .andExpect(jsonPath("$.zipCode").value("110001"));
    }

    @Test
    @DisplayName("PATCH /api/products/{id} updates only specified product fields")
    void testProductPatchPartialUpdate() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Gaming Laptop");
        product.setDescription("High Performance Laptop");
        product.setBrand("Asus");
        product.setPrice(BigDecimal.valueOf(80000.00));
        product.setMrp(BigDecimal.valueOf(95000.00));
        product.setStockQuantity(10);
        product.setSku("ASUS-ROG-001");
        product = productRepository.save(product);

        Map<String, Object> patchPayload = Map.of(
                "price", 75000.00,
                "stockQuantity", 15
        );

        mockMvc.perform(patch("/api/products/" + product.getProductId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(75000.00))
                .andExpect(jsonPath("$.stockQuantity").value(15))
                .andExpect(jsonPath("$.productName").value("Gaming Laptop"))
                .andExpect(jsonPath("$.brand").value("Asus"))
                .andExpect(jsonPath("$.sku").value("ASUS-ROG-001"));
    }

    @Test
    @DisplayName("PATCH /api/cart/update modifies cart item quantity")
    void testCartPatchUpdate() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Wireless Mouse");
        product.setPrice(BigDecimal.valueOf(500.00));
        product.setStockQuantity(50);
        product = productRepository.save(product);

        // Add to cart
        mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId()))
                        .param("quantity", "2"))
                .andExpect(status().isOk());

        // PATCH quantity to 7
        mockMvc.perform(patch("/api/cart/update")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId()))
                        .param("quantity", "7"))
                .andExpect(status().isOk());

        CartItemEntity item = cartRepository.findByCustomerIdAndProductId(customerId, product.getProductId()).orElseThrow();
        assertEquals(7, item.getQuantity());
    }

    @Test
    @DisplayName("PATCH /api/orders/{id}/status updates order lifecycle state")
    void testOrderPatchStatus() throws Exception {
        OrderEntity order = new OrderEntity();
        order.setCustomerId(customerId);
        order.setTotalAmount(1500.00);
        order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
        order.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        order = orderRepository.save(order);

        mockMvc.perform(patch("/api/orders/" + order.getOrderId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "CONFIRMED"))
                .andExpect(status().isOk());

        OrderEntity updated = orderRepository.findById(order.getOrderId()).orElseThrow();
        assertEquals(OrderEntity.OrderStatus.CONFIRMED, updated.getOrderStatus());
    }

    // =========================================================================
    // 2. Soft Delete Architecture & Cascades Verification
    // =========================================================================

    @Test
    @DisplayName("DELETE product soft deletes product and cascades to product variants")
    void testProductSoftDeleteAndCascade() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Mechanical Keyboard");
        product.setPrice(BigDecimal.valueOf(3000.00));
        product.setStockQuantity(20);
        product.setStatus("Available");
        product = productRepository.save(product);

        ProductVariantEntity variant = new ProductVariantEntity();
        variant.setProductId(product.getProductId());
        variant.setSku("KB-BLUE-01");
        variant.setVariantName("Blue Switches");
        variant.setPrice(BigDecimal.valueOf(3200.00));
        variant.setStockQuantity(10);
        variant = productVariantRepository.save(variant);

        // Soft delete product via admin endpoint
        mockMvc.perform(delete("/api/products/" + product.getProductId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 1. Standard JPA findById must return empty due to @SQLRestriction("deleted = false")
        assertTrue(productRepository.findById(product.getProductId()).isEmpty(),
                "Product must be filtered out by @SQLRestriction");

        // 2. Variants must also be filtered out from standard queries
        assertTrue(productVariantRepository.findByProductId(product.getProductId()).isEmpty(),
                "Variants must be filtered out by soft-delete cascade");

        // 3. Admin restore via PATCH /api/products/{id}/restore
        mockMvc.perform(patch("/api/products/" + product.getProductId() + "/restore")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 4. Product and variants are now visible again
        assertTrue(productRepository.findById(product.getProductId()).isPresent(),
                "Restored product must be visible");
        assertFalse(productVariantRepository.findByProductId(product.getProductId()).isEmpty(),
                "Restored variants must be visible");
    }

    @Test
    @DisplayName("DELETE address soft deletes address and excludes from user listing")
    void testAddressSoftDelete() throws Exception {
        AddressEntity address = new AddressEntity(null, customerId, "User To Delete", TEST_PHONE,
                "Old St", "City", "State", "110001", false);
        AddressEntity savedAddress = addressRepository.save(address);
        final Long addressId = savedAddress.getId();

        mockMvc.perform(delete("/api/users/addresses/" + addressId)
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Customer-Id", customerId))
                .andExpect(status().isOk());

        // Address is excluded from user address listing
        assertTrue(addressRepository.findById(addressId).isEmpty());
        assertTrue(addressRepository.findByUserId(customerId).stream().noneMatch(a -> a.getId().equals(addressId)));
    }

    @Test
    @DisplayName("Cart removal soft deletes and subsequent add restores row without unique key error")
    void testCartSoftDeleteAndRestore() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Noise Cancelling Headphones");
        product.setPrice(BigDecimal.valueOf(4000.00));
        product.setStockQuantity(30);
        product = productRepository.save(product);

        // 1. Add to cart
        mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId()))
                        .param("quantity", "1"))
                .andExpect(status().isOk());

        // 2. Remove from cart (soft delete)
        mockMvc.perform(delete("/api/cart/remove")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId())))
                .andExpect(status().isOk());

        // 3. Must be empty in active cart
        assertTrue(cartRepository.findByCustomerIdAndProductId(customerId, product.getProductId()).isEmpty());

        // 4. Re-add to cart - MUST NOT fail with duplicate key, must restore existing row
        mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId()))
                        .param("quantity", "3"))
                .andExpect(status().isOk());

        CartItemEntity restored = cartRepository.findByCustomerIdAndProductId(customerId, product.getProductId()).orElseThrow();
        assertEquals(3, restored.getQuantity());
        assertFalse(restored.isDeleted());
    }

    @Test
    @DisplayName("Wishlist removal soft deletes and subsequent re-add restores row")
    void testWishlistSoftDeleteAndRestore() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Smart Watch");
        product.setPrice(BigDecimal.valueOf(2500.00));
        product.setStockQuantity(20);
        product = productRepository.save(product);

        // 1. Add to wishlist
        mockMvc.perform(post("/api/wishlist/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId())))
                .andExpect(status().isOk());

        // 2. Remove from wishlist
        mockMvc.perform(delete("/api/wishlist/remove")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId())))
                .andExpect(status().isOk());

        // 3. Excluded from active wishlist
        assertTrue(wishlistRepository.findByCustomerIdAndProductId(customerId, product.getProductId()).isEmpty());

        // 4. Re-add to wishlist - restores cleanly
        mockMvc.perform(post("/api/wishlist/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId())))
                .andExpect(status().isOk());

        assertTrue(wishlistRepository.findByCustomerIdAndProductId(customerId, product.getProductId()).isPresent());
    }

    @Test
    @DisplayName("Deactivated or soft-deleted user cannot log in")
    void testDeletedUserLoginBlocked() throws Exception {
        String testEmail = "soft_deleted_user_" + System.currentTimeMillis() + "@example.com";
        UserEntity user = new UserEntity();
        user.setName("Temporary User");
        user.setEmail(testEmail);
        user.setPassword(passwordEncoder.encode("Pass@12345"));
        user.setRole("USER");
        user.setActive(true);
        user.setDeleted(false);
        user.setContactNum("9112233445");
        user = userRepository.save(user);

        // Soft delete user via DELETE endpoint
        String userToken = jwtService.generateToken(user.getId(), testEmail, "USER");
        mockMvc.perform(delete("/api/users/" + user.getId())
                        .header("Authorization", "Bearer " + userToken)
                        .header("X-Customer-Id", user.getId()))
                .andExpect(status().isOk());

        // Attempt login must be rejected
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(testEmail);
        loginRequest.setPassword("Pass@12345");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().is4xxClientError());
    }

    // =========================================================================
    // 3. Step 3.1 Targeted Lifecycle, Security & Integrity Tests
    // =========================================================================

    @Test
    @DisplayName("PATCH explicit null or blank values do not overwrite existing data")
    void testExplicitBlankPatchDoesNotWipeData() throws Exception {
        Map<String, Object> blankPayload = Map.of(
                "name", "   ",
                "contactNum", "   "
        );

        mockMvc.perform(patch("/api/users/" + customerId)
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Customer-Id", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blankPayload)))
                .andExpect(status().isOk());

        UserEntity user = userRepository.findById(customerId).orElseThrow();
        assertEquals(TEST_PHONE, user.getContactNum());
        assertFalse(user.getName().isBlank());
    }

    @Test
    @DisplayName("Product stock update rejects negative stock and provides atomic adjustStock endpoint")
    void testProductStockValidationAndAtomicAdjustment() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Gaming Monitor");
        product.setPrice(BigDecimal.valueOf(15000.00));
        product.setStockQuantity(20);
        product = productRepository.save(product);

        // 1. Negative stock via generic PATCH must be rejected
        Map<String, Object> negativeStock = Map.of("stockQuantity", -5);
        mockMvc.perform(patch("/api/products/" + product.getProductId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negativeStock)))
                .andExpect(status().is4xxClientError());

        // 2. Dedicated atomic adjustment endpoint PATCH /api/products/{id}/stock
        mockMvc.perform(patch("/api/products/" + product.getProductId() + "/stock")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("adjustment", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(35));

        // 3. Negative adjustment exceeding available stock is rejected
        mockMvc.perform(patch("/api/products/" + product.getProductId() + "/stock")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("adjustment", "-50"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Order status lifecycle rejects illegal transitions")
    void testIllegalOrderLifecycleTransitionRejected() throws Exception {
        OrderEntity order = new OrderEntity();
        order.setCustomerId(customerId);
        order.setTotalAmount(2000.00);
        order.setOrderStatus(OrderEntity.OrderStatus.CANCELLED);
        order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        order = orderRepository.save(order);

        // Attempting to transition from CANCELLED to PROCESSING is illegal
        mockMvc.perform(patch("/api/orders/" + order.getOrderId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "PROCESSING"))
                .andExpect(status().is4xxClientError());

        OrderEntity untouched = orderRepository.findById(order.getOrderId()).orElseThrow();
        assertEquals(OrderEntity.OrderStatus.CANCELLED, untouched.getOrderStatus());
    }

    @Test
    @DisplayName("Non-admin customer cannot update payment-status (403 Forbidden)")
    void testUnauthorizedPaymentStatusUpdateForbidden() throws Exception {
        OrderEntity order = new OrderEntity();
        order.setCustomerId(customerId);
        order.setTotalAmount(1000.00);
        order.setOrderStatus(OrderEntity.OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(OrderEntity.PaymentStatus.UNPAID);
        order = orderRepository.save(order);

        mockMvc.perform(patch("/api/orders/" + order.getOrderId() + "/payment-status")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("status", "PAID"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Review update is IDOR protected - customer cannot modify another customer's review")
    void testReviewIdorProtection() throws Exception {
        ReviewEntity review = new ReviewEntity();
        review.setCustomerId(adminId); // created by adminId
        review.setProductId(999L);
        review.setRating(5);
        review.setComment("Admin review");
        review = reviewRepository.save(review);

        // Customer attempts to patch admin's review
        Map<String, Object> patchPayload = Map.of("comment", "Hacked review", "rating", 1);
        mockMvc.perform(patch("/api/reviews/" + review.getReviewId())
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Customer-Id", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchPayload)))
                .andExpect(status().is4xxClientError());

        ReviewEntity untouched = reviewRepository.findById(review.getReviewId()).orElseThrow();
        assertEquals("Admin review", untouched.getComment());
    }

    @Test
    @DisplayName("Cannot add soft-deleted product to wishlist")
    void testCannotAddDeletedProductToWishlist() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Discontinued Phone");
        product.setPrice(BigDecimal.valueOf(12000.00));
        product.setStockQuantity(0);
        product.setStatus("DELETED");
        product.setDeleted(true);
        product = productRepository.save(product);

        // Attempt to add deleted product to wishlist must fail
        mockMvc.perform(post("/api/wishlist/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("productId", String.valueOf(product.getProductId())))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Cascade soft-delete of User cascades to saved Addresses and preserves on restore")
    void testUserAddressCascadeLifecycle() throws Exception {
        String cascadeEmail = "cascade_user_" + System.currentTimeMillis() + "@example.com";
        UserEntity user = new UserEntity();
        user.setName("Cascade User");
        user.setEmail(cascadeEmail);
        user.setPassword(passwordEncoder.encode("Pass@12345"));
        user.setRole("USER");
        user.setActive(true);
        user.setContactNum("9199887766");
        user = userRepository.save(user);

        AddressEntity addr = new AddressEntity(null, user.getId(), "Cascade User", "9199887766",
                "Street 1", "City", "State", "110001", true);
        addr = addressRepository.save(addr);

        // Soft delete user via service
        String uToken = jwtService.generateToken(user.getId(), cascadeEmail, "USER");
        mockMvc.perform(delete("/api/users/" + user.getId())
                        .header("Authorization", "Bearer " + uToken)
                        .header("X-Customer-Id", user.getId()))
                .andExpect(status().isOk());

        // Addresses must now be soft-deleted as well
        assertTrue(addressRepository.findByUserId(user.getId()).isEmpty(),
                "User addresses must be soft-deleted with user");

        // Admin restores user
        mockMvc.perform(patch("/api/users/" + user.getId() + "/restore")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Addresses must be restored
        assertFalse(addressRepository.findByUserId(user.getId()).isEmpty(),
                "User addresses must be restored when user is restored");
    }

    @Test
    @DisplayName("Historical OrderItem records are preserved even if product is soft deleted")
    void testHistoricalOrderItemPreserved() throws Exception {
        ProductEntity product = new ProductEntity();
        product.setProductName("Vintage Camera");
        product.setPrice(BigDecimal.valueOf(5000.00));
        product.setStockQuantity(5);
        product = productRepository.save(product);

        OrderEntity order = new OrderEntity();
        order.setCustomerId(customerId);
        order.setTotalAmount(5000.00);
        order.setOrderStatus(OrderEntity.OrderStatus.PLACED);
        order.setPaymentStatus(OrderEntity.PaymentStatus.PAID);
        order = orderRepository.save(order);

        OrderItemEntity item = new OrderItemEntity();
        item.setOrderId(order.getOrderId());
        item.setProductId(product.getProductId());
        item.setQuantity(1);
        item.setPrice(5000.00);
        item.setSku("CAM-VINT-01");
        item.setVariantName("Black Edition");
        item = orderItemRepository.save(item);

        // Soft delete product
        mockMvc.perform(delete("/api/products/" + product.getProductId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Order item MUST remain intact and readable for invoices & historical audit
        OrderItemEntity historical = orderItemRepository.findById(item.getOrderItemId()).orElseThrow();
        assertEquals(5000.00, historical.getPrice());
        assertEquals(1, historical.getQuantity());
        assertEquals("CAM-VINT-01", historical.getSku());
        assertEquals("Black Edition", historical.getVariantName());
        assertFalse(historical.isDeleted(), "Order item must not be deleted");
    }
}
