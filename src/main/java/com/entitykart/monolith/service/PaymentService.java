package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.request.PaymentRequest;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.PaymentWebhookEventEntity;
import com.entitykart.monolith.event.PaymentProcessedEvent;
import com.entitykart.monolith.repository.CartRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.repository.PaymentWebhookEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.authorize.Environment;
import net.authorize.api.contract.v1.*;
import net.authorize.api.controller.CreateTransactionController;
import net.authorize.api.controller.base.ApiOperationBase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentWebhookEventRepository paymentWebhookEventRepository;
    private final OrderService orderService;
    private final UserService userService;
    private final RazorpayService razorpayService;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final ObjectMapper objectMapper;
    private final com.entitykart.monolith.repository.OrderRepository orderRepository;

    @Value("${authorize.net.api-login-id:${authorize-net.api-login-id:89g9AHbvJ}}")
    private String apiLoginId;

    @Value("${authorize.net.transaction-key:${authorize-net.transaction-key:3d7G3BsP98qjbJ6r}}")
    private String transactionKey;

    @Value("${authorize.net.environment:${authorize-net.environment:sandbox}}")
    private String environment;

    @Value("${spring.profiles.active:prod}")
    private String activeProfile;

    public boolean isDevOrTestEnvironment() {
        return "dev".equalsIgnoreCase(activeProfile) || "test".equalsIgnoreCase(activeProfile) || "local".equalsIgnoreCase(activeProfile);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity checkAndCreateInitialPayment(PaymentRequest request) {
        paymentRepository.findByOrderId(request.getOrderId())
                .filter(p -> p.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS)
                .ifPresent(p -> {
                    throw new RuntimeException("Payment has already been successfully processed for order " + request.getOrderId());
                });

        PaymentEntity payment = paymentRepository.findByOrderId(request.getOrderId()).orElse(null);
        if (payment == null) {
            payment = new PaymentEntity();
            payment.setOrderId(request.getOrderId());
            payment.setAmount(request.getAmount());
            payment.setPaymentMode(PaymentEntity.PaymentMode.CARD);
            payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
            payment = paymentRepository.save(payment);
        }
        return payment;
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity updatePaymentStatusAndPublish(Long paymentId, PaymentEntity.PaymentStatus status, String transId, String responseText, String customerEmail, String customerName) {
        PaymentEntity payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment record not found: " + paymentId));
        payment.transitionTo(status);
        payment.setGatewayTransactionId(transId);
        payment.setTransactionRef(transId != null ? transId : "REF_" + System.currentTimeMillis());
        payment.setPaymentDate(LocalDateTime.now());
        payment.setGatewayResponseText(responseText);

        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity processCardPayment(PaymentRequest request) {
        boolean isMockCandidate = "test".equalsIgnoreCase(environment)
                || "mock".equalsIgnoreCase(environment)
                || apiLoginId == null
                || apiLoginId.contains("dummy");

        PaymentEntity payment = checkAndCreateInitialPayment(request);
        if (payment.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
            return payment;
        }

        if (isMockCandidate) {
            if (isDevOrTestEnvironment()) {
                log.warn("Non-production environment ({}): Simulating approved card payment for order {}", activeProfile, request.getOrderId());
                payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);
                return updatePaymentStatusAndPublish(payment.getPaymentId(),
                        PaymentEntity.PaymentStatus.SUCCESS,
                        "MOCK_CARD_" + System.currentTimeMillis(),
                        "Simulated Approved",
                        request.getCustomerEmail(),
                        request.getCustomerName());
            } else {
                log.error("SECURITY VIOLATION: Mock card payment attempted in production profile '{}'", activeProfile);
                throw new IllegalStateException("Card gateway error: Mock simulation is prohibited in production");
            }
        }

        configureAuthorizeNet();

        MerchantAuthenticationType merchantAuth = new MerchantAuthenticationType();
        merchantAuth.setName(apiLoginId);
        merchantAuth.setTransactionKey(transactionKey);
        ApiOperationBase.setMerchantAuthentication(merchantAuth);

        CreditCardType creditCard = new CreditCardType();
        creditCard.setCardNumber(request.getCardNumber().replaceAll("\\s", ""));
        creditCard.setExpirationDate(formatExpiry(request.getExpiryMonth(), request.getExpiryYear()));
        creditCard.setCardCode(request.getCvv());

        PaymentType paymentType = new PaymentType();
        paymentType.setCreditCard(creditCard);

        TransactionRequestType txnRequest = new TransactionRequestType();
        txnRequest.setTransactionType(TransactionTypeEnum.AUTH_CAPTURE_TRANSACTION.value());
        txnRequest.setPayment(paymentType);
        txnRequest.setAmount(BigDecimal.valueOf(request.getAmount()));

        CreateTransactionRequest apiRequest = new CreateTransactionRequest();
        apiRequest.setMerchantAuthentication(merchantAuth);
        apiRequest.setTransactionRequest(txnRequest);

        CreateTransactionController controller = new CreateTransactionController(apiRequest);
        controller.execute();

        CreateTransactionResponse response = controller.getApiResponse();

        PaymentEntity.PaymentStatus finalStatus = PaymentEntity.PaymentStatus.FAILED;
        String transId = null;
        String responseText = "Gateway error";

        if (response != null && response.getMessages().getResultCode() == MessageTypeEnum.OK) {
            TransactionResponse result = response.getTransactionResponse();
            if (result != null && result.getMessages() != null) {
                finalStatus = PaymentEntity.PaymentStatus.SUCCESS;
                transId = result.getTransId();
                responseText = result.getMessages().getMessage().get(0).getDescription();
            } else if (result != null && result.getErrors() != null && !result.getErrors().getError().isEmpty()) {
                responseText = result.getErrors().getError().get(0).getErrorText();
            }
        } else {
            responseText = getGatewayFailureMessage(response);
        }

        return updatePaymentStatusAndPublish(payment.getPaymentId(), finalStatus, transId, responseText, request.getCustomerEmail(), request.getCustomerName());
    }

    @Transactional
    public PaymentEntity processOfflinePayment(Long orderId, Double amount, String paymentMode) {
        return processOfflinePayment(orderId, amount, paymentMode, null, null);
    }

    @Transactional
    public PaymentEntity processOfflinePayment(Long orderId, Double amount, String paymentMode,
                                                String customerEmail, String customerName) {
        if (!"REFUND".equalsIgnoreCase(paymentMode)) {
            paymentRepository.findByOrderId(orderId)
                    .filter(p -> p.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS)
                    .ifPresent(p -> {
                        throw new RuntimeException("Payment has already been successfully processed for order " + orderId);
                    });
        }

        PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            return p;
        });

        payment.setAmount(amount);
        payment.setPaymentMode(PaymentEntity.PaymentMode.valueOf(paymentMode.toUpperCase()));

        String prefix;
        switch (paymentMode.toUpperCase()) {
            case "UPI":         prefix = "UPI_";  break;
            case "NET_BANKING": prefix = "NB_";   break;
            case "WALLET":      prefix = "WLT_";  break;
            case "EMI":         prefix = "EMI_";  break;
            case "COD":         prefix = "COD_PENDING_" + orderId + "_"; break;
            case "REFUND":      prefix = "REF_";  break;
            default:            prefix = "OFFLINE_"; break;
        }
        payment.setTransactionRef(prefix + System.currentTimeMillis());

        if ("COD".equalsIgnoreCase(paymentMode)) {
            payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
            payment.setGatewayResponseText("Cash on Delivery chosen — Payment pending delivery");
        } else if ("REFUND".equalsIgnoreCase(paymentMode)) {
            payment.setPaymentStatus(PaymentEntity.PaymentStatus.REFUNDED);
            payment.setPaymentDate(LocalDateTime.now());
            payment.setGatewayResponseText("Refund issued");
        } else {
            // Online unconfirmed payment: must remain PENDING until gateway confirmation
            payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
            payment.setGatewayResponseText("Payment initiated via " + paymentMode + " — Awaiting gateway confirmation");
        }

        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional
    public PaymentEntity processNetBankingPayment(Long orderId, Double amount, String bankName,
                                                   String customerEmail, String customerName) {
        paymentRepository.findByOrderId(orderId)
                .filter(p -> p.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS)
                .ifPresent(p -> {
                    throw new RuntimeException("Payment has already been successfully processed for order " + orderId);
                });

        PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            return p;
        });

        payment.setAmount(amount);
        payment.setPaymentMode(PaymentEntity.PaymentMode.NET_BANKING);
        payment.setTransactionRef("NB_" + (bankName != null ? bankName.toUpperCase() : "BANK") + "_" + System.currentTimeMillis());
        payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        payment.setGatewayResponseText("Net Banking payment initiated via " + bankName + " — Awaiting gateway confirmation");
        log.info("Net Banking payment initiated for order {} via bank {}", orderId, bankName);
        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional
    public PaymentEntity processWalletPayment(Long orderId, Double amount, String walletType,
                                               String customerEmail, String customerName) {
        paymentRepository.findByOrderId(orderId)
                .filter(p -> p.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS)
                .ifPresent(p -> {
                    throw new RuntimeException("Payment has already been successfully processed for order " + orderId);
                });

        PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            return p;
        });

        payment.setAmount(amount);
        payment.setPaymentMode(PaymentEntity.PaymentMode.WALLET);
        payment.setTransactionRef("WLT_" + (walletType != null ? walletType.toUpperCase() : "WALLET") + "_" + System.currentTimeMillis());
        payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        payment.setGatewayResponseText("Wallet payment initiated via " + walletType + " — Awaiting gateway confirmation");
        log.info("Wallet payment initiated for order {} via {}", orderId, walletType);
        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional
    public PaymentEntity processEmiPayment(Long orderId, Double amount, String cardNumber,
                                            Integer emiTenure, String customerEmail, String customerName) {
        paymentRepository.findByOrderId(orderId)
                .filter(p -> p.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS)
                .ifPresent(p -> {
                    throw new RuntimeException("Payment has already been successfully processed for order " + orderId);
                });

        PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            return p;
        });

        payment.setAmount(amount);
        payment.setPaymentMode(PaymentEntity.PaymentMode.EMI);
        payment.setTransactionRef("EMI_" + emiTenure + "M_" + System.currentTimeMillis());
        payment.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        payment.setGatewayResponseText("EMI payment initiated — " + emiTenure + " months tenure — Awaiting gateway confirmation");
        log.info("EMI payment initiated for order {} with {} month tenure", orderId, emiTenure);
        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity recordPaymentAttempt(Long orderId, Double amount, String gatewayOrderId, String currency, PaymentEntity.PaymentMode mode) {
        Integer maxAttempt = paymentRepository.findMaxAttemptNumberByOrderId(orderId);
        int nextAttempt = (maxAttempt != null ? maxAttempt : 0) + 1;

        PaymentEntity attempt = new PaymentEntity();
        attempt.setOrderId(orderId);
        attempt.setAttemptNumber(nextAttempt);
        attempt.setAmount(amount);
        attempt.setExpectedAmount(amount);
        attempt.setGatewayOrderId(gatewayOrderId);
        attempt.setTransactionRef(gatewayOrderId != null ? gatewayOrderId : "REF_" + System.currentTimeMillis());
        attempt.setCurrency(currency != null ? currency : "INR");
        attempt.setPaymentMode(mode);
        attempt.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
        attempt.setPaymentDate(LocalDateTime.now());
        log.info("Recorded payment attempt #{} for orderId={} gatewayOrderId={}", nextAttempt, orderId, gatewayOrderId);
        return paymentRepository.save(attempt);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity processRazorpayPayment(Long orderId, Double amount, String razorpayOrderId, String razorpayPaymentId,
                                                String customerEmail, String customerName) {
        Optional<PaymentEntity> attemptOpt = paymentRepository.findByOrderId(orderId);
        if (attemptOpt.isEmpty() && razorpayOrderId != null) {
            attemptOpt = paymentRepository.findByGatewayOrderId(razorpayOrderId);
        }

        if (attemptOpt.isPresent() && attemptOpt.get().getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
            log.info("Idempotent verify: Payment for order {} has already been successfully processed", orderId);
            return attemptOpt.get();
        }

        PaymentEntity payment = attemptOpt.orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            p.setAttemptNumber(1);
            p.setExpectedAmount(amount);
            return p;
        });

        payment.setAmount(amount);
        payment.setCapturedAmount(amount);
        payment.setPaymentMode(PaymentEntity.PaymentMode.RAZORPAY);
        payment.setGatewayTransactionId(razorpayPaymentId);
        payment.setGatewayOrderId(razorpayOrderId);
        payment.setTransactionRef(razorpayOrderId != null ? razorpayOrderId : "RZP_" + System.currentTimeMillis());
        payment.setCurrency("INR");
        payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setGatewayResponseText("Razorpay Payment ID: " + razorpayPaymentId + " verified successfully");

        log.info("Razorpay payment recorded as SUCCESS for order {}: paymentId={}", orderId, razorpayPaymentId);
        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<?> handleRazorpayWebhook(String rawPayload, String signature, String eventIdHeader) {
        log.info("Received Razorpay webhook request. Signature: {}, EventIdHeader: {}", signature, eventIdHeader);

        if (signature == null || signature.isBlank()) {
            log.warn("Webhook rejected: Missing X-Razorpay-Signature header");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Missing webhook signature"));
        }

        if (!razorpayService.verifyWebhookSignature(rawPayload, signature)) {
            log.warn("Webhook rejected: Invalid HMAC signature");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Invalid webhook signature"));
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            log.error("Failed to parse webhook JSON payload: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Malformed webhook JSON"));
        }

        String eventType = root.path("event").asText("");
        JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
        JsonNode orderEntity = root.path("payload").path("order").path("entity");

        String gatewayPaymentId = paymentEntity.has("id") ? paymentEntity.path("id").asText(null) : null;
        String gatewayOrderId = paymentEntity.has("order_id") ? paymentEntity.path("order_id").asText(null)
                : (orderEntity.has("id") ? orderEntity.path("id").asText(null) : null);

        String resolvedEventId = (eventIdHeader != null && !eventIdHeader.isBlank())
                ? eventIdHeader
                : (root.has("id") && !root.path("id").asText().isBlank())
                ? root.path("id").asText()
                : (eventType + "_" + (gatewayPaymentId != null ? gatewayPaymentId : (gatewayOrderId != null ? gatewayOrderId : UUID.randomUUID().toString())));

        if (paymentWebhookEventRepository.existsById(resolvedEventId)) {
            log.info("DUPLICATE WEBHOOK: Event ID {} already processed. Skipping.", resolvedEventId);
            return ResponseEntity.ok(Map.of("status", "DUPLICATE_IGNORED", "eventId", resolvedEventId));
        }

        Long resolvedOrderId = null;
        if (paymentEntity.has("notes") && paymentEntity.path("notes").has("orderId")) {
            try {
                resolvedOrderId = paymentEntity.path("notes").path("orderId").asLong();
            } catch (Exception ignored) {}
        }
        if (resolvedOrderId == null && orderEntity.has("receipt")) {
            String receipt = orderEntity.path("receipt").asText("");
            Matcher m = Pattern.compile("order_rcptid_(\\d+)").matcher(receipt);
            if (m.find()) {
                try {
                    resolvedOrderId = Long.parseLong(m.group(1));
                } catch (Exception ignored) {}
            }
        }
        if (resolvedOrderId == null && gatewayOrderId != null) {
            Optional<PaymentEntity> p = paymentRepository.findByGatewayOrderId(gatewayOrderId);
            if (p.isEmpty()) {
                p = paymentRepository.findByTransactionRef(gatewayOrderId);
            }
            if (p.isPresent()) {
                resolvedOrderId = p.get().getOrderId();
            }
        }
        if (resolvedOrderId == null && gatewayPaymentId != null) {
            Optional<PaymentEntity> p = paymentRepository.findByGatewayTransactionId(gatewayPaymentId);
            if (p.isPresent()) {
                resolvedOrderId = p.get().getOrderId();
            }
        }

        final Long finalOrderId = resolvedOrderId;
        String webhookStatus = "PROCESSED";
        if ("payment.captured".equalsIgnoreCase(eventType) || "order.paid".equalsIgnoreCase(eventType)) {
            long amountInPaise = paymentEntity.has("amount") ? paymentEntity.path("amount").asLong() : 0L;
            String currency = paymentEntity.has("currency") ? paymentEntity.path("currency").asText("INR") : "INR";
            Double amountInRupees = amountInPaise / 100.0;
            String email = paymentEntity.has("email") ? paymentEntity.path("email").asText(null) : null;
            String name = paymentEntity.has("contact") ? paymentEntity.path("contact").asText(null) : null;

            if (finalOrderId != null && orderRepository != null) {
                Optional<OrderEntity> orderOpt = orderRepository.findById(finalOrderId);
                if (orderOpt.isPresent()) {
                    OrderEntity order = orderOpt.get();
                    long expectedPaise = Math.round(order.getTotalAmount() * 100);
                    if (amountInPaise != expectedPaise || !"INR".equalsIgnoreCase(currency)) {
                        log.error("PAYMENT INTEGRITY VIOLATION: Order #{} expected {} paise ({}), but webhook received {} paise ({})",
                                finalOrderId, expectedPaise, "INR", amountInPaise, currency);
                        PaymentWebhookEventEntity tamperRecord = PaymentWebhookEventEntity.builder()
                                .eventId(resolvedEventId)
                                .eventType(eventType)
                                .gatewayPaymentId(gatewayPaymentId)
                                .gatewayOrderId(gatewayOrderId)
                                .orderId(finalOrderId)
                                .payload(rawPayload)
                                .status("TAMPER_DETECTED")
                                .receivedAt(LocalDateTime.now())
                                .processedAt(LocalDateTime.now())
                                .build();
                        paymentWebhookEventRepository.save(tamperRecord);
                        return ResponseEntity.badRequest().body(Map.of("error", "Amount or currency tampering detected"));
                    }

                    // Late payment webhook handling: If order is already CANCELLED, capture payment and auto-refund
                    if (order.getOrderStatus() == OrderEntity.OrderStatus.CANCELLED) {
                        log.warn("LATE WEBHOOK: Order #{} is CANCELLED. Capturing payment and enrolling auto-refund task.", finalOrderId);
                        PaymentEntity payment = (gatewayOrderId != null)
                                ? paymentRepository.findByGatewayOrderId(gatewayOrderId).orElse(null)
                                : null;
                        if (payment == null) {
                            payment = paymentRepository.findByOrderId(finalOrderId).orElseGet(() -> {
                                PaymentEntity p = new PaymentEntity();
                                p.setOrderId(finalOrderId);
                                return p;
                            });
                        }

                        payment.setAmount(amountInRupees);
                        payment.setCapturedAmount(amountInRupees);
                        payment.setPaymentMode(PaymentEntity.PaymentMode.RAZORPAY);
                        payment.setGatewayTransactionId(gatewayPaymentId);
                        payment.setGatewayOrderId(gatewayOrderId);
                        payment.setCurrency("INR");
                        payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);
                        payment.setPaymentDate(LocalDateTime.now());
                        payment.setGatewayResponseText("Late captured payment on cancelled order");
                        paymentRepository.save(payment);

                        orderRepository.updatePaymentStatus(finalOrderId, OrderEntity.PaymentStatus.REFUND_PENDING, LocalDateTime.now());
                        orderService.enrollRefundOutboxTask(order, "LATE_PAYMENT_ON_CANCELLED_ORDER");

                        PaymentWebhookEventEntity lateRecord = PaymentWebhookEventEntity.builder()
                                .eventId(resolvedEventId)
                                .eventType(eventType)
                                .gatewayPaymentId(gatewayPaymentId)
                                .gatewayOrderId(gatewayOrderId)
                                .orderId(finalOrderId)
                                .payload(rawPayload)
                                .status("PROCESSED_LATE_AUTO_REFUND")
                                .receivedAt(LocalDateTime.now())
                                .processedAt(LocalDateTime.now())
                                .build();
                        paymentWebhookEventRepository.save(lateRecord);

                        return ResponseEntity.ok(Map.of("status", "SUCCESS", "action", "AUTO_REFUND_ENROLLED", "eventId", resolvedEventId));
                    }
                }
            }

            processVerifiedWebhookPayment(finalOrderId, gatewayOrderId, gatewayPaymentId, amountInRupees, email, name);
        } else if ("payment.failed".equalsIgnoreCase(eventType)) {
            String reason = paymentEntity.path("error_description").asText("Payment failed at gateway");
            boolean ignoredLate = processFailedWebhookPayment(finalOrderId, gatewayOrderId, gatewayPaymentId, reason);
            if (ignoredLate) {
                webhookStatus = "IGNORED_ALREADY_SUCCESS";
            } else {
                webhookStatus = "PROCESSED_FAILED";
            }
        } else {
            webhookStatus = "UNHANDLED_EVENT";
            log.info("Unhandled webhook event type: {}", eventType);
        }

        PaymentWebhookEventEntity eventRecord = PaymentWebhookEventEntity.builder()
                .eventId(resolvedEventId)
                .eventType(eventType)
                .gatewayPaymentId(gatewayPaymentId)
                .gatewayOrderId(gatewayOrderId)
                .orderId(finalOrderId)
                .payload(rawPayload)
                .status(webhookStatus)
                .receivedAt(LocalDateTime.now())
                .processedAt(LocalDateTime.now())
                .build();
        paymentWebhookEventRepository.save(eventRecord);

        return ResponseEntity.ok(Map.of("status", "SUCCESS", "eventId", resolvedEventId, "webhookStatus", webhookStatus));
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentEntity processVerifiedWebhookPayment(Long orderId, String gatewayOrderId, String gatewayPaymentId,
                                                        Double amount, String customerEmail, String customerName) {
        if (orderId == null) {
            log.warn("Cannot process webhook payment: orderId is null");
            return null;
        }

        Optional<PaymentEntity> existingOpt = paymentRepository.findByOrderId(orderId);
        if (existingOpt.isEmpty() && gatewayOrderId != null) {
            existingOpt = paymentRepository.findByGatewayOrderId(gatewayOrderId);
        }

        if (existingOpt.isPresent() && existingOpt.get().getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
            log.info("Idempotent webhook: orderId={} attempt is already in SUCCESS status. Skipping duplicate processing.", orderId);
            return existingOpt.get();
        }

        PaymentEntity payment = existingOpt.orElseGet(() -> {
            PaymentEntity p = new PaymentEntity();
            p.setOrderId(orderId);
            p.setAttemptNumber(1);
            p.setExpectedAmount(amount != null ? amount : 0.0);
            return p;
        });

        if (amount != null && amount > 0.0) {
            payment.setAmount(amount);
            payment.setCapturedAmount(amount);
        }
        payment.setPaymentMode(PaymentEntity.PaymentMode.RAZORPAY);
        payment.setGatewayTransactionId(gatewayPaymentId);
        payment.setGatewayOrderId(gatewayOrderId);
        payment.setTransactionRef(gatewayOrderId != null ? gatewayOrderId : "RZP_" + System.currentTimeMillis());
        payment.setCurrency("INR");
        payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setGatewayResponseText("Verified via Razorpay webhook");

        return saveAndPublish(payment, customerEmail, customerName);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean processFailedWebhookPayment(Long orderId, String gatewayOrderId, String gatewayPaymentId, String reason) {
        if (orderId == null) {
            return false;
        }

        Optional<PaymentEntity> existingOpt = paymentRepository.findByOrderId(orderId);
        if (existingOpt.isPresent()) {
            PaymentEntity payment = existingOpt.get();
            // Critical security check: Never overwrite SUCCESS with FAILED
            if (payment.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
                log.warn("PROTECTED LATE WEBHOOK: Order #{} is already marked SUCCESS. Delayed payment.failed webhook ignored.", orderId);
                return true; // ignoredLate = true
            }

            payment.transitionTo(PaymentEntity.PaymentStatus.FAILED);
            payment.setGatewayTransactionId(gatewayPaymentId);
            payment.setGatewayResponseText(reason);
            paymentRepository.save(payment);
            orderService.updatePaymentStatus(orderId, "FAILED");
            log.info("Marked payment as FAILED for order #{} following gateway webhook", orderId);
            return false;
        }
        return false;
    }

    @Transactional
    public PaymentEntity assignCodTransaction(Long orderId) {
        PaymentEntity payment = paymentRepository.findByOrderId(orderId)
                .orElseGet(() -> {
                    PaymentEntity p = new PaymentEntity();
                    p.setOrderId(orderId);
                    p.setPaymentMode(PaymentEntity.PaymentMode.COD);
                    return p;
                });

        if (payment.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
            log.info("COD transaction already marked SUCCESS for order: {}", orderId);
            return payment;
        }

        payment.setTransactionRef("COD_DELIVERED_" + orderId + "_" + System.currentTimeMillis());
        payment.transitionTo(PaymentEntity.PaymentStatus.SUCCESS);
        payment.setPaymentDate(LocalDateTime.now());
        payment.setGatewayResponseText("COD collected on delivery");

        PaymentEntity saved = paymentRepository.save(payment);
        orderService.updatePaymentStatus(orderId, "PAID");
        log.info("COD transaction assigned for delivered order: {}", orderId);
        return saved;
    }

    @Transactional(readOnly = true)
    public PaymentEntity getPaymentByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
    }

    @Transactional(readOnly = true)
    public List<PaymentEntity> getAllPayments() {
        return paymentRepository.findAll(
                org.springframework.data.domain.PageRequest.of(0, 500))
                .getContent();
    }

    private PaymentEntity saveAndPublish(PaymentEntity payment, String customerEmail, String customerName) {
        PaymentEntity saved = paymentRepository.save(payment);

        String resolvedEmail = customerEmail;
        String resolvedName = customerName;
        Long resolvedCustomerId = null;
        try {
            OrderDTO order = orderService.getOrder(saved.getOrderId());
            if (order != null && order.getCustomerId() != null) {
                resolvedCustomerId = order.getCustomerId();
                UserDTO userInfo = userService.getUserById(order.getCustomerId());
                if (userInfo != null && userInfo.getEmail() != null && !userInfo.getEmail().isBlank()) {
                    resolvedEmail = userInfo.getEmail();
                    resolvedName = userInfo.getName() != null ? userInfo.getName() : resolvedName;
                }
            }
        } catch (Exception e) {
            log.warn("Could not resolve customer details: {}, falling back to caller-supplied values", e.getMessage());
        }

        PaymentProcessedEvent event = new PaymentProcessedEvent();
        event.setOrderId(saved.getOrderId());
        event.setCustomerId(resolvedCustomerId);
        event.setStatus(saved.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS ? "SUCCESS" : "FAILED");
        event.setTransactionRef(saved.getTransactionRef());
        event.setCustomerEmail(resolvedEmail);
        event.setCustomerName(resolvedName);
        event.setAmount(saved.getAmount());

        if (saved.getPaymentStatus() == PaymentEntity.PaymentStatus.SUCCESS) {
            orderService.updatePaymentStatus(saved.getOrderId(), "PAID");
            cleanupCustomerCartForOrder(saved.getOrderId(), resolvedCustomerId);
        } else if (saved.getPaymentStatus() == PaymentEntity.PaymentStatus.FAILED) {
            orderService.updatePaymentStatus(saved.getOrderId(), "FAILED");
        } else if (saved.getPaymentStatus() == PaymentEntity.PaymentStatus.REFUNDED) {
            orderService.updatePaymentStatus(saved.getOrderId(), "REFUNDED");
        }

        try {
            eventPublisher.publishEvent(event);
            log.info("Published payment-events successfully for order: {}", saved.getOrderId());
        } catch (Exception e) {
            log.error("Failed to publish payment-events: {}", e.getMessage());
        }


        return saved;
    }

    private void cleanupCustomerCartForOrder(Long orderId, Long customerId) {
        try {
            if (customerId == null && orderId != null) {
                OrderDTO o = orderService.getOrder(orderId);
                if (o != null) {
                    customerId = o.getCustomerId();
                }
            }
            if (customerId != null && orderId != null) {
                List<com.entitykart.monolith.entity.OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
                if (items != null && !items.isEmpty()) {
                    for (com.entitykart.monolith.entity.OrderItemEntity item : items) {
                        if (item.getProductId() != null) {
                            cartRepository.deleteByCustomerIdAndProductId(customerId, item.getProductId());
                        }
                    }
                    log.info("Successfully cleaned up {} cart items for customer {} after successful payment for order {}",
                            items.size(), customerId, orderId);
                }
            }
        } catch (Exception e) {
            log.warn("Non-fatal cart cleanup warning for order {}: {}", orderId, e.getMessage());
        }
    }

    private void configureAuthorizeNet() {
        if ("production".equalsIgnoreCase(environment)) {
            ApiOperationBase.setEnvironment(Environment.PRODUCTION);
        } else {
            ApiOperationBase.setEnvironment(Environment.SANDBOX);
        }
    }

    private String getGatewayFailureMessage(CreateTransactionResponse response) {
        if (response != null && response.getMessages() != null && !response.getMessages().getMessage().isEmpty()) {
            return response.getMessages().getMessage().get(0).getText();
        }
        return "Gateway error";
    }

    private String formatExpiry(String expiryMonth, String expiryYear) {
        if (expiryMonth == null || expiryYear == null) {
            return "2029-12";
        }
        String month = expiryMonth.length() == 1 ? "0" + expiryMonth : expiryMonth;
        String year = expiryYear.length() == 2 ? "20" + expiryYear : expiryYear;
        return year + "-" + month;
    }
}
