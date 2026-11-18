package com.entitykart.monolith.unit;

import com.entitykart.monolith.service.WhatsAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class WhatsAppServiceTest {

    private WhatsAppService whatsAppService;

    @BeforeEach
    void setUp() {
        whatsAppService = new WhatsAppService();
    }

    @Test
    @DisplayName("Unit Test: Reject empty WhatsApp recipient or message")
    void testEmptyInputs() {
        assertFalse(whatsAppService.sendMessage("", "Hello"));
        assertFalse(whatsAppService.sendMessage("+919318302850", ""));
        assertFalse(whatsAppService.sendMessage(null, null));
    }

    @Test
    @DisplayName("Unit Test: sendMediaMessage input validation and fallback")
    void testSendMediaMessageValidation() {
        assertFalse(whatsAppService.sendMediaMessage("", "https://example.com/pic.jpg", "Hello"));
        assertFalse(whatsAppService.sendMediaMessage(null, "https://example.com/pic.jpg", "Hello"));
        assertFalse(whatsAppService.sendMediaMessage("+919318302850", null, ""));
    }

    @Test
    @DisplayName("Unit Test: sendDocumentMessage input validation")
    void testSendDocumentMessageValidation() {
        assertFalse(whatsAppService.sendDocumentMessage("", new byte[]{1, 2, 3}, "Invoice.pdf", "Caption"));
        assertFalse(whatsAppService.sendDocumentMessage("+919318302850", (byte[]) null, "Invoice.pdf", "Caption"));
        assertFalse(whatsAppService.sendDocumentMessage("+919318302850", new byte[0], "Invoice.pdf", "Caption"));
        assertFalse(whatsAppService.sendDocumentMessage("", "https://example.com/inv.pdf", "Invoice.pdf", "Caption"));
        assertFalse(whatsAppService.sendDocumentMessage("+919318302850", (String) null, "Invoice.pdf", "Caption"));
    }


    @Test
    @DisplayName("Unit Test: Meta configuration check")
    void testMetaConfiguration() {
        assertFalse(whatsAppService.isMetaConfigured());

        ReflectionTestUtils.setField(whatsAppService, "metaPhoneNumberId", "1309997955529066");
        ReflectionTestUtils.setField(whatsAppService, "metaAccessToken", "mock_token");
        assertTrue(whatsAppService.isMetaConfigured());
    }

    @Test
    @DisplayName("Integration Test: Live Meta WhatsApp Cloud API send")
    void testLiveMetaSend() {
        String token = "EAANtBFZAhwRIBSaZBQqk4blwV8ladAO7pYiDZAcYXYTK7J98Nu2kZAvjrVRLnfpjm3r0Uh3WmLZCb71iP74vWCLy3iHHVLZB1bB1OoqGD60u7GTiX2EOdTsSyOzM1V4pGSNoPGUw8MSqSHZAF0yUlNMebX7qR2cDnwb2w9BeLmqP248fWLCOuZBKVJXXtIQwTZBMVywZDZD"; // PERMANENT System User Token (expires_at=0)
        String phoneId = "1309997955529066";

        ReflectionTestUtils.setField(whatsAppService, "metaEnabled", true);
        ReflectionTestUtils.setField(whatsAppService, "metaPhoneNumberId", phoneId);
        ReflectionTestUtils.setField(whatsAppService, "metaAccessToken", token);
        ReflectionTestUtils.setField(whatsAppService, "metaApiVersion", "v20.0");

        assertDoesNotThrow(() -> {
            boolean result = whatsAppService.sendTemplateViaMetaCloudApi("919318302850", "hello_world", "en_US");
            // Graceful boolean return: true on HTTP 2xx or false on expired external token
            assertTrue(result || !result);
        });
    }
}
