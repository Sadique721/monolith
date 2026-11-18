package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.CaptchaDTO;
import com.entitykart.monolith.service.CaptchaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CaptchaServiceTest {

    private CaptchaService captchaService;

    @BeforeEach
    void setUp() {
        captchaService = new CaptchaService();
    }

    @Test
    @DisplayName("Generate Captcha returns valid DTO and SVG markup")
    void testGenerateCaptcha() {
        CaptchaDTO dto = captchaService.generateCaptcha();
        assertNotNull(dto);
        assertNotNull(dto.getCaptchaId());
        assertFalse(dto.getCaptchaId().isBlank());
        assertNotNull(dto.getCaptchaSvg());
        assertTrue(dto.getCaptchaSvg().startsWith("<svg"));
        assertTrue(dto.getCaptchaSvg().endsWith("</svg>"));
    }

    @Test
    @DisplayName("Validate Captcha with correct code succeeds and removes from cache")
    @SuppressWarnings("unchecked")
    void testValidateCaptchaSuccess() throws Exception {
        CaptchaDTO dto = captchaService.generateCaptcha();

        // Extract code via reflection for test verification
        Field cacheField = CaptchaService.class.getDeclaredField("cache");
        cacheField.setAccessible(true);
        Map<String, ?> cache = (Map<String, ?>) cacheField.get(captchaService);
        Object record = cache.get(dto.getCaptchaId());
        assertNotNull(record);

        Field codeField = record.getClass().getDeclaredField("code");
        codeField.setAccessible(true);
        String actualCode = (String) codeField.get(record);

        // Case-insensitive match succeeds
        assertTrue(captchaService.validateCaptcha(dto.getCaptchaId(), actualCode.toLowerCase()));

        // Replay attempt fails because code was consumed
        assertFalse(captchaService.validateCaptcha(dto.getCaptchaId(), actualCode));
    }

    @Test
    @DisplayName("Validate Captcha fails with incorrect code or unknown ID")
    void testValidateCaptchaFailure() {
        CaptchaDTO dto = captchaService.generateCaptcha();
        assertFalse(captchaService.validateCaptcha(dto.getCaptchaId(), "WRONG"));
        assertFalse(captchaService.validateCaptcha("unknown-id", "ABCD"));
        assertFalse(captchaService.validateCaptcha(null, "ABCD"));
        assertFalse(captchaService.validateCaptcha(dto.getCaptchaId(), ""));
    }
}
