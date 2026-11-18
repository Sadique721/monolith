package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.UserNotificationDTO;
import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.repository.NotificationRepository;
import com.entitykart.monolith.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// ─── USER-FACING NOTIFICATIONS (/api/notifications) ──────────────────────────
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
class UserNotificationController {

    private final NotificationRepository notificationRepository;
    private final com.entitykart.monolith.repository.UserRepository userRepository;
    private final com.entitykart.monolith.repository.OrderRepository orderRepository;
    private final com.entitykart.monolith.repository.OrderItemRepository orderItemRepository;
    private final com.entitykart.monolith.repository.ProductRepository productRepository;
    private final com.entitykart.monolith.repository.AddressRepository addressRepository;
    private final com.entitykart.monolith.repository.PaymentRepository paymentRepository;

    /** GET /api/notifications?userId=X — returns the user's notifications in frontend-friendly format with rich metadata */
    @GetMapping
    public ResponseEntity<List<UserNotificationDTO>> getMyNotifications(
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInRole) {

        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInRole);
        if (loggedInId == null && !isAdmin) {
            return ResponseEntity.ok(List.of());
        }
        if (userId != null && !userId.equals(loggedInId) && !isAdmin) {
            throw new com.entitykart.monolith.exception.UnauthorizedException("Unauthorized: cannot access another user's notifications");
        }
        Long targetId = (userId != null && isAdmin) ? userId : loggedInId;
        if (targetId == null) return ResponseEntity.ok(List.of());

        List<NotificationEntity> entities = notificationRepository
                .findByUserId(targetId)
                .stream()
                .sorted((a, b) -> {
                    if (b.getCreatedAt() == null) return -1;
                    if (a.getCreatedAt() == null) return 1;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                })
                .limit(50)
                .collect(Collectors.toList());

        List<UserNotificationDTO> dtos = entities.stream()
                .map(UserNotificationDTO::from)
                .peek(this::enrichNotificationDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    private void enrichNotificationDTO(UserNotificationDTO dto) {
        // Enrich user details for EVERY notification (Customer ID, Name, Email, Phone)
        if (dto.getUserId() != null && userRepository != null) {
            try {
                userRepository.findById(dto.getUserId()).ifPresent(u -> {
                    if (dto.getCustomerName() == null) {
                        dto.setCustomerName(u.getName() != null && !u.getName().isBlank() ? u.getName() : "Customer #" + u.getId());
                    }
                    if (dto.getCustomerEmail() == null) {
                        dto.setCustomerEmail(u.getEmail());
                    }
                    if (dto.getCustomerPhone() == null && u.getContactNum() != null) {
                        dto.setCustomerPhone(u.getContactNum());
                    }
                });
            } catch (Exception ignored) {}
        }

        if (dto.getOrderId() != null) {
            try {
                if (orderRepository != null) {
                    var orderOpt = orderRepository.findById(dto.getOrderId());
                    if (orderOpt.isPresent()) {
                        var order = orderOpt.get();
                        if (dto.getAmount() == null) {
                            dto.setAmount(order.getTotalAmount());
                        }
                        if (dto.getPaymentStatus() == null && order.getPaymentStatus() != null) {
                            dto.setPaymentStatus(order.getPaymentStatus().name());
                        }
                        // Resolve delivery address
                        if (dto.getDeliveryAddress() == null && order.getAddressId() != null && addressRepository != null) {
                            addressRepository.findById(order.getAddressId()).ifPresent(addr -> {
                                dto.setDeliveryAddress((addr.getFullName() != null && !addr.getFullName().isBlank() ? addr.getFullName() : "Customer")
                                        + ", " + addr.getStreetAddress() + ", " + addr.getCity() + ", " + addr.getState() + " - " + addr.getZipCode());
                            });
                        }
                        // Resolve order items
                        if ((dto.getItems() == null || dto.getItems().isEmpty()) && orderItemRepository != null) {
                            var items = orderItemRepository.findByOrderId(order.getOrderId());
                            if (items != null && !items.isEmpty()) {
                                List<UserNotificationDTO.NotificationItemDTO> itemDtos = new java.util.ArrayList<>();
                                for (var it : items) {
                                    UserNotificationDTO.NotificationItemDTO itemDto = new UserNotificationDTO.NotificationItemDTO();
                                    itemDto.setProductId(it.getProductId());
                                    itemDto.setQuantity(it.getQuantity());
                                    itemDto.setPrice(it.getPrice());
                                    itemDto.setSubtotal(it.getSubtotal() != null ? it.getSubtotal() : ((it.getPrice() != null ? it.getPrice() : 0.0) * (it.getQuantity() != null ? it.getQuantity() : 1)));
                                    itemDto.setProductName("Product #" + it.getProductId());
                                    if (it.getProductId() != null && productRepository != null) {
                                        productRepository.findById(it.getProductId()).ifPresent(prod -> {
                                            if (prod.getProductName() != null) itemDto.setProductName(prod.getProductName());
                                            if (prod.getBrand() != null) itemDto.setBrand(prod.getBrand());
                                            if (prod.getMainImageURL() != null) itemDto.setImageUrl(prod.getMainImageURL());
                                        });
                                    }
                                    itemDtos.add(itemDto);
                                }
                                dto.setItems(itemDtos);
                            }
                        }
                    }
                }
                // Check payment repository
                if (paymentRepository != null) {
                    paymentRepository.findByOrderId(dto.getOrderId()).ifPresent(pay -> {
                        if (dto.getPaymentMode() == null && pay.getPaymentMode() != null) {
                            dto.setPaymentMode(pay.getPaymentMode().name());
                        }
                        if (dto.getTransactionRef() == null && pay.getTransactionRef() != null) {
                            dto.setTransactionRef(pay.getTransactionRef());
                        }
                        if (pay.getGatewayResponseText() != null && !pay.getGatewayResponseText().isBlank()) {
                            dto.setFailureReason(pay.getGatewayResponseText());
                        }
                    });
                }
            } catch (Exception ignored) {}
        }
    }

    /** GET /api/notifications/unread-count?userId=X — badge count for bell icon */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInId) {

        Long targetId = userId != null ? userId : loggedInId;
        if (targetId == null) return ResponseEntity.ok(Map.of("count", 0L));

        long unread = notificationRepository.countByUserIdAndIsReadFalse(targetId);
        return ResponseEntity.ok(Map.of("count", unread));
    }

    /** POST /api/notifications/mark-all-read — marks all unread notifications as read */
    @PostMapping("/mark-all-read")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> markAllAsRead(
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInId) {

        Long targetId = userId != null ? userId : loggedInId;
        if (targetId == null) return ResponseEntity.ok(Map.of("updated", 0));

        List<NotificationEntity> list = notificationRepository.findByUserIdAndIsReadFalse(targetId);
        int count = 0;
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        for (NotificationEntity n : list) {
            n.setIsRead(true);
            n.setReadAt(now);
            notificationRepository.save(n);
            count++;
        }
        return ResponseEntity.ok(Map.of("updated", count, "message", "All notifications marked as read"));
    }

    /** POST /api/notifications/{id}/mark-read — marks a single notification as read */
    @PostMapping("/{id}/mark-read")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> markSingleAsRead(
            @PathVariable Long id,
            @RequestParam(required = false) Long userId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInId) {

        NotificationEntity n = notificationRepository.findById(id).orElse(null);
        if (n != null) {
            n.setIsRead(true);
            n.setReadAt(java.time.LocalDateTime.now());
            notificationRepository.save(n);
            return ResponseEntity.ok(Map.of("success", true, "notificationId", id));
        }
        return ResponseEntity.ok(Map.of("success", false, "message", "Notification not found"));
    }
}

// ─── ADMIN NOTIFICATIONS (/api/admin/notifications) ──────────────────────────
@RestController
@RequestMapping("/api/admin/notifications")
class NotificationController {

    private final NotificationService notificationService;
    private final com.entitykart.monolith.service.WhatsAppService whatsAppService;
    private final com.entitykart.monolith.repository.UserRepository userRepository;

    @org.springframework.beans.factory.annotation.Autowired
    public NotificationController(
            NotificationService notificationService,
            com.entitykart.monolith.service.WhatsAppService whatsAppService,
            com.entitykart.monolith.repository.UserRepository userRepository
    ) {
        this.notificationService = notificationService;
        this.whatsAppService = whatsAppService;
        this.userRepository = userRepository;
    }

    public NotificationController(
            NotificationService notificationService,
            com.entitykart.monolith.service.WhatsAppService whatsAppService
    ) {
        this(notificationService, whatsAppService, null);
    }

    @GetMapping
    public ResponseEntity<List<NotificationEntity>> getAll() {
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationEntity>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    @GetMapping("/failed")
    public ResponseEntity<List<NotificationEntity>> getFailed() {
        return ResponseEntity.ok(notificationService.getFailedNotifications());
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<Map<String, String>> retry(@PathVariable Long id) {
        notificationService.retryFailed(id);
        return ResponseEntity.ok(Map.of("message", "Retry attempted for notification: " + id));
    }

    @PostMapping("/welcome")
    public ResponseEntity<Map<String, String>> sendWelcome(
            @RequestParam Long userId,
            @RequestParam String email,
            @RequestParam String name,
            @RequestParam(required = false) String profilePicUrl,
            @RequestParam(required = false) String password) {
        notificationService.handleWelcome(userId, email, name, profilePicUrl, password);
        return ResponseEntity.ok(Map.of("message", "Welcome email triggered for " + email));
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.entitykart.monolith.service.JioSmsGatewayManager jioSmsGatewayManager;

    @GetMapping("/gateway-status")
    public ResponseEntity<Map<String, Object>> getGatewayStatus() {
        if (jioSmsGatewayManager != null) {
            return ResponseEntity.ok(jioSmsGatewayManager.getGatewayStatusReport());
        }
        return ResponseEntity.ok(Map.of("status", "Jio Gateway Manager not initialized"));
    }

    public ResponseEntity<Map<String, Object>> testSms(String phone, String message) {
        return testSms(phone, message, null);
    }

    @PostMapping("/test-sms")
    public ResponseEntity<Map<String, Object>> testSms(
            @RequestParam String phone,
            @RequestParam(defaultValue = "Test SMS from EntityKart Monolith") String message,
            @RequestParam(required = false) com.entitykart.monolith.model.SmsPurpose purpose) {
        if (purpose != null) {
            notificationService.sendSmsAlert(phone, message, purpose);
        } else {
            notificationService.sendSmsAlert(phone, message);
        }
        String activeTransport = (jioSmsGatewayManager != null)
                ? jioSmsGatewayManager.detectActiveTransport().name()
                : "UNKNOWN";

        return ResponseEntity.ok(Map.of(
                "success", true,
                "phone", phone,
                "message", message,
                "purpose", purpose != null ? purpose.name() : "AUTO_DETECTED",
                "activeTransport", activeTransport,
                "policy", "Jio Free SIM is Primary. Twilio is strictly restricted to OTP/Welcome only (blocked on Orders/Payments)."
        ));
    }

    @PostMapping("/test-whatsapp")
    public ResponseEntity<Map<String, Object>> testWhatsApp(
            @RequestParam String phone,
            @RequestParam(defaultValue = "🛍️ *EntityKart*: WhatsApp test notification!") String message) {
        boolean sent = whatsAppService.sendMessage(phone, message);
        String activeGateway = whatsAppService.isMetaConfigured()
                ? "Meta WhatsApp Cloud API (Graph API v20.0 - Official)"
                : "WhatsApp Gateway Microservice";
        return ResponseEntity.ok(Map.of(
                "success", sent,
                "phone", phone,
                "message", message,
                "gateway", activeGateway
        ));
    }

    @PostMapping("/send-otp")
    public ResponseEntity<Map<String, Object>> sendOtp(
            @RequestParam String phone,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "Valued Member") String name,
            @RequestParam(defaultValue = "849201") String otp,
            @RequestParam(defaultValue = "ALL") String channel,
            @RequestParam(defaultValue = "Security Verification") String purpose) {
        notificationService.sendOtpAlert(phone, email, name, otp, channel, purpose);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "phone", phone,
                "otp", otp,
                "channel", channel,
                "purpose", purpose,
                "message", "OTP dispatched via channel: " + channel
        ));
    }

    @PostMapping("/demo/all-14")
    public ResponseEntity<Map<String, Object>> triggerAll14Notifications(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "WHATSAPP") String channel) {
        Long demoOrderId = 90482L;

        // Dynamically resolve target user from database
        com.entitykart.monolith.entity.UserEntity targetUser = null;
        if (phone != null && !phone.isBlank()) {
            String clean = phone.replaceAll("[^0-9]", "");
            targetUser = userRepository.findAll().stream()
                    .filter(u -> u.getContactNum() != null && u.getContactNum().replaceAll("[^0-9]", "").endsWith(clean))
                    .findFirst().orElse(null);
        }
        if (targetUser == null && email != null && !email.isBlank()) {
            targetUser = userRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        }
        if (targetUser == null) {
            // Pick latest user in database dynamically
            targetUser = userRepository.findAll().stream()
                    .max(java.util.Comparator.comparing(com.entitykart.monolith.entity.UserEntity::getId))
                    .orElse(null);
        }

        if (targetUser == null) {
            targetUser = userRepository.findAll().stream()
                    .filter(u -> !"ADMIN".equalsIgnoreCase(u.getRole()))
                    .findFirst()
                    .orElse(null);
        }

        if (targetUser == null && (phone == null || phone.isBlank()) && (email == null || email.isBlank())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed: Target user cannot be resolved. Please provide email or phone."));
        }

        Long demoUserId = targetUser != null ? targetUser.getId() : 0L;
        String resolvedEmail = (email != null && !email.isBlank()) ? email : (targetUser != null ? targetUser.getEmail() : null);
        String resolvedName = (name != null && !name.isBlank()) ? name : (targetUser != null && targetUser.getName() != null ? targetUser.getName() : "Customer");
        String resolvedPhone = (phone != null && !phone.isBlank()) ? phone : (targetUser != null ? targetUser.getContactNum() : null);

        if (resolvedPhone == null || resolvedPhone.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed: Phone number is required for SMS/WhatsApp notification dispatch."));
        }

        String safeChannel = (channel != null && !channel.isBlank()) ? channel.toUpperCase() : "WHATSAPP";
        try {
            notificationService.setChannelOverride(safeChannel);
            notificationService.setTargetPhoneOverride(resolvedPhone);

            // 1. VIP Welcome
            notificationService.handleWelcome(demoUserId, resolvedEmail, resolvedName);
            // 2. Order Placed
            notificationService.handleOrderPlaced(demoOrderId, demoUserId, resolvedEmail, resolvedName, 4999.00);
            // 3. Warehouse Packing
            notificationService.handleWarehousePacking(demoOrderId, demoUserId, resolvedEmail, resolvedName, "WH-B904", "Bengaluru Central Fulfillment Hub (FC-BLR1)");
            // 4. Order Shipped
            notificationService.handleOrderShipped(demoOrderId, demoUserId, resolvedEmail, resolvedName, 4999.00);
            // 5. Out for Delivery
            notificationService.handleOutForDelivery(demoOrderId, demoUserId, resolvedEmail, resolvedName, "Rahul Verma", "+91 98765 43210", "6294");
            // 6. Order Delivered
            notificationService.handleOrderDelivered(demoOrderId, demoUserId, resolvedEmail, resolvedName, 4999.00);
            // 7. Payment Confirmed
            notificationService.handlePaymentSuccess(demoOrderId, demoUserId, resolvedEmail, resolvedName, "pay_Pz928472910EK", 4999.00);
            // 8. Payment Failed
            notificationService.handlePaymentFailed(demoOrderId, demoUserId, resolvedEmail, resolvedName);
            // 9. Order Cancelled
            notificationService.handleOrderCancelled(demoOrderId, demoUserId, resolvedEmail, resolvedName, 4999.00);
            // 10. Return Pickup Scheduled
            notificationService.handleReturnPickupScheduled(demoOrderId, demoUserId, resolvedEmail, resolvedName, "RMA-EK-84920", "Tomorrow (10:00 AM - 02:00 PM)", "Delhivery Reverse Logistics");
            // 11. Refund Credited
            notificationService.handleRefundCredited(demoOrderId, demoUserId, resolvedEmail, resolvedName, 4999.00, "UPI/9028472910/REF", "Google Pay UPI (Instant Reversal)");
            // 12. Security Verification OTP
            notificationService.sendOtpAlert(resolvedPhone, resolvedEmail, resolvedName, "849201", safeChannel, "Password Reset & Account Authentication");
            // 13. Security Login Audit
            notificationService.handleSecurityLoginAudit(demoUserId, resolvedEmail, resolvedName, "Windows 11 PC", "Chrome 128.0", "103.246.xx.xx", "Kolkata, West Bengal, India");
            // 14. Gemini AI Shopping Concierge
            notificationService.handleGeminiConcierge(demoUserId, resolvedEmail, resolvedName, resolvedPhone);
        } finally {
            notificationService.clearChannelOverride();
            notificationService.clearTargetPhoneOverride();
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "phone", resolvedPhone,
                "email", resolvedEmail,
                "name", resolvedName,
                "userId", demoUserId,
                "channel", safeChannel,
                "dispatchedCount", 14,
                "message", "All 14 Enterprise Notification Types successfully triggered via " + safeChannel + " channel!"
        ));
    }
}

