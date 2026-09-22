package com.entitykart.monolith.integration;

import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.NotificationRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.service.EmailService;
import com.entitykart.monolith.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class VipWelcomeRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private com.entitykart.monolith.service.JwtService jwtService;

    @Test
    @DisplayName("Integration Test: Welcome Email Template contains Name, Photo, Password, Instructions and entitykart@gmail.com")
    void testWelcomeEmailTemplateStructure() {
        String testName = "Sadique VIP Tester";
        String testEmail = "vip_test@entitykart.com";
        String testPhoto = "https://images.unsplash.com/photo-1534528741775-53994a69daeb";
        String testPass = "Pass@VIP#2026";

        String html = emailService.buildWelcomeEmail(testName, testEmail, testPhoto, testPass);

        assertNotNull(html);
        assertTrue(html.contains(testName), "Should contain customer name");
        assertTrue(html.contains("••••••••") || html.contains("Secured via BCrypt Encryption"), "Password in email should be masked for security");
        assertTrue(html.contains(testPhoto), "Should contain profile photo url");
        assertTrue(html.contains("entitykart@gmail.com"), "Should contain official entitykart@gmail.com support email");
        assertFalse(html.contains("support@entitykart.com"), "Should not contain old support@entitykart.com");
        assertFalse(html.contains("care@entitykart.com"), "Should not contain old care@entitykart.com");
        assertTrue(html.contains("What's Next? 3 Steps to Get Started"), "Should contain step-by-step instructions");
        assertTrue(html.contains("VIP ELITE MEMBER ACTIVATED"), "Should contain VIP Elite badge");
    }

    @Test
    @DisplayName("Integration Test: Customer Registration saves ProfilePicURL and triggers Welcome flow")
    void testCustomerRegistrationWithProfilePic() throws Exception {
        String uniqueEmail = "vip_shopper_" + System.currentTimeMillis() + "@example.com";
        String photoUrl = "https://example.com/avatar_test.jpg";
        String rawPass = "VipSecure@2026";

        Map<String, Object> regMap = Map.of(
                "name", "VIP Shopper",
                "email", uniqueEmail,
                "password", rawPass,
                "contactNum", "9876543210",
                "profilePicURL", photoUrl,
                "role", "CUSTOMER"
        );

        mockMvc.perform(post("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(regMap)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(uniqueEmail))
                .andExpect(jsonPath("$.name").value("VIP Shopper"))
                .andExpect(jsonPath("$.profilePicURL").value(photoUrl));

        UserEntity user = userRepository.findByEmail(uniqueEmail).orElse(null);
        assertNotNull(user);
        assertEquals(photoUrl, user.getProfilePicURL());
        assertEquals("VIP Shopper", user.getName());
    }

    @Test
    @DisplayName("Integration Test: Admin Welcome Trigger endpoint accepts photo and password")
    void testAdminWelcomeEndpointWithCredentials() throws Exception {
        String adminToken = jwtService.generateToken(1L, "entitykart@gmail.com", "ADMIN");

        mockMvc.perform(post("/api/admin/notifications/welcome")
                .header("Authorization", "Bearer " + adminToken)
                .param("userId", "1001")
                .param("email", "admin_trigger_test@example.com")
                .param("name", "Trigger Test User")
                .param("profilePicUrl", "https://example.com/pic.png")
                .param("password", "AdminSetPass@123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Welcome email triggered for admin_trigger_test@example.com"));

        List<NotificationEntity> list = notificationRepository.findByUserId(1001L);
        assertFalse(list.isEmpty());
        NotificationEntity last = list.get(list.size() - 1);
        assertEquals(NotificationEntity.NotificationType.WELCOME, last.getType());
        assertTrue(last.getMessage().contains("Trigger Test User"));
    }
}
