package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.PincodeCheckResponse;
import com.entitykart.monolith.service.PincodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PincodeServiceTest {

    private PincodeService pincodeService;

    @BeforeEach
    void setUp() {
        pincodeService = new PincodeService();
    }

    @Test
    @DisplayName("Pincode: Valid 6-digit Indian pincode returns serviceable with estimated delivery")
    void testValidIndianPincode() {
        PincodeCheckResponse response = pincodeService.checkPincode("560001");

        assertNotNull(response);
        assertTrue(response.isServiceable());
        assertEquals("560001", response.getPincode());
        assertNotNull(response.getEstimatedDeliveryDays());
        assertTrue(response.isCodAvailable());
        assertEquals("Bengaluru", response.getCity());
        assertEquals("Karnataka", response.getState());
    }

    @Test
    @DisplayName("Pincode: Invalid format or non-existent prefix returns unserviceable")
    void testInvalidPincode() {
        PincodeCheckResponse shortCode = pincodeService.checkPincode("123");
        assertFalse(shortCode.isServiceable());
        assertNotNull(shortCode.getMessage());

        PincodeCheckResponse zeroPrefix = pincodeService.checkPincode("012345");
        assertFalse(zeroPrefix.isServiceable());

        PincodeCheckResponse alphaCode = pincodeService.checkPincode("56000A");
        assertFalse(alphaCode.isServiceable());
    }
}
