package com.entitykart.monolith.uat;

import com.entitykart.monolith.dto.request.CheckoutRequest;
import com.entitykart.monolith.dto.request.GuestCartItemDTO;
import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.response.LoginResponse;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductRepository;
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
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class GuestToOrderFullJourneyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private JwtService jwtService;

    private ProductEntity sampleProduct;
    private String adminToken;

    @BeforeEach
    void setUp() {
        cartRepository.deleteAll();

        sampleProduct = productRepository.findAll().stream().findFirst().orElseGet(() -> {
            ProductEntity p = new ProductEntity();
            p.setProductName("Journey Test Wireless Mouse");
            p.setPrice(BigDecimal.valueOf(799.00));
            p.setMrp(BigDecimal.valueOf(1499.00));
            p.setStockQuantity(50);
            p.setStatus("Available");
            return productRepository.save(p);
        });

        adminToken = jwtService.generateToken(1L, "entitykart@gmail.com", "ADMIN");
    }

    @Test
    @DisplayName("UAT Full Journey: Guest discovery -> Registration -> Cart Merge -> Address Check -> Checkout -> Role-Based Order Tracking")
    void testCompleteGuestToOrderFlow() throws Exception {
        String uniqueEmail = "guest_journey_" + System.currentTimeMillis() + "@entitykart.com";
        String password = "Password@123";

        // Phase 1: Guest Browsing
        // Guest finds product details
        mockMvc.perform(get("/api/products/" + sampleProduct.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(sampleProduct.getProductId()));

        // Phase 2: User Registers
        Map<String, Object> registerPayload = Map.of(
                "name", "Guest Traveler",
                "email", uniqueEmail,
                "password", password,
                "role", "CUSTOMER"
        );

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isOk());

        // Phase 3: User Logs in
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail(uniqueEmail);
        loginReq.setPassword(password);

        MvcResult loginResult = mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse loginRes = objectMapper.readValue(loginResult.getResponse().getContentAsString(), LoginResponse.class);
        String userToken = loginRes.getToken();
        Long customerId = loginRes.getUserId();
        assertNotNull(userToken);
        assertNotNull(customerId);

        // Phase 4: Post-Login Cart Merge (localStorage -> DB)
        GuestCartItemDTO guestItem = new GuestCartItemDTO();
        guestItem.setProductId(sampleProduct.getProductId());
        guestItem.setQuantity(2);

        mockMvc.perform(post("/api/cart/merge")
                        .header("Authorization", "Bearer " + userToken)
                        .param("customerId", customerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(guestItem))))
                .andExpect(status().isOk());

        // Verify cart now contains merged items
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + userToken)
                        .param("customerId", customerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].quantity").value(2));

        // Phase 5: Place Order via COD
        CheckoutRequest codCheckout = new CheckoutRequest();
        codCheckout.setCustomerId(customerId);
        codCheckout.setAddressId(1L);
        codCheckout.setPaymentMode("COD");

        MvcResult codOrderResult = mockMvc.perform(post("/api/cart/checkout")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(codCheckout)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("PLACED"))
                .andReturn();

        // Phase 6: Customer views order history
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].orderStatus").value("PLACED"));

        // Phase 7: Admin views customer orders
        mockMvc.perform(get("/api/orders/customer/" + customerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))));
    }
}
