package com.entitykart.monolith.smoke_stress;

import com.entitykart.monolith.dto.request.LoginRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class RateLimitAndStressTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Stress & Non-Functional Test: TokenBucket rate limiter triggers HTTP 429 after burst")
    void testLoginRateLimitingUnderStress() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("stress_user@example.com");
        req.setPassword("Password@123");
        String json = objectMapper.writeValueAsString(req);

        AtomicInteger rateLimitedCount = new AtomicInteger(0);

        // Execute burst of 15 rapid requests from the same client IP
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/users/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json)
                    .with(request -> {
                        request.setRemoteAddr("192.168.1.100");
                        return request;
                    }))
                    .andDo(result -> {
                        if (result.getResponse().getStatus() == 429) {
                            rateLimitedCount.incrementAndGet();
                        }
                    });
        }

        assertTrue(rateLimitedCount.get() > 0, "Rate limiter should have triggered HTTP 429 for excess requests");
    }
}
