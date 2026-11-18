package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.PincodeCheckResponse;
import com.entitykart.monolith.service.PincodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pincodes")
@RequiredArgsConstructor
public class PincodeController {

    private final PincodeService pincodeService;

    @GetMapping("/check")
    public ResponseEntity<PincodeCheckResponse> checkPincodeParam(@RequestParam String pincode) {
        return ResponseEntity.ok(pincodeService.checkPincode(pincode));
    }

    @GetMapping("/{pincode}")
    public ResponseEntity<PincodeCheckResponse> checkPincodePath(@PathVariable String pincode) {
        return ResponseEntity.ok(pincodeService.checkPincode(pincode));
    }
}
