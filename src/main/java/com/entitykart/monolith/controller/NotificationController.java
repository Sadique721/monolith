package com.entitykart.monolith.controller;

import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// ─── ADMIN NOTIFICATIONS (/api/admin/notifications) ──────────────────────────
@RestController
@RequestMapping("/api/admin/notifications")
public class NotificationController {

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

