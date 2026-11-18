package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.PaymentDTO;
import com.entitykart.monolith.dto.request.PaymentRequest;
import com.entitykart.monolith.dto.request.EmiPaymentRequest;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.service.PaymentService;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.mapper.PaymentMapper;
import com.entitykart.monolith.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderService orderService;
    private final PaymentMapper paymentMapper;
    private final com.entitykart.monolith.service.RazorpayService razorpayService;

    private Double verifyOrderOwnershipAndResolveAmount(Long orderId, Double clientAmount, Long loggedInCustomerId, String loggedInUserRole) {
        if (orderId == null) {
            throw new RuntimeException("Order ID is required for payment processing");
        }
        OrderDTO order = orderService.getOrder(orderId);
        if (order == null) {
            throw new RuntimeException("Order not found with id: " + orderId);
        }
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInCustomerId != null && !loggedInCustomerId.equals(order.getCustomerId()) && !isAdmin) {
            log.warn("Blocked payment attempt for orderId={} by customerId={}", orderId, loggedInCustomerId);
            throw new UnauthorizedException("Unauthorized: you do not own order #" + orderId);
        }
        Double verifiedAmount = order.getTotalAmount();
        if (verifiedAmount == null || verifiedAmount <= 0.0) {
            verifiedAmount = clientAmount != null ? clientAmount : 0.0;
        }
        return verifiedAmount;
    }

    @PostMapping("/process-card")
    public PaymentEntity processCardPayment(
            @RequestBody PaymentRequest request,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(request.getOrderId(), request.getAmount(), loggedInCustomerId, loggedInUserRole);
        request.setAmount(verifiedAmount);
        return paymentService.processCardPayment(request);
    }

    @PostMapping("/process-offline")
    public PaymentEntity processOfflinePayment(
            @RequestParam Long orderId,
            @RequestParam(required = false) Double amount,
            @RequestParam String paymentMode,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) String customerName,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(orderId, amount, loggedInCustomerId, loggedInUserRole);
        return paymentService.processOfflinePayment(orderId, verifiedAmount, paymentMode, customerEmail, customerName);
    }

    @PostMapping("/process-netbanking")
    public PaymentEntity processNetBankingPayment(
            @RequestParam Long orderId,
            @RequestParam(required = false) Double amount,
            @RequestParam(required = false, defaultValue = "SBI") String bankName,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) String customerName,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(orderId, amount, loggedInCustomerId, loggedInUserRole);
        return paymentService.processNetBankingPayment(orderId, verifiedAmount, bankName, customerEmail, customerName);
    }

    @PostMapping("/process-wallet")
    public PaymentEntity processWalletPayment(
            @RequestParam Long orderId,
            @RequestParam(required = false) Double amount,
            @RequestParam(required = false, defaultValue = "PAYTM") String walletType,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) String customerName,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(orderId, amount, loggedInCustomerId, loggedInUserRole);
        return paymentService.processWalletPayment(orderId, verifiedAmount, walletType, customerEmail, customerName);
    }

    @PostMapping("/process-emi")
    public PaymentEntity processEmiPayment(
            @RequestBody EmiPaymentRequest req,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(req.getOrderId(), req.getAmount(), loggedInCustomerId, loggedInUserRole);
        return paymentService.processEmiPayment(
                req.getOrderId(), verifiedAmount, req.getCardNumber(),
                req.getEmiTenure() != null ? req.getEmiTenure() : 3,
                req.getCustomerEmail(), req.getCustomerName());
    }

    @PostMapping("/assign-cod-transaction/{orderId}")
    public PaymentEntity assignCodTransaction(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        verifyOrderOwnershipAndResolveAmount(orderId, null, loggedInCustomerId, loggedInUserRole);
        return paymentService.assignCodTransaction(orderId);
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentDTO> getPaymentByOrder(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long requestingCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String requestingRole) {

        if (!"ADMIN".equalsIgnoreCase(requestingRole)) {
            try {
                OrderDTO order = orderService.getOrder(orderId);
                if (order == null || requestingCustomerId == null
                        || !requestingCustomerId.equals(order.getCustomerId())) {
                    log.warn("Blocked payment lookup for orderId={} — requester customerId={} does not own it",
                            orderId, requestingCustomerId);
                    return ResponseEntity.status(403).build();
                }
            } catch (Exception e) {
                log.error("Could not verify order ownership for orderId={}: {}", orderId, e.getMessage());
                return ResponseEntity.status(502).build();
            }
        }

        try {
            PaymentEntity entity = paymentService.getPaymentByOrderId(orderId);
            return ResponseEntity.ok(paymentMapper.toDTO(entity));
        } catch (Exception e) {
            log.info("No payment record yet for orderId={}: {}", orderId, e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping({"", "/all"})
    public List<PaymentDTO> getAllPayments(
            @RequestHeader(value = "X-User-Role", required = false) String requestingRole,
            jakarta.servlet.http.HttpServletRequest request) {
        String role = requestingRole != null ? requestingRole : request.getHeader("X-User-Role");
        if (role != null && !role.toUpperCase().contains("ADMIN")) {
            throw new UnauthorizedException("Admin role required to view all payments");
        }
        return paymentService.getAllPayments().stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    @PostMapping("/razorpay/create-order")
    public ResponseEntity<com.entitykart.monolith.service.RazorpayService.RazorpayOrderResponse> createRazorpayOrder(
            @RequestParam Long orderId,
            @RequestParam(required = false) Double amount,
            @RequestParam(required = false, defaultValue = "INR") String currency,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(orderId, amount, loggedInCustomerId, loggedInUserRole);
        var rzpOrder = razorpayService.createOrder(orderId, verifiedAmount, currency);
        paymentService.recordPaymentAttempt(orderId, verifiedAmount, rzpOrder.getOrderId(), currency, com.entitykart.monolith.entity.PaymentEntity.PaymentMode.RAZORPAY);
        return ResponseEntity.ok(rzpOrder);
    }

    @PostMapping("/razorpay/verify")
    public ResponseEntity<?> verifyRazorpayPayment(
            @RequestParam Long orderId,
            @RequestParam(required = false) Double amount,
            @RequestParam String razorpayOrderId,
            @RequestParam String razorpayPaymentId,
            @RequestParam String razorpaySignature,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) String customerName,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        Double verifiedAmount = verifyOrderOwnershipAndResolveAmount(orderId, amount, loggedInCustomerId, loggedInUserRole);
        boolean valid = razorpayService.verifyPaymentSignature(razorpayOrderId, razorpayPaymentId, razorpaySignature);
        if (!valid) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Invalid Razorpay payment signature"));
        }
        PaymentEntity entity = paymentService.processRazorpayPayment(
                orderId, verifiedAmount, razorpayOrderId, razorpayPaymentId, customerEmail, customerName);
        return ResponseEntity.ok(paymentMapper.toDTO(entity));
    }

    @PostMapping({"/razorpay/webhook", "/webhook"})
    public ResponseEntity<?> handleRazorpayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) {
        log.info("Incoming webhook request. Signature header present: {}, EventIdHeader: {}", (signature != null), eventId);
        return paymentService.handleRazorpayWebhook(rawPayload, signature, eventId);
    }
}
