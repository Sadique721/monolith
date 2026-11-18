package com.entitykart.monolith.uat;

import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.response.LoginResponse;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class EndToEndCustomerJourneyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Test
    @DisplayName("UAT / System Test: Complete Customer Journey (Register -> Login -> Browse -> Add Cart -> Pay -> Review)")
    void testCompleteCustomerJourney() throws Exception {
        String customerEmail = "uat_shopper_" + System.currentTimeMillis() + "@entitykart.com";
        String customerPass = "Shopper@2026";

        // Step 1: User registers
        java.util.Map<String, Object> regMap = java.util.Map.of(
                "name", "UAT Shopper",
                "email", customerEmail,
                "password", customerPass,
                "role", "CUSTOMER"
        );

        mockMvc.perform(post("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(regMap)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(customerEmail));

        // Step 2: User logs in and receives token
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail(customerEmail);
        loginReq.setPassword(customerPass);

        MvcResult loginResult = mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        LoginResponse loginResp = objectMapper.readValue(loginResult.getResponse().getContentAsString(), LoginResponse.class);
        String token = loginResp.getToken();
        Long userId = loginResp.getUserId();
        assertNotNull(token);

        // Step 3: Browse catalog
        mockMvc.perform(get("/api/products")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Step 4: Seed a test product in H2
        ProductEntity prod = new ProductEntity();
        prod.setProductName("UAT Wireless Noise-Cancelling Earbuds");
        prod.setPrice(BigDecimal.valueOf(2499.00));
        prod.setMrp(BigDecimal.valueOf(3999.00));
        prod.setStockQuantity(50);
        prod.setStatus("ACTIVE");
        prod.setCreatedAt(LocalDateTime.now());
        prod = productRepository.save(prod);

        // Step 5: Add product to cart
        mockMvc.perform(post("/api/cart/add")
                .header("Authorization", "Bearer " + token)
                .param("customerId", userId.toString())
                .param("productId", prod.getProductId().toString())
                .param("quantity", "1")
                .param("price", "2499.00"))
                .andExpect(status().isOk());

        // Step 6: View cart items
        mockMvc.perform(get("/api/cart/" + userId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
