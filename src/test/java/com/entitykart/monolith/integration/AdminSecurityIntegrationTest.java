package com.entitykart.monolith.integration;

import com.entitykart.monolith.service.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    @DisplayName("Security Integration: Unauthenticated user accessing admin route is rejected (401)")
    void testUnauthenticatedAdminAccessBlocked() throws Exception {
        mockMvc.perform(get("/api/payments/all"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security Integration: Customer token accessing admin route is forbidden (403)")
    void testCustomerRoleAdminAccessForbidden() throws Exception {
        String customerToken = jwtService.generateToken(201L, "customer@example.com", "CUSTOMER");

        mockMvc.perform(get("/api/payments/all")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Security Integration: Admin token accessing admin route is authorized (200)")
    void testAdminRoleAccessAllowed() throws Exception {
        String adminToken = jwtService.generateToken(1L, "entitykart@gmail.com", "ADMIN");

        mockMvc.perform(get("/api/payments/all")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
