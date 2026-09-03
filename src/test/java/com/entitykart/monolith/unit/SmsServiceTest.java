package com.entitykart.monolith.unit;

import com.entitykart.monolith.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class SmsServiceTest {

    private SmsService smsService;

    @BeforeEach
    void setUp() {
        smsService = new SmsService();
        ReflectionTestUtils.setField(smsService, "accountSid", "mock_account_sid");
        ReflectionTestUtils.setField(smsService, "authToken", "mock_auth_token");
        ReflectionTestUtils.setField(smsService, "fromPhoneNumber", "+10000000000");
    }

    @Test
    @DisplayName("Unit Test: Send SMS via fallback simulation")
    void testSendSmsFallback() {
        boolean sent = smsService.sendSms("+919999999999", "Your EntityKart OTP is 123456");
        assertTrue(sent);
    }

    @Test
    @DisplayName("Unit Test: Reject empty SMS recipient or message")
    void testSendSmsEmptyInputs() {
        assertFalse(smsService.sendSms("", "Hello"));
        assertFalse(smsService.sendSms("+919999999999", ""));
        assertFalse(smsService.sendSms(null, null));
    }
}
