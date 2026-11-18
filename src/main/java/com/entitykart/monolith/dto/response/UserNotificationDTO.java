package com.entitykart.monolith.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.entitykart.monolith.entity.NotificationEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Getter
@Setter
public class UserNotificationDTO {

    private Long notificationId;
    private Long userId;
    private String title;
    private String message;
    private String notificationType;
    private LocalDateTime createdAt;

    @lombok.Getter(lombok.AccessLevel.NONE)
    @lombok.Setter(lombok.AccessLevel.NONE)
    private boolean isRead;

    @JsonProperty("isRead")
    public boolean getIsRead() {
        return isRead;
    }

    @JsonProperty("isRead")
    public void setIsRead(boolean isRead) {
        this.isRead = isRead;
    }

    @JsonProperty("read")
    public boolean getRead() {
        return isRead;
    }

    @JsonProperty("read")
    public void setRead(boolean read) {
        this.isRead = read;
    }

    // ─── Rich Metadata Fields for Universal Details Pop-up Modal ─────────────
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private Long orderId;
    private Double amount;
    private String paymentStatus;
    private String paymentMode;
    private String transactionRef;
    private String failureReason;
    private String deliveryAddress;
    private List<NotificationItemDTO> items = new ArrayList<>();
    private String summary;
    private List<StructuredPointDTO> structuredPoints = new ArrayList<>();
    private String actionUrl;
    private String actionLabel;

    @Getter
    @Setter
    public static class NotificationItemDTO {
        private Long productId;
        private String productName;
        private String brand;
        private String imageUrl;
        private Integer quantity;
        private Double price;
        private Double subtotal;
    }

    @Getter
    @Setter
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class StructuredPointDTO {
        private String title;
        private String description;
        private String tag;
    }

    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("(?:Order\\s*#(?:EK-)?|#EK-)(\\d+)", Pattern.CASE_INSENSITIVE);

    public static String cleanMessageText(String raw) {
        if (raw == null) return "";
        // 1. Completely remove style and script blocks and HTML comments
        String clean = raw.replaceAll("(?is)<style[^>]*>.*?</style>", " ");
        clean = clean.replaceAll("(?is)<script[^>]*>.*?</script>", " ");
        clean = clean.replaceAll("(?is)<!--.*?-->", " ");
        // 2. Strip all HTML tags
        clean = clean.replaceAll("<[^>]+>", " ");
        // 3. Decode common HTML entities
        clean = clean.replace("&nbsp;", " ")
                     .replace("&amp;", "&")
                     .replace("&lt;", "<")
                     .replace("&gt;", ">")
                     .replace("&quot;", "\"")
                     .replace("&#39;", "'");
        // 4. Normalize consecutive whitespaces
        clean = clean.replaceAll("\\s+", " ").trim();
        return clean;
    }

    public static UserNotificationDTO from(NotificationEntity n) {
        UserNotificationDTO dto = new UserNotificationDTO();
        dto.setNotificationId(n.getNotificationId());
        dto.setUserId(n.getUserId());
        dto.setTitle(n.getSubject());

        String cleanedMsg = cleanMessageText(n.getMessage());
        dto.setMessage(cleanedMsg);
        dto.setNotificationType(n.getType() != null ? n.getType().name() : "SYSTEM");
        dto.setIsRead(Boolean.TRUE.equals(n.getIsRead()));
        dto.setCreatedAt(n.getCreatedAt());

        // Hydrate persisted metadata
        dto.setOrderId(n.getOrderId());
        dto.setAmount(n.getAmount());
        dto.setPaymentMode(n.getPaymentMethod());
        dto.setTransactionRef(n.getTransactionRef());

        // Regex fallback for order ID from subject if orderId column is null
        if (dto.getOrderId() == null && n.getSubject() != null) {
            Matcher m = ORDER_ID_PATTERN.matcher(n.getSubject());
            if (m.find()) {
                try {
                    dto.setOrderId(Long.parseLong(m.group(1)));
                } catch (Exception ignored) {}
            }
        }

        // Configure default action buttons & status based on type
        NotificationEntity.NotificationType type = n.getType();
        if (type != null) {
            switch (type) {
                case PAYMENT_FAILED:
                    dto.setPaymentStatus("FAILED");
                    if (dto.getFailureReason() == null) {
                        dto.setFailureReason("Transaction could not be completed by issuing bank or payment gateway session expired. Selected items reserved in cart for 60 minutes.");
                    }
                    if (dto.getPaymentMode() == null) {
                        dto.setPaymentMode("UPI / Card / NetBanking");
                    }
                    dto.setActionUrl("/checkout");
                    dto.setActionLabel("Retry Payment / Go to Checkout");
                    break;
                case PAYMENT_SUCCESS:
                    dto.setPaymentStatus("SUCCESS");
                    if (dto.getPaymentMode() == null) {
                        dto.setPaymentMode("Online Payment (Verified)");
                    }
                    dto.setActionUrl("/orders");
                    dto.setActionLabel("View Order Details");
                    break;
                case ORDER_PLACED:
                case ORDER_CONFIRMED:
                case ORDER_SHIPPED:
                case ORDER_DELIVERED:
                case ORDER_CANCELLED:
                    dto.setActionUrl("/orders");
                    dto.setActionLabel("See More / View Complete Order Tracking →");
                    break;
                case RETURN_REQUESTED:
                case RETURN_APPROVED:
                case RETURN_REJECTED:
                case REFUND_PROCESSED:
                    dto.setActionUrl("/returns");
                    dto.setActionLabel("View Returns & Refunds");
                    break;
                case PASSWORD_RESET:
                case SECURITY_ALERT:
                    dto.setActionUrl("/profile");
                    dto.setActionLabel("Manage Security in Profile");
                    break;
                case WELCOME:
                    dto.setActionUrl("/products");
                    dto.setActionLabel("Start Shopping");
                    break;
                case CART:
                    dto.setActionUrl("/cart");
                    dto.setActionLabel("Go to Cart");
                    break;
                case WISHLIST:
                    dto.setActionUrl("/wishlist");
                    dto.setActionLabel("Go to Wishlist");
                    break;
                default:
                    dto.setActionUrl("/products");
                    dto.setActionLabel("Explore Products");
                    break;
            }
        }

        populateStructuredDetails(dto, n);
        return dto;
    }

    public static void populateStructuredDetails(UserNotificationDTO dto, NotificationEntity n) {
        NotificationEntity.NotificationType type = n != null ? n.getType() : null;
        List<StructuredPointDTO> points = new ArrayList<>();
        String email = (n != null && n.getEmail() != null && !n.getEmail().isBlank()) ? n.getEmail()
                : (dto.getCustomerEmail() != null ? dto.getCustomerEmail() : "Registered User");
        String custId = dto.getUserId() != null ? "#CUST-" + dto.getUserId() : "#CUST-VIP";
        String orderRef = dto.getOrderId() != null ? "#EK-" + dto.getOrderId() : "#EK-GENERAL";

        if (type == NotificationEntity.NotificationType.PASSWORD_RESET) {
            dto.setSummary("Account authentication and password reset status update.");
            points.add(new StructuredPointDTO("Security Event", "Your EntityKart account password was successfully reset or an authentication OTP was generated.", "AUTHENTICATION"));
            points.add(new StructuredPointDTO("Protected Account", "Target Account: " + custId + " (" + email + ")", "PROTECTED"));
            points.add(new StructuredPointDTO("Session Encryption", "All active sessions and cryptographic credentials have been secured via 256-Bit SSL.", "256-BIT SSL"));
            points.add(new StructuredPointDTO("Action Advisory", "If you did not initiate this change, immediately lock your account and contact our security team.", "ACTION NEEDED"));
            points.add(new StructuredPointDTO("VIP Security Concierge", "24/7 dedicated identity assistance available at support@entitykart.com or toll-free 1800-ENTITY-KART.", "24/7 SUPPORT"));
        } else if (type == NotificationEntity.NotificationType.SECURITY_ALERT) {
            dto.setSummary("Account telemetry and login security audit alert.");
            points.add(new StructuredPointDTO("Security Telemetry", n != null && n.getSubject() != null ? n.getSubject() : "New account security event detected.", "INCIDENT LOG"));
            points.add(new StructuredPointDTO("Monitored Profile", "Target Profile: " + custId + " (" + email + ")", "IDENTITY"));
            points.add(new StructuredPointDTO("Intrusion Shield", "Active session guard and firewall monitoring are safeguarding your account.", "SAFEGUARDED"));
            points.add(new StructuredPointDTO("Recommended Action", "Review authorized devices in Profile Settings. If unrecognized, terminate all other sessions.", "URGENT"));
            points.add(new StructuredPointDTO("VIP Concierge Support", "Our security operations team is on 24/7 standby to protect your account.", "ASSIST 24/7"));
        } else if (type == NotificationEntity.NotificationType.PAYMENT_FAILED) {
            dto.setSummary("Payment transaction attempt for Order " + orderRef + " was declined or expired.");
            points.add(new StructuredPointDTO("Payment Outcome", "Bank transaction declined: " + (dto.getFailureReason() != null ? dto.getFailureReason() : "Issuing bank timeout or user authentication incomplete."), "DECLINED"));
            points.add(new StructuredPointDTO("Order Reference", "Order " + orderRef + " | Amount: ₹" + (dto.getAmount() != null ? String.format("%.2f", dto.getAmount()) : "Pending"), "PENDING HOLD"));
            points.add(new StructuredPointDTO("Cart Item Reservation", "Your selected products are safely reserved and held in your cart for 60 minutes.", "60 MIN HOLD"));
            points.add(new StructuredPointDTO("1-Click Resolution", "Click 'Retry Payment' to pay securely via Instant UPI, Cards, or switch to Cash on Delivery (COD).", "ACTION NEEDED"));
            points.add(new StructuredPointDTO("Payment Concierge", "Need billing support? We are here to help 24/7 at support@entitykart.com.", "BILLING SUPPORT"));
        } else if (type == NotificationEntity.NotificationType.PAYMENT_SUCCESS) {
            dto.setSummary("Payment for Order " + orderRef + " verified and settled.");
            points.add(new StructuredPointDTO("Settlement Verification", "100% verified and cleared via 256-Bit SSL payment gateway.", "SETTLED"));
            points.add(new StructuredPointDTO("Order & Amount", "Order " + orderRef + " | Total Paid: ₹" + (dto.getAmount() != null ? String.format("%.2f", dto.getAmount()) : "Settled"), "CONFIRMED"));
            points.add(new StructuredPointDTO("Payment Rail", (dto.getPaymentMode() != null ? dto.getPaymentMode() : "Instant UPI / Card") + " | Ref: " + (dto.getTransactionRef() != null ? dto.getTransactionRef() : "TXN-VERIFIED"), "GATEWAY CLEARED"));
            points.add(new StructuredPointDTO("GST Tax Invoice", "Official tax invoice generated and archived in your EntityKart account.", "GST INVOICE"));
            points.add(new StructuredPointDTO("Fulfillment Routing", "Order allocated to automated fulfillment center for express priority dispatch.", "DISPATCH QUEUE"));
        } else if (type != null && type.name().startsWith("ORDER_")) {
            String stage = type.name().replace("ORDER_", "");
            dto.setSummary("Order " + orderRef + " milestone update: " + stage);
            points.add(new StructuredPointDTO("Fulfillment Milestone", "Order milestone: " + stage + " — Handled with priority fulfillment care.", "MILESTONE"));
            points.add(new StructuredPointDTO("Order Reference", "Order " + orderRef + " | Net Payable: ₹" + (dto.getAmount() != null ? String.format("%.2f", dto.getAmount()) : "0.00"), "FINANCIAL"));
            points.add(new StructuredPointDTO("Delivery Destination", dto.getDeliveryAddress() != null ? dto.getDeliveryAddress() : "Registered delivery address on file", "DESTINATION"));
            points.add(new StructuredPointDTO("Warranty Protection", "Covered by 1-Year Comprehensive Manufacturer Warranty and 7-day return guarantee.", "WARRANTY ACTIVE"));
            points.add(new StructuredPointDTO("Live Order Tracking", "Click 'See More / View Complete Order Tracking' below to view item milestones and rider tracking.", "TRACKING"));
        } else if (type == NotificationEntity.NotificationType.WELCOME) {
            dto.setSummary("Welcome to EntityKart VIP Elite! Your premium benefits are active.");
            points.add(new StructuredPointDTO("VIP Elite Membership", "Account upgraded to Platinum Member Tier for Customer " + custId, "VIP ELITE"));
            points.add(new StructuredPointDTO("Welcome Privilege", "Apply voucher code WELCOME100 for flat ₹100 discount on your first order.", "₹100 VOUCHER"));
            points.add(new StructuredPointDTO("Reward Coins", "100 EntityKart Reward Coins credited directly to your digital rewards wallet.", "100 COINS"));
            points.add(new StructuredPointDTO("Shipping Privilege", "Free Priority Air Express delivery and 7-day zero-question returns.", "FREE AIR EXPRESS"));
            points.add(new StructuredPointDTO("Dedicated VIP Concierge", "24/7 personal shopping concierge assistance whenever you need help.", "24/7 HOTLINE"));
        } else if (type != null && (type.name().startsWith("RETURN_") || type.name().startsWith("REFUND_"))) {
            String stage = type.name().replace("RETURN_", "").replace("REFUND_", "");
            dto.setSummary("Return & reverse logistics progress for " + orderRef + " (" + stage + ").");
            points.add(new StructuredPointDTO("Claim Milestone", "Return status: " + stage + " — Reverse logistics network active.", "CLAIM PROGRESS"));
            points.add(new StructuredPointDTO("Order Reference", "Order " + orderRef + " | Refund: ₹" + (dto.getAmount() != null ? String.format("%.2f", dto.getAmount()) : "0.00"), "REMITTANCE"));
            points.add(new StructuredPointDTO("Handover Protocol", "Keep item in original box with manufacturer tags and warranty card intact.", "HANDOVER"));
            points.add(new StructuredPointDTO("Remittance Rail", "Refund triggered automatically upon courier doorstep barcode scan.", "INSTANT UPI"));
            points.add(new StructuredPointDTO("Resolution Window", "Doorstep reverse collection executed within 24-48 business hours.", "24-48 HOURS"));
        } else {
            dto.setSummary(n != null && n.getSubject() != null ? n.getSubject() : "EntityKart Priority Notice");
            points.add(new StructuredPointDTO("Notification Classification", n != null && n.getSubject() != null ? n.getSubject() : "Account Announcement", "NOTICE"));
            points.add(new StructuredPointDTO("Account Holder", "Target Account: " + custId + " (" + email + ")", "PROFILE"));
            points.add(new StructuredPointDTO("System Status", "Verified official transmission from EntityKart Monolith Engine.", "OFFICIAL"));
            points.add(new StructuredPointDTO("Recommended Action", "Review notification specifications or explore trending items.", "ACTION"));
            points.add(new StructuredPointDTO("Customer Concierge", "24/7 VIP Concierge available for any assistance at support@entitykart.com.", "SUPPORT"));
        }

        dto.setStructuredPoints(points);
    }
}
