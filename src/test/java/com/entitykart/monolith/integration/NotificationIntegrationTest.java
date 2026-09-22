package com.entitykart.monolith.integration;

import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.repository.NotificationRepository;
import com.entitykart.monolith.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private com.entitykart.monolith.service.JwtService jwtService;

    private static final Long TEST_USER_ID = 9999L;
    private String token;

    @BeforeEach
    void cleanUp() {
        token = jwtService.generateToken(TEST_USER_ID, "cust@example.com", "CUSTOMER");
        List<NotificationEntity> existing = notificationRepository.findByUserId(TEST_USER_ID);
        notificationRepository.deleteAll(existing);
    }

    @Test
    @DisplayName("End-to-End Test: Notification unread count increments, resets to 0, and restarts at 1 on new event")
    void testNotificationCountResetLifecycle() throws Exception {
        // 1. Initial State: Unread count should be 0
        mockMvc.perform(get("/api/notifications/unread-count")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(0)));

        // 2. Dispatch first notification (Order Confirmation)
        notificationService.handleOrderPlaced(101L, TEST_USER_ID, "cust@example.com", "Test User", 1499.00);

        // 3. Verify unread count is 1
        mockMvc.perform(get("/api/notifications/unread-count")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(1)));

        // 4. Dispatch second notification (Order Shipped)
        notificationService.handleOrderShipped(101L, TEST_USER_ID, "cust@example.com", "Test User", 1499.00);

        // 5. Verify unread count is 2
        mockMvc.perform(get("/api/notifications/unread-count")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(2)));

        // 6. Verify list returns both notifications with isRead == false
        mockMvc.perform(get("/api/notifications")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(2)))
                .andExpect(jsonPath("$[0].isRead", is(false)))
                .andExpect(jsonPath("$[1].isRead", is(false)));

        // 7. User clicks bell / views notifications -> mark all as read
        mockMvc.perform(post("/api/notifications/mark-all-read")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated", is(2)));

        // 8. Verify unread count resets to 0
        mockMvc.perform(get("/api/notifications/unread-count")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(0)));

        // 9. Now, dispatch 1 NEW notification (Order Delivered)
        notificationService.handleOrderDelivered(101L, TEST_USER_ID, "cust@example.com", "Test User", 1499.00);

        // 10. CRITICAL CHECK: Unread count MUST be 1 (NOT 3, NOT 9!)
        mockMvc.perform(get("/api/notifications/unread-count")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(1)));

        // 11. Verify the list has 3 total notifications (2 read, 1 unread)
        mockMvc.perform(get("/api/notifications")
                .header("Authorization", "Bearer " + token)
                .param("userId", TEST_USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", is(3)))
                .andExpect(jsonPath("$[0].isRead", is(false))) // Most recent unread
                .andExpect(jsonPath("$[1].isRead", is(true)))  // Historical read
                .andExpect(jsonPath("$[2].isRead", is(true)));  // Historical read
    }
}
