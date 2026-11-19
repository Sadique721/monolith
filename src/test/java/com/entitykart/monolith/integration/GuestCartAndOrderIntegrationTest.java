package com.entitykart.monolith.integration;

import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.request.GuestCartItemDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class GuestCartAndOrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private JwtService jwtService;

    private UserEntity testUser;
    private ProductEntity testProduct;
    private String customerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        // Clean cart and order state for isolation
        cartRepository.deleteAll();

        // Ensure test user exists
        testUser = userRepository.findByEmail("integration_customer@entitykart.com")
                .orElseGet(() -> {
                    UserEntity u = new UserEntity();
                    u.setName("Integration Customer");
                    u.setEmail("integration_customer@entitykart.com");
                    u.setPassword("$2a$10$abcdefghijklmnopqrstuvwxyz123456");
                    u.setRole("CUSTOMER");
                    return userRepository.save(u);
                });

        // Ensure test product exists with ample stock
        testProduct = productRepository.findAll().stream().findFirst().orElseGet(() -> {
            ProductEntity p = new ProductEntity();
            p.setProductName("Test Integration Earphones");
            p.setPrice(BigDecimal.valueOf(499.00));
            p.setMrp(BigDecimal.valueOf(999.00));
            p.setStockQuantity(100);
            p.setStatus("Available");
            return productRepository.save(p);
        });

        customerToken = jwtService.generateToken(testUser.getId(), testUser.getEmail(), "CUSTOMER");
        adminToken = jwtService.generateToken(1L, "admin@entitykart.com", "ADMIN");
    }

    @Test
    @DisplayName("Integration: Guest cart merge into customer DB cart and COD checkout")
    void testGuestCartMergeAndCODCheckoutFlow() throws Exception {
        Long customerId = testUser.getId();

        // Step 1: Simulate user logging in with guest cart items in localStorage
        GuestCartItemDTO guestItem = new GuestCartItemDTO();
        guestItem.setProductId(testProduct.getProductId());
        guestItem.setQuantity(2);

        mockMvc.perform(post("/api/cart/merge")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("customerId", customerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(guestItem))))
                .andExpect(status().isOk());

        // Step 2: Verify merged item is now in customer's DB cart
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("customerId", customerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].productId", is(testProduct.getProductId().intValue())));

        // Step 3: Checkout with COD
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setCustomerId(customerId);
        checkoutReq.setAddressId(1L);
        checkoutReq.setPaymentMode("COD");

        mockMvc.perform(post("/api/cart/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus", is("PLACED")))
                .andExpect(jsonPath("$.paymentStatus", is("UNPAID")));

        // Step 4: Verify customer order history shows PLACED order
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].orderStatus", is("PLACED")));
    }

    @Test
    @DisplayName("Integration: Card order lifecycle, draft isolation, and Admin separation")
    void testCardOrderLifecycleAndAdminSeparation() throws Exception {
        Long customerId = testUser.getId();

        // Step 1: Add product to cart
        mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", "Bearer " + customerToken)
                        .param("customerId", customerId.toString())
                        .param("productId", testProduct.getProductId().toString())
                        .param("quantity", "1"))
                .andExpect(status().isOk());

        // Step 2: Checkout with CARD (should initialize as PENDING_PAYMENT)
        CheckoutRequest cardCheckoutReq = new CheckoutRequest();
        cardCheckoutReq.setCustomerId(customerId);
        cardCheckoutReq.setAddressId(1L);
        cardCheckoutReq.setPaymentMode("CARD");

        String resJson = mockMvc.perform(post("/api/cart/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardCheckoutReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus", is("PENDING_PAYMENT")))
                .andReturn().getResponse().getContentAsString();

        Long orderId = objectMapper.readTree(resJson).get("orderId").asLong();

        // Step 3: Customer view MUST NOT show PENDING_PAYMENT draft order
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].orderId", not(hasItem(orderId.intValue()))));

        // Step 4: Admin view MUST show all pipeline orders including PENDING_PAYMENT
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].orderId", hasItem(orderId.intValue())));

        // Step 5: Simulate payment gateway callback approving payment
        mockMvc.perform(patch("/api/orders/" + orderId + "/payment-status")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "PAID"))
                .andExpect(status().isOk());

        // Step 6: After payment approval, customer view NOW includes the order (now upgraded to PLACED)
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].orderId", hasItem(orderId.intValue())))
                .andExpect(jsonPath("$.content[0].orderStatus", is("PLACED")));
    }
}
