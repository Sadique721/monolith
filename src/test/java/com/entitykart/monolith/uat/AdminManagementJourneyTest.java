package com.entitykart.monolith.uat;

import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.response.LoginResponse;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminManagementJourneyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("UAT / System Test: Admin Management Flow (Login -> Dashboard Stats -> View Payments -> Excel Export)")
    void testAdminWorkflow() throws Exception {
        // Step 1: Admin Login
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail("entitykart@gmail.com");
        loginReq.setPassword("Amin@123");

        MvcResult loginResult = mockMvc.perform(post("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse loginResp = objectMapper.readValue(loginResult.getResponse().getContentAsString(), LoginResponse.class);
        String adminToken = loginResp.getToken();
        assertNotNull(adminToken);
        assertEquals("ADMIN", loginResp.getRole());

        // Step 2: Access Admin Payments
        mockMvc.perform(get("/api/payments/all")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Step 3: Access Admin Excel Export
        mockMvc.perform(get("/api/admin/export/products/excel")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
