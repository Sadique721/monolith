package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.request.ReturnRequest;
import com.entitykart.monolith.dto.response.ReturnResponse;
import com.entitykart.monolith.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping
    public ResponseEntity<ReturnResponse> createReturn(
            @RequestHeader("X-Customer-Id") Long customerId,
            @Valid @RequestBody ReturnRequest request) {
        ReturnResponse response = returnService.createReturn(customerId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ReturnResponse>> getReturns(
            @RequestHeader(value = "X-Customer-Id", required = false) Long customerId,
            @RequestParam(value = "customerId", required = false) Long paramCustomerId) {
        Long targetId = customerId != null ? customerId : paramCustomerId;
        if (targetId == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(returnService.getReturnsByCustomer(targetId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ReturnResponse>> getMyReturns(
            @RequestHeader(value = "X-Customer-Id", required = false) Long customerId,
            @RequestParam(value = "customerId", required = false) Long paramCustomerId) {
        Long targetId = customerId != null ? customerId : paramCustomerId;
        if (targetId == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(returnService.getReturnsByCustomer(targetId));
    }

    @GetMapping("/{returnId}")
    public ResponseEntity<ReturnResponse> getReturnById(
            @PathVariable Long returnId,
            @RequestHeader("X-Customer-Id") Long customerId) {
        return ResponseEntity.ok(returnService.getReturnById(returnId, customerId));
    }
}
