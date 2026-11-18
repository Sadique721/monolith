package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.UserNotificationDTO;
import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private UserNotificationController userNotificationController;

    private NotificationEntity n1;
    private NotificationEntity n2;

    @BeforeEach
    void setUp() {
        n1 = new NotificationEntity();
        n1.setNotificationId(1L);
        n1.setUserId(100L);
        n1.setType(NotificationEntity.NotificationType.ORDER_PLACED);
        n1.setSubject("Order Confirmation");
        n1.setMessage("Order #1 placed successfully");
        n1.setIsRead(false);
        n1.setCreatedAt(LocalDateTime.now().minusMinutes(5));

        n2 = new NotificationEntity();
        n2.setNotificationId(2L);
        n2.setUserId(100L);
        n2.setType(NotificationEntity.NotificationType.ORDER_DELIVERED);
        n2.setSubject("Order Delivered");
        n2.setMessage("Order #1 delivered");
        n2.setIsRead(false);
        n2.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Unit Test: Unread count returns exact count from database")
    void testGetUnreadCount() {
        when(notificationRepository.countByUserIdAndIsReadFalse(100L)).thenReturn(2L);

        ResponseEntity<Map<String, Long>> response = userNotificationController.getUnreadCount(100L, null);
        assertNotNull(response.getBody());
        assertEquals(2L, response.getBody().get("count"));
        verify(notificationRepository, times(1)).countByUserIdAndIsReadFalse(100L);
    }

    @Test
    @DisplayName("Unit Test: Mark all read updates isRead to true and resets unread count")
    void testMarkAllAsRead() {
        when(notificationRepository.findByUserIdAndIsReadFalse(100L)).thenReturn(List.of(n1, n2));

        ResponseEntity<Map<String, Object>> response = userNotificationController.markAllAsRead(100L, null);
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().get("updated"));

        assertTrue(n1.getIsRead());
        assertNotNull(n1.getReadAt());
        assertTrue(n2.getIsRead());
        assertNotNull(n2.getReadAt());

        verify(notificationRepository, times(2)).save(any(NotificationEntity.class));
    }

    @Test
    @DisplayName("Unit Test: DTO correctly maps isRead boolean property for Angular frontend")
    void testDtoMappingIsRead() {
        n1.setIsRead(true);
        UserNotificationDTO dto = UserNotificationDTO.from(n1);

        assertTrue(dto.getRead());
        assertTrue(dto.getIsRead());
        assertEquals("Order Confirmation", dto.getTitle());
    }

    @Test
    @DisplayName("Unit Test: Admin testWhatsApp endpoint invokes WhatsAppService")
    void testAdminTestWhatsAppEndpoint() {
        com.entitykart.monolith.service.WhatsAppService mockWhatsAppService = mock(com.entitykart.monolith.service.WhatsAppService.class);
        com.entitykart.monolith.service.NotificationService mockNotificationService = mock(com.entitykart.monolith.service.NotificationService.class);

        when(mockWhatsAppService.sendMessage(eq("+91931830280"), anyString())).thenReturn(true);
        when(mockWhatsAppService.isMetaConfigured()).thenReturn(true);

        NotificationController adminController = new NotificationController(mockNotificationService, mockWhatsAppService);
        ResponseEntity<Map<String, Object>> response = adminController.testWhatsApp("+91931830280", "Test WhatsApp");

        assertNotNull(response.getBody());
        assertEquals(true, response.getBody().get("success"));
        assertEquals("+91931830280", response.getBody().get("phone"));
        assertEquals("Meta WhatsApp Cloud API (Graph API v20.0 - Official)", response.getBody().get("gateway"));
        verify(mockWhatsAppService, times(1)).sendMessage(eq("+91931830280"), eq("Test WhatsApp"));
    }

    @Test
    @DisplayName("Unit Test: Admin testSms endpoint invokes NotificationService sendSmsAlert")
    void testAdminTestSmsEndpoint() {
        com.entitykart.monolith.service.WhatsAppService mockWhatsAppService = mock(com.entitykart.monolith.service.WhatsAppService.class);
        com.entitykart.monolith.service.NotificationService mockNotificationService = mock(com.entitykart.monolith.service.NotificationService.class);

        NotificationController adminController = new NotificationController(mockNotificationService, mockWhatsAppService);
        ResponseEntity<Map<String, Object>> response = adminController.testSms("+91931830280", "Test SMS");

        assertNotNull(response.getBody());
        assertEquals(true, response.getBody().get("success"));
        assertEquals("+91931830280", response.getBody().get("phone"));
        verify(mockNotificationService, times(1)).sendSmsAlert(eq("+91931830280"), eq("Test SMS"));
    }
}

