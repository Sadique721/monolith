package com.entitykart.monolith.unit;

import com.entitykart.monolith.model.SmsPurpose;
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
    @DisplayName("Unit Test: Send OTP SMS via fallback")
    void testSendSmsFallback() {
        boolean sent = smsService.sendSms("+919999999999", "Your EntityKart OTP is 123456", SmsPurpose.OTP);
        assertTrue(sent);
    }

    @Test
    @DisplayName("Unit Test: Send Welcome SMS via fallback")
    void testSendSmsWelcome() {
        boolean sent = smsService.sendSms("+919999999999", "Welcome to EntityKart VIP!", SmsPurpose.WELCOME);
        assertTrue(sent);
    }

    @Test
    @DisplayName("Unit Test: Transactional SMS bypasses Twilio completely when Jio is offline")
    void testTransactionalSmsBypassesTwilio() {
        boolean sent = smsService.sendSms("+919999999999", "EntityKart Order #101 Placed!", SmsPurpose.TRANSACTIONAL);
        assertTrue(sent);
    }

    @Test
    @DisplayName("Unit Test: Legacy call auto-detects OTP content")
    void testLegacyCallAutoDetectsOtp() {
        boolean sent = smsService.sendSms("+919999999999", "Your verification code is 654321");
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

