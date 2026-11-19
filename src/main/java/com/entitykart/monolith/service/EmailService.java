package com.entitykart.monolith.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Value("${support.whatsapp:911800200300}")
    private String supportWhatsapp;

    @Value("${support.phone:+91 1800 200 3000}")
    private String supportPhone;

    public record EmailProductItem(
        String productName,
        String brand,
        String imageUrl,
        int quantity,
        double price
    ) {}

    @jakarta.annotation.PostConstruct
    void validateMailConfig() {
        if (fromEmail == null || fromEmail.isBlank()) {
            log.error("🚨 spring.mail.username is EMPTY — MAIL_USERNAME env var is not set. " +
                    "All outgoing emails will silently fail until this is fixed.");
        } else {
            log.info("Mail sender configured as: {}", fromEmail);
        }
    }

    @Async
    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            if (to == null || to.isBlank() || fromEmail == null || fromEmail.isBlank()) {
                log.warn("Email skipped — missing 'to' ({}) or 'from' ({})", to, fromEmail);
                return;
            }
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("✅ Email sent → {} | Subject: {}", to, subject);
        } catch (MessagingException e) {
            log.error("❌ Failed to send email to {}: {} (Cause: {})", to, e.getMessage(), e.getCause() != null ? e.getCause().getMessage() : "none");
        } catch (Exception e) {
            log.error("❌ Unexpected error sending email to {}: {} (Cause: {})", to, e.getMessage(), e.getCause() != null ? e.getCause().getMessage() : "none");
        }
    }

    public void sendReportWithAttachments(String to, String reportType, byte[] excelData, byte[] wordData) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("📊 EntityKart Admin Report — " + reportType.toUpperCase());
            helper.setText(buildAdminReportEmail(reportType), true);

            helper.addAttachment(reportType.toLowerCase() + "_report.xlsx",
                    new org.springframework.core.io.ByteArrayResource(excelData));
            helper.addAttachment(reportType.toLowerCase() + "_report.doc",
                    new org.springframework.core.io.ByteArrayResource(wordData));

            mailSender.send(message);
            log.info("Report email sent to {} for type {}", to, reportType);
        } catch (Exception e) {
            log.error("Failed to send report email to {}: {}", to, e.getMessage());
            throw new RuntimeException("Email delivery failed: " + e.getMessage());
        }
    }

    // ─── 1. WELCOME EMAIL (VIP Onboarding & Credentials) ───
    public String buildWelcomeEmail(String customerName, String email, String profilePicUrl, String rawPassword) {
        String safeName = esc(customerName != null && !customerName.isBlank() ? customerName : "Valued Member");
        String safeEmail = esc(email != null && !email.isBlank() ? email : "Your Registered Email");
        String safePassword = "•••••••• (Secured via BCrypt Encryption)";
        
        String avatarImgSrc;
        if (profilePicUrl != null && !profilePicUrl.isBlank()) {
            avatarImgSrc = esc(profilePicUrl);
        } else {
            String encodedName = URLEncoder.encode(safeName, StandardCharsets.UTF_8);
            avatarImgSrc = "https://ui-avatars.com/api/?name=" + encodedName + "&background=6366f1&color=ffffff&size=160&bold=true&rounded=true";
        }

        StringBuilder html = new StringBuilder();

        // VIP Member Profile Spotlight Card
        html.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin-bottom:24px;\">")
            .append("<tr><td align=\"center\">")
            .append("<div style=\"display:inline-block;padding:3px;background:linear-gradient(135deg,#4f46e5,#ec4899);border-radius:50%;box-shadow:0 8px 24px rgba(99,102,241,0.25);\">")
            .append("<img src=\"").append(avatarImgSrc).append("\" alt=\"").append(safeName).append("\" width=\"84\" height=\"84\" style=\"width:84px;height:84px;border-radius:50%;object-fit:cover;display:block;border:3px solid #ffffff;\" />")
            .append("</div>")
            .append("<div style=\"margin-top:10px;font-weight:800;font-size:18px;color:#0f172a;\">").append(safeName).append("</div>")
            .append("<div style=\"display:inline-block;margin-top:4px;padding:4px 14px;background:#eef2ff;border:1px solid #c7d2fe;border-radius:999px;font-size:11px;font-weight:800;color:#4338ca;text-transform:uppercase;letter-spacing:0.8px;\">★ VIP ELITE MEMBER ACTIVATED ★</div>")
            .append("</td></tr></table>");

        // Warm Personalized Welcome Message
        html.append("<p class=\"greeting\">Hi ").append(safeName).append(",</p>")
            .append("<p>Welcome to <strong>EntityKart</strong>! Your account has been officially registered and verified in our enterprise database. You now have immediate access to exclusive member pricing, priority warehouse dispatch, and thousands of curated catalog products.</p>");

        // Official Account Credentials Card
        html.append("<div class=\"credentials-card\">")
            .append("<div class=\"credentials-header\">")
            .append("<span class=\"cred-icon\">🔐</span>")
            .append("<span>Your Account Access Credentials</span>")
            .append("</div>")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"receipt-table\">")
            .append("<tr><td class=\"label\">Full Name</td><td class=\"value\">").append(safeName).append("</td></tr>")
            .append("<tr><td class=\"label\">Registered Email</td><td class=\"value\">").append(safeEmail).append("</td></tr>")
            .append("<tr><td class=\"label\">Login Password</td><td class=\"value\"><span class=\"pass-badge\">").append(safePassword).append("</span></td></tr>")
            .append("<tr><td class=\"label\">Account Status</td><td class=\"value\"><span class=\"pill\" style=\"background:#dcfce7;color:#166534;\">● ACTIVE &amp; VERIFIED</span></td></tr>")
            .append("</table>")
            .append("<div class=\"security-callout\">")
            .append("🛡️ <strong>Security Tip:</strong> Please keep your login credentials secure. You can update or change your password anytime from your Profile Settings.")
            .append("</div>")
            .append("</div>");

        // Step-by-Step Instructions
        html.append("<div class=\"instruction-box\">")
            .append("<div class=\"instruction-title\">🚀 What's Next? 3 Steps to Get Started:</div>")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"steps-table\">")
            .append("<tr><td class=\"step-num\">1️⃣</td><td class=\"step-text\"><strong>Complete Your Profile:</strong> Add your default delivery address and contact preferences in your dashboard for express 1-click checkout.</td></tr>")
            .append("<tr><td class=\"step-num\">2️⃣</td><td class=\"step-text\"><strong>Explore VIP Catalog:</strong> Browse thousands of curated products across Electronics, Fashion, Home &amp; Lifestyle with member discounts.</td></tr>")
            .append("<tr><td class=\"step-num\">3️⃣</td><td class=\"step-text\"><strong>Enjoy Seamless Shopping:</strong> Add items to your wishlist or cart, apply coupons, and track your orders in real-time.</td></tr>")
            .append("</table>")
            .append("</div>");

        // VIP Member Perks Grid
        html.append("<div style=\"margin:24px 0 10px;font-weight:700;font-size:13.5px;color:#0f172a;text-align:center;text-transform:uppercase;letter-spacing:1px;\">✨ Your VIP Membership Privileges</div>")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"perks-grid\">")
            .append("<tr>")
            .append("<td><span class=\"picon\">🚚</span><strong>Free Express</strong><br/><span class=\"psub\">Priority Courier</span></td>")
            .append("<td><span class=\"picon\">🔄</span><strong>7-Day Returns</strong><br/><span class=\"psub\">Zero Questions Asked</span></td>")
            .append("<td><span class=\"picon\">🔒</span><strong>Safe Payments</strong><br/><span class=\"psub\">256-Bit SSL Encrypted</span></td>")
            .append("<td><span class=\"picon\">🎁</span><strong>VIP Deals</strong><br/><span class=\"psub\">Exclusive Member Rates</span></td>")
            .append("</tr>")
            .append("</table>");

        // CTA
        html.append(btn("Access Your Account &amp; Start Shopping", frontendUrl + "/products", "linear-gradient(135deg,#4f46e5 0%,#7c3aed 100%)"));

        return shell(
            "Welcome to EntityKart VIP Elite, " + safeName + "!",
            "#4f46e5", "#7c3aed",
            "VIP MEMBER ONBOARDING", "🎉",
            "Welcome to EntityKart VIP!", "Your account has been officially registered and verified.",
            html.toString()
        );
    }

    public String buildWelcomeEmail(String customerName, String email, String profilePicUrl) {
        return buildWelcomeEmail(customerName, email, profilePicUrl, null);
    }

    public String buildWelcomeEmail(String customerName) {
        return buildWelcomeEmail(customerName, null, null, null);
    }

    // ─── 2. PASSWORD RESET OTP EMAIL ───
    public String buildPasswordResetOtpEmail(String customerName, String otp) {
        String safe = esc(customerName);
        String safeOtp = esc(otp);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>We received an official authentication request to reset your EntityKart password. Please use the following 6-digit verification code to securely update your credentials:</p>")
            .append("<div class=\"codebox\">").append(safeOtp).append("</div>")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:16px 0;\"><tr><td align=\"center\">")
            .append("<span class=\"pill\" style=\"background:#fef3c7;color:#92400e;padding:6px 16px;font-size:12px;font-weight:700;border:1px solid #fde68a;\">⏱️ Code Expires in 15 Minutes</span>")
            .append("</td></tr></table>")
            .append("<div class=\"notice\" style=\"background:#f8fafc;border-color:#6366f1;color:#475569;\">")
            .append("🛡️ <strong>Security Advisory:</strong> Never share this verification code with anyone. EntityKart support staff will never request your OTP over phone, email, or messaging apps. If you did not request this, you can safely ignore this email.")
            .append("</div>")
            .append(btn("Reset Password Now", frontendUrl + "/reset-password", "linear-gradient(135deg,#4f46e5,#7c3aed)"));

        return shell(
            "Your EntityKart Verification Code: " + safeOtp,
            "#1e1b4b", "#4338ca",
            "SECURITY & AUTHENTICATION", "🔐",
            "Password Reset Code", "Use the 6-digit verification code below to reset your password.",
            html.toString()
        );
    }

    // ─── 3. PASSWORD RESET LINK / TOKEN EMAIL ───
    public String buildPasswordResetEmail(String customerName, String token) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>We received a password reset request for your EntityKart account. Click the secure action button below to create your new password, or use your reset security key:</p>")
            .append("<div class=\"codebox\" style=\"font-size:20px;letter-spacing:3px;\">").append(esc(token)).append("</div>")
            .append("<p style=\"text-align:center;color:#64748b;font-size:13px;margin:8px 0 20px;\">⏱️ This secure reset link is valid for <strong>15 minutes</strong>.</p>")
            .append(btn("Set New Password", frontendUrl + "/reset-password", "linear-gradient(135deg,#4f46e5,#7c3aed)"))
            .append("<div class=\"notice\" style=\"background:#f8fafc;border-color:#cbd5e1;color:#64748b;margin-top:20px;\">")
            .append("If you did not initiate this request, no changes have been made to your account. Your current credentials remain safe.")
            .append("</div>");

        return shell(
            "Reset your EntityKart password",
            "#1e1b4b", "#4338ca",
            "ACCOUNT SECURITY", "🔒",
            "Reset Your Password", "A secure link has been generated to reset your credentials.",
            html.toString()
        );
    }

    // ─── 4. SECURITY ALERT EMAIL ───
    public String buildSecurityAlertEmail(String customerName, String alertTitle, String alertDetails) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<div class=\"notice\" style=\"background:#ecfdf5;border-color:#10b981;color:#065f46;font-weight:600;font-size:14.5px;\">")
            .append("🛡️ ").append(esc(alertTitle))
            .append("</div>")
            .append("<p>").append(esc(alertDetails)).append("</p>")
            .append("<div class=\"credentials-card\">")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"receipt-table\">")
            .append("<tr><td class=\"label\">Event Status</td><td class=\"value\"><span class=\"pill\" style=\"background:#dcfce7;color:#166534;\">VERIFIED LOG</span></td></tr>")
            .append("<tr><td class=\"label\">Protection Level</td><td class=\"value\">Enterprise 256-Bit SSL</td></tr>")
            .append("</table>")
            .append("</div>")
            .append("<p style=\"color:#64748b;font-size:13px;\">If this action was not performed by you, please immediately update your password and notify our security team.</p>")
            .append(btn("Review Security Settings", frontendUrl + "/profile", "linear-gradient(135deg,#059669,#10b981)"));

        return shell(
            alertTitle,
            "#064e3b", "#059669",
            "SECURITY NOTIFICATION", "🛡️",
            alertTitle, "Important verification regarding your EntityKart account.",
            html.toString()
        );
    }

    // ─── 5. ORDER PLACED EMAIL (Step 1: Placed) ───
    public String buildOrderPlacedEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Thank you for shopping with <strong>EntityKart</strong>! We have received your order and our automated fulfillment engine has started processing your parcel.</p>")
            // Image 2 Tracking Milestones
            .append(orderMilestoneTracker(1, "PLACED", orderId))
            // Ordered Products with Images
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Total Amount", formatAmount(total)),
                pillRow("Current Status", "ORDER PLACED", "background:#e0e7ff;color:#3730a3;")
            ))
            .append("<div class=\"notice\" style=\"background:#f8fafc;border-color:#3b82f6;color:#334155;\">")
            .append("📦 <strong>What happens next?</strong> Our warehouse team is currently packing your items with extra care. You will receive an instant notification once your package is confirmed and handed to our courier.")
            .append("</div>")
            .append(vipSupportCard())
            .append(btn("Track Order in Dashboard", frontendUrl + "/orders", "linear-gradient(135deg,#3b82f6,#6366f1)"));

        return shell(
            "Order #" + orderId + " Placed Successfully",
            "#1e3a8a", "#3b82f6",
            "ORDER CONFIRMATION", "🧾",
            "Order Received!", "Your order is being processed by our fulfillment team.",
            html.toString()
        );
    }

    public String buildOrderPlacedEmail(String customerName, Long orderId, Double total) {
        return buildOrderPlacedEmail(customerName, orderId, total, null);
    }

    // ─── 6. ORDER CONFIRMED EMAIL (Step 2: Confirmed) ───
    public String buildOrderConfirmedEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Great news! Your order <strong>#" + orderId + "</strong> has been confirmed by our inventory fulfillment team and is being prepped for express dispatch.</p>")
            // Image 2 Tracking Milestones
            .append(orderMilestoneTracker(2, "CONFIRMED", orderId))
            // Ordered Products with Images
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Invoice Value", formatAmount(total)),
                pillRow("Fulfillment Status", "CONFIRMED &amp; PREPPED", "background:#e0e7ff;color:#3730a3;")
            ))
            .append("<div class=\"notice\" style=\"background:#ecfdf5;border-color:#10b981;color:#065f46;\">")
            .append("⚡ <strong>Priority Packing:</strong> Your items have passed quality inspection and will be handed over to our express delivery partner shortly.")
            .append("</div>")
            .append(vipSupportCard())
            .append(btn("Track Order Progress", frontendUrl + "/orders", "linear-gradient(135deg,#4f46e5,#7c3aed)"));

        return shell(
            "Order #" + orderId + " Confirmed",
            "#312e81", "#6366f1",
            "ORDER STATUS UPDATE", "✅",
            "Order Confirmed!", "Your package is packed and queued for courier pickup.",
            html.toString()
        );
    }

    public String buildOrderConfirmedEmail(String customerName, Long orderId, Double total) {
        return buildOrderConfirmedEmail(customerName, orderId, total, null);
    }

    // ─── 7. ORDER SHIPPED EMAIL (Step 4: Out for Delivery / In Transit) ───
    public String buildOrderShippedEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Exciting news! Your package for order <strong>#" + orderId + "</strong> has departed our central distribution hub and is actively on its way to your delivery address.</p>")
            // Image 2 Tracking Milestones
            .append(orderMilestoneTracker(4, "IN TRANSIT", orderId))
            // Ordered Products with Images
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Total Value", formatAmount(total)),
                row("Courier Partner", "EntityKart Express &bull; BlueDart"),
                row("AWB Tracking No.", "EK-" + orderId + "-EXPRESS"),
                pillRow("Transit Status", "OUT FOR DELIVERY (ON THE WAY)", "background:#e0f2fe;color:#0369a1;")
            ))
            .append("<div class=\"notice\" style=\"background:#eff6ff;border-color:#0284c7;color:#1e40af;\">")
            .append("🚚 <strong>Delivery Partner Tip:</strong> Please keep your registered phone handy. Our courier delivery partner will reach out before doorstep delivery.")
            .append("</div>")
            .append(vipSupportCard())
            .append(btn("Track Live Courier Delivery", frontendUrl + "/orders", "linear-gradient(135deg,#0284c7,#4f46e5)"));

        return shell(
            "Your Order #" + orderId + " Has Been Shipped!",
            "#075985", "#0284c7",
            "EXPRESS DISPATCH", "🚚",
            "On Its Way!", "Your order has departed our regional distribution hub.",
            html.toString()
        );
    }

    public String buildOrderShippedEmail(String customerName, Long orderId, Double total) {
        return buildOrderShippedEmail(customerName, orderId, total, null);
    }

    // ─── 8. ORDER DELIVERED EMAIL (Step 5: Delivered) ───
    public String buildOrderDeliveredEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Your order <strong>#" + orderId + "</strong> has been successfully delivered to your doorstep! We hope you love your new purchase.</p>")
            // Image 2 Tracking Milestones
            .append(orderMilestoneTracker(5, "DELIVERED", orderId))
            // Ordered Products with Images
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Settled Total", formatAmount(total)),
                pillRow("Final Status", "DELIVERED SUCCESSFULLY", "background:#dcfce7;color:#166534;")
            ))
            .append("<div style=\"text-align:center;margin:28px 0 10px;\">")
            .append("<div style=\"font-weight:800;font-size:16px;color:#0f172a;\">How was your product and delivery experience?</div>")
            .append("<div class=\"stars\">★★★★★</div>")
            .append("<p style=\"color:#64748b;font-size:13px;margin:4px 0 16px;\">Share your review on EntityKart and claim <strong>500 VIP Reward Points</strong>!</p>")
            .append("</div>")
            .append(vipSupportCard())
            .append(btn("Write a Product Review", frontendUrl + "/orders", "linear-gradient(135deg,#059669,#10b981)"));

        return shell(
            "Order #" + orderId + " Has Been Delivered!",
            "#064e3b", "#059669",
            "DELIVERY COMPLETE", "🥳",
            "Delivered Successfully!", "Your package has arrived safely. We hope you enjoy it!",
            html.toString()
        );
    }

    public String buildOrderDeliveredEmail(String customerName, Long orderId, Double total) {
        return buildOrderDeliveredEmail(customerName, orderId, total, null);
    }

    // ─── 9. ORDER CANCELLED EMAIL ───
    public String buildOrderCancelledEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Your order <strong>#" + orderId + "</strong> has been cancelled. We're sorry things didn't work out this time.</p>")
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Cancelled Amount", formatAmount(total)),
                pillRow("Order Status", "CANCELLED", "background:#fee2e2;color:#991b1b;")
            ))
            .append("<div class=\"notice\" style=\"background:#fff7ed;border-color:#f97316;color:#9a3412;\">")
            .append("💰 <strong>Refund Processing:</strong> If payment was already completed, an automatic refund of <strong>" + formatAmount(total) + "</strong> has been initiated and will reflect in your source account within <strong>3–5 business days</strong>.")
            .append("</div>")
            .append(btn("Explore Catalog &amp; Shop Again", frontendUrl + "/products", "linear-gradient(135deg,#4f46e5,#7c3aed)"));

        return shell(
            "Order #" + orderId + " Cancellation Notice",
            "#7f1d1d", "#dc2626",
            "ORDER STATUS UPDATE", "❌",
            "Order Cancelled", "Your cancellation request has been processed.",
            html.toString()
        );
    }

    public String buildOrderCancelledEmail(String customerName, Long orderId, Double total) {
        return buildOrderCancelledEmail(customerName, orderId, total, null);
    }

    // ─── 10. RETURN INITIATED EMAIL ───
    public String buildOrderReturnedEmail(String customerName, Long orderId, Double total, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>We have received your return request for order <strong>#" + orderId + "</strong>. Our quality assurance team has opened a ticket and is reviewing the return details.</p>")
            .append(orderProductsSection(items, total))
            .append(receipt(
                row("Order Reference", "#" + orderId),
                row("Refund Est.", formatAmount(total)),
                pillRow("Return Status", "UNDER REVIEW", "background:#fef9c3;color:#854d0e;")
            ))
            .append("<div class=\"notice\" style=\"background:#fffbeb;border-color:#f59e0b;color:#92400e;\">")
            .append("📦 <strong>What's Next?</strong> Our reverse logistics team typically reviews requests within <strong>24–48 hours</strong>. Once approved, pickup details will be shared via email and SMS.")
            .append("</div>")
            .append(btn("View Return Dashboard", frontendUrl + "/returns", "linear-gradient(135deg,#d97706,#ea580c)"));

        return shell(
            "Return Request Received for Order #" + orderId,
            "#78350f", "#d97706",
            "RETURN MANAGEMENT", "📦",
            "Return Initiated", "We have received your return request and it is under review.",
            html.toString()
        );
    }

    public String buildOrderReturnedEmail(String customerName, Long orderId, Double total) {
        return buildOrderReturnedEmail(customerName, orderId, total, null);
    }

    // ─── 11. RETURN STATUS EMAIL ───
    public String buildReturnStatusEmail(String customerName, Long returnId, String status,
                                           Double refundAmount, String rejectionReason) {
        String safe = esc(customerName);
        boolean approved = "APPROVED".equalsIgnoreCase(status);
        boolean refunded = "REFUNDED".equalsIgnoreCase(status);
        boolean rejected = "REJECTED".equalsIgnoreCase(status);
        boolean positive = approved || refunded;

        String g1 = positive ? "#064e3b" : "#7f1d1d";
        String g2 = positive ? "#059669" : "#dc2626";
        String icon = positive ? "✅" : (rejected ? "🚫" : "📦");
        String heading = positive ? (refunded ? "Refund Processed!" : "Return Approved!") : "Return Request Declined";
        String sub = positive ? (refunded ? "Your refund has been credited successfully." : "Your return request has been approved.") : "We were unable to approve this return request.";

        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>");

        if (refunded) {
            html.append("<p>Your refund has been officially processed and disbursed to your original payment method!</p>")
                .append(receipt(
                    row("Return ID", "#" + returnId),
                    row("Refund Disbursed", formatAmount(refundAmount)),
                    pillRow("Status", "REFUNDED", "background:#dcfce7;color:#166534;")
                ))
                .append("<div class=\"notice\" style=\"background:#ecfdf5;border-color:#10b981;color:#065f46;\">")
                .append("💳 <strong>Bank Settlement:</strong> The amount will reflect in your account within <strong>3–5 business days</strong> depending on your banking institution.")
                .append("</div>")
                .append(btn("Continue Shopping", frontendUrl + "/products", "linear-gradient(135deg,#059669,#10b981)"));
        } else if (approved) {
            html.append("<p>Great news! Your return request <strong>#" + returnId + "</strong> has been <strong>approved</strong>. Our courier partner will arrive for pickup shortly.</p>")
                .append(receipt(
                    row("Return ID", "#" + returnId),
                    row("Approved Refund", formatAmount(refundAmount)),
                    pillRow("Status", "APPROVED FOR PICKUP", "background:#dcfce7;color:#166534;")
                ))
                .append("<div class=\"notice\" style=\"background:#ecfdf5;border-color:#10b981;color:#065f46;\">")
                .append("📦 <strong>Packing Guide:</strong> Please keep the product with its original tags, packaging, and accessories ready for handoff to the courier.")
                .append("</div>")
                .append(btn("View Return Details", frontendUrl + "/returns", "linear-gradient(135deg,#059669,#10b981)"));
        } else {
            html.append("<p>After careful review of return request <strong>#" + returnId + "</strong>, our inspection team was unable to authorize this return.</p>")
                .append(receipt(
                    row("Return ID", "#" + returnId),
                    pillRow("Status", "NOT APPROVED", "background:#fee2e2;color:#991b1b;")
                ));
            if (rejectionReason != null && !rejectionReason.isBlank()) {
                html.append("<div class=\"notice\" style=\"background:#fff1f2;border-color:#f43f5e;color:#9f1239;\">")
                    .append("⚠️ <strong>Reason:</strong> ").append(esc(rejectionReason))
                    .append("</div>");
            }
            html.append(btn("Contact VIP Support", frontendUrl + "/profile", "linear-gradient(135deg,#dc2626,#e11d48)"));
        }

        return shell(
            "Return Request #" + returnId + " Update",
            g1, g2,
            "RETURN LIFECYCLE", icon,
            heading, sub,
            html.toString()
        );
    }

    // ─── 12. PAYMENT SUCCESS EMAIL ───
    public String buildPaymentSuccessEmail(String customerName, Long orderId, String txnRef, Double amount, List<EmailProductItem> items) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>Your payment for Order <strong>#" + orderId + "</strong> was completed successfully! An official GST Tax Invoice has been generated.</p>")
            .append(orderMilestoneTracker(2, "PAYMENT CONFIRMED", orderId))
            .append(orderProductsSection(items, amount))
            .append(receipt(
                row("Order Number", "#" + orderId),
                row("Amount Paid", formatAmount(amount)),
                row("Transaction Ref", esc(txnRef != null ? txnRef : "TXN-" + System.currentTimeMillis())),
                row("Payment Mode", "Prepaid &bull; 100% Encrypted"),
                pillRow("Payment Status", "SUCCESSFUL &amp; CAPTURED", "background:#dcfce7;color:#166534;")
            ))
            .append("<div class=\"notice\" style=\"background:#ecfdf5;border-color:#10b981;color:#065f46;\">")
            .append("📄 <strong>Tax Invoice Ready:</strong> Your official GST-compliant tax invoice is available in your account under Order Details.")
            .append("</div>")
            .append(vipSupportCard())
            .append(btn("View Order &amp; Invoice", frontendUrl + "/orders", "linear-gradient(135deg,#059669,#10b981)"));

        return shell(
            "Payment Confirmed for Order #" + orderId,
            "#064e3b", "#059669",
            "PAYMENT CONFIRMATION", "💳",
            "Payment Successful!", "Your transaction has been processed securely.",
            html.toString()
        );
    }

    public String buildPaymentSuccessEmail(String customerName, Long orderId, String txnRef, Double amount) {
        return buildPaymentSuccessEmail(customerName, orderId, txnRef, amount, null);
    }

    // ─── 13. PAYMENT FAILED EMAIL ───
    public String buildPaymentFailedEmail(String customerName, Long orderId) {
        String safe = esc(customerName);
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi ").append(safe).append(",</p>")
            .append("<p>We were unable to process your payment for Order <strong>#" + orderId + "</strong>. Don't worry, your cart items are reserved for the next 60 minutes.</p>")
            .append(receipt(
                row("Order Number", "#" + orderId),
                pillRow("Transaction Status", "PAYMENT DECLINED", "background:#fee2e2;color:#991b1b;")
            ))
            .append("<div class=\"notice\" style=\"background:#fff1f2;border-color:#f43f5e;color:#9f1239;\">")
            .append("⚠️ <strong>Common Reasons:</strong> Bank server downtime, daily card transaction limit exceeded, or incorrect OTP entered. Please verify with your issuing bank or try another card/UPI.")
            .append("</div>")
            .append(btn("Retry Payment Securely", frontendUrl + "/checkout", "linear-gradient(135deg,#dc2626,#e11d48)"));

        return shell(
            "Payment Failed for Order #" + orderId,
            "#7f1d1d", "#dc2626",
            "PAYMENT ALERT", "⚠️",
            "Payment Failed", "Action required to complete your order transaction.",
            html.toString()
        );
    }

    // ─── ADMIN REPORT DISPATCH ───
    private String buildAdminReportEmail(String reportType) {
        String safeType = esc(reportType.toUpperCase());
        StringBuilder html = new StringBuilder();
        html.append("<p class=\"greeting\">Hi Admin,</p>")
            .append("<p>The scheduled enterprise system report for <strong>" + safeType + "</strong> has been generated and attached to this transmission.</p>")
            .append(receipt(
                row("Report Domain", safeType),
                row("File Formats", "Excel (.xlsx) + Word (.doc)"),
                pillRow("Generation", "COMPLETED", "background:#e0e7ff;color:#3730a3;")
            ))
            .append(btn("Open Admin Console", frontendUrl + "/admin", "linear-gradient(135deg,#334155,#4f46e5)"));

        return shell(
            "EntityKart Admin Report: " + safeType,
            "#1e293b", "#334155",
            "ADMIN REPORTING", "📊",
            "Report Ready", "Your enterprise data export is ready for review.",
            html.toString()
        );
    }

    // ─── 🚀 IMAGE 2: 5-STEP LIVE ORDER STATUS & TRACKING MILESTONES ───
    private String orderMilestoneTracker(int currentStep, String statusLabel, Long orderId) {
        // Steps: 1 = Placed, 2 = Confirmed, 3 = Packed & Ready, 4 = Out for Delivery, 5 = Delivered
        String[] titles = {"Order Placed", "Confirmed", "Packed & Ready", "Out for Delivery", "Delivered"};
        
        // Timestamps (dynamically calculated relative to now or historical milestone)
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMM, hh:mm a");
        String[] times = {
            now.minusDays(2).format(fmt),
            now.minusDays(2).plusHours(2).format(fmt),
            now.minusDays(1).plusHours(6).format(fmt),
            now.minusHours(4).format(fmt),
            now.format(fmt)
        };

        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"background:#ffffff;border:1.5px solid #e2e8f0;border-radius:20px;padding:22px 20px 24px;margin:22px 0;box-shadow:0 8px 30px rgba(15,23,42,0.04);\">");
        
        // Header Row: Left Title & Right Status Pill (Image 2)
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin-bottom:24px;\">")
          .append("<tr>")
          .append("<td align=\"left\" style=\"vertical-align:middle;\">")
          .append("<span style=\"font-size:15px;font-weight:800;color:#0f172a;letter-spacing:-0.2px;\">🚀 Live Order Status &amp; Tracking Milestones</span>")
          .append("</td>")
          .append("<td align=\"right\" style=\"vertical-align:middle;\">")
          .append("<span style=\"display:inline-block;padding:5px 14px;border-radius:999px;font-size:11px;font-weight:800;letter-spacing:0.8px;text-transform:uppercase;background:#ecfdf5;color:#047857;border:1px solid #a7f3d0;box-shadow:0 2px 6px rgba(16,185,129,0.15);\">Status: ")
          .append(esc(statusLabel))
          .append("</span>")
          .append("</td>")
          .append("</tr>")
          .append("</table>");

        // Horizontal Connected Stepper (Image 2)
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"table-layout:fixed;\">");
        
        // Row 1: Circles & Connecting Lines
        sb.append("<tr>");
        for (int i = 1; i <= 5; i++) {
            boolean isDone = i <= currentStep;
            boolean isCurrent = i == currentStep;
            boolean isDelivered = (i == 5 && currentStep == 5);

            // Circle styling
            String circleBg = isDone ? "#10b981" : "#f1f5f9";
            String circleColor = isDone ? "#ffffff" : "#94a3b8";
            String circleBorder = isCurrent 
                    ? (isDelivered ? "3px solid #818cf8" : "3px solid #6366f1")
                    : (isDone ? "2px solid #059669" : "2px solid #cbd5e1");
            String circleShadow = isCurrent 
                    ? "box-shadow: 0 0 16px rgba(99,102,241,0.45);" 
                    : (isDone ? "box-shadow: 0 2px 8px rgba(16,185,129,0.3);" : "none");
            String symbol = isDone ? "✓" : String.valueOf(i);

            sb.append("<td align=\"center\" width=\"32\" style=\"width:32px;vertical-align:middle;padding:0;\">")
              .append("<div style=\"width:30px;height:30px;line-height:30px;border-radius:50%;background:").append(circleBg)
              .append(";color:").append(circleColor).append(";font-size:13px;font-weight:800;text-align:center;border:")
              .append(circleBorder).append(";").append(circleShadow).append("\">")
              .append(symbol)
              .append("</div>")
              .append("</td>");

            // Connecting line between circles (except after last circle)
            if (i < 5) {
                boolean lineDone = i < currentStep;
                String lineBg = lineDone 
                        ? "linear-gradient(90deg, #10b981, #059669)" 
                        : "#e2e8f0";
                sb.append("<td style=\"padding:0;vertical-align:middle;\">")
                  .append("<div style=\"height:4px;background:").append(lineBg)
                  .append(";border-radius:2px;\"></div>")
                  .append("</td>");
            }
        }
        sb.append("</tr>");

        // Row 2: Labels and Timestamps
        sb.append("</table>");
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin-top:10px;table-layout:fixed;\">");
        sb.append("<tr>");
        for (int i = 1; i <= 5; i++) {
            boolean isDone = i <= currentStep;
            boolean isCurrent = i == currentStep;
            String labelColor = isCurrent ? "#4f46e5" : (isDone ? "#0f172a" : "#94a3b8");
            String labelWeight = (isCurrent || isDone) ? "800" : "500";
            String timeText = isDone ? times[i - 1] : "Pending";

            sb.append("<td align=\"center\" width=\"20%\" style=\"vertical-align:top;padding:0 2px;\">")
              .append("<div style=\"font-size:11.5px;font-weight:").append(labelWeight).append(";color:").append(labelColor)
              .append(";line-height:1.25;\">").append(titles[i - 1]).append("</div>")
              .append("<div style=\"font-size:10px;color:#64748b;margin-top:3px;\">").append(timeText).append("</div>")
              .append("</td>");
        }
        sb.append("</tr>");
        sb.append("</table>");
        sb.append("</div>");

        return sb.toString();
    }

    // ─── 📦 ORDER PRODUCTS BREAKDOWN WITH IMAGES ───
    private String orderProductsSection(List<EmailProductItem> items, Double total) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"background:#ffffff;border:1.5px solid #e2e8f0;border-radius:20px;padding:22px 20px;margin:22px 0;box-shadow:0 8px 30px rgba(15,23,42,0.04);\">")
          .append("<div style=\"font-size:15px;font-weight:800;color:#0f172a;letter-spacing:-0.2px;margin-bottom:16px;\">")
          .append("📦 Ordered Items &amp; Package Breakdown")
          .append("</div>");

        if (items != null && !items.isEmpty()) {
            sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"border-collapse:collapse;\">");
            double subtotal = 0.0;
            for (EmailProductItem item : items) {
                double lineTotal = item.price() * item.quantity();
                subtotal += lineTotal;
                String safeTitle = esc(item.productName() != null ? item.productName() : "Premium Catalog Item");
                String safeBrand = esc(item.brand() != null ? item.brand() : "EntityKart Select");
                String imgUrl = (item.imageUrl() != null && !item.imageUrl().isBlank()) 
                        ? esc(item.imageUrl()) 
                        : "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=200&q=80";

                sb.append("<tr style=\"border-bottom:1px solid #f1f5f9;\">")
                  .append("<td width=\"64\" style=\"padding:12px 14px 12px 0;vertical-align:middle;\">")
                  .append("<img src=\"").append(imgUrl).append("\" alt=\"").append(safeTitle)
                  .append("\" width=\"60\" height=\"60\" style=\"width:60px;height:60px;border-radius:12px;object-fit:cover;display:block;border:1.5px solid #e2e8f0;box-shadow:0 2px 8px rgba(0,0,0,0.04);\" />")
                  .append("</td>")
                  .append("<td style=\"padding:12px 8px;vertical-align:middle;\">")
                  .append("<div style=\"font-weight:800;font-size:13.5px;color:#0f172a;line-height:1.4;\">").append(safeTitle).append("</div>")
                  .append("<div style=\"font-size:12px;color:#64748b;margin-top:4px;\">")
                  .append("<span style=\"background:#f8fafc;padding:2px 7px;border-radius:6px;border:1px solid #e2e8f0;font-weight:600;color:#475569;\">").append(safeBrand).append("</span>")
                  .append("&nbsp;&bull;&nbsp; Qty: <strong style=\"color:#4f46e5;\">").append(item.quantity()).append("</strong>")
                  .append("</div>")
                  .append("</td>")
                  .append("<td align=\"right\" style=\"padding:12px 0 12px 8px;vertical-align:middle;white-space:nowrap;\">")
                  .append("<div style=\"font-weight:800;font-size:14.5px;color:#0f172a;\">").append(formatAmount(lineTotal)).append("</div>")
                  .append("<div style=\"font-size:11px;color:#16a34a;font-weight:700;margin-top:2px;\">● In Stock &amp; Verified</div>")
                  .append("</td>")
                  .append("</tr>");
            }
            sb.append("</table>");

            // Totals Breakdown
            sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin-top:16px;border-top:2px dashed #e2e8f0;padding-top:14px;\">")
              .append("<tr><td style=\"color:#64748b;font-size:13px;padding:5px 0;\">Items Subtotal</td><td align=\"right\" style=\"font-weight:600;font-size:13px;color:#0f172a;\">").append(formatAmount(subtotal)).append("</td></tr>")
              .append("<tr><td style=\"color:#64748b;font-size:13px;padding:5px 0;\">Express Priority Shipping Across India</td><td align=\"right\" style=\"font-weight:800;font-size:13px;color:#16a34a;\"><span style=\"background:#dcfce7;color:#15803d;padding:2px 8px;border-radius:999px;font-size:11px;\">FREE (VIP BENEFIT)</span></td></tr>")
              .append("<tr><td style=\"color:#64748b;font-size:13px;padding:5px 0;\">GST &amp; Duties</td><td align=\"right\" style=\"font-weight:600;font-size:13px;color:#64748b;\">Included</td></tr>")
              .append("<tr><td style=\"font-weight:800;font-size:15.5px;color:#0f172a;padding:12px 0 0;\">Total Order Amount</td><td align=\"right\" style=\"font-weight:800;font-size:19px;color:#4f46e5;padding:12px 0 0;\">").append(formatAmount(total != null ? total : subtotal)).append("</td></tr>")
              .append("</table>");
        } else {
            // Elegant single-package fallback
            sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">")
              .append("<tr>")
              .append("<td width=\"64\" style=\"padding-right:14px;vertical-align:middle;\">")
              .append("<div style=\"width:60px;height:60px;border-radius:14px;background:#e0e7ff;border:1px solid #c7d2fe;line-height:60px;text-align:center;font-size:26px;\">📦</div>")
              .append("</td>")
              .append("<td style=\"vertical-align:middle;\">")
              .append("<div style=\"font-weight:800;font-size:14px;color:#0f172a;\">EntityKart Verified Express Consignment</div>")
              .append("<div style=\"font-size:12px;color:#64748b;margin-top:3px;\">Packed with tamper-evident seal &bull; Insured Shipping</div>")
              .append("</td>")
              .append("<td align=\"right\" style=\"vertical-align:middle;white-space:nowrap;\">")
              .append("<div style=\"font-weight:800;font-size:17px;color:#4f46e5;\">").append(formatAmount(total)).append("</div>")
              .append("<div style=\"font-size:11px;color:#16a34a;font-weight:700;\">● Verified &amp; Insured</div>")
              .append("</td>")
              .append("</tr>")
              .append("</table>");
        }

        sb.append("</div>");
        return sb.toString();
    }

    private String vipSupportCard() {
        return "<div style=\"background:#f8fafc;border:1px solid #e2e8f0;border-radius:16px;padding:16px 18px;margin:20px 0;text-align:center;\">"
             + "<span style=\"font-size:13px;color:#475569;\">💬 Have questions about this shipment? <strong>WhatsApp our VIP Concierge:</strong></span><br/>"
             + "<a href=\"https://wa.me/" + supportWhatsapp + "\" style=\"display:inline-block;margin-top:8px;padding:8px 18px;background:#25d366;color:#ffffff;font-weight:800;font-size:12px;border-radius:999px;text-decoration:none;\">"
             + "📱 Open WhatsApp Chat (" + supportPhone + ")"
             + "</a>"
             + "</div>";
    }

    // ─── ULTRA PRO MAX MASTER SHELL (Neutral Studio Luxury Theme) ───
    private String shell(String preheader,
                         String grad1, String grad2,
                         String eyebrow, String badgeEmoji,
                         String heading, String subHeading,
                         String bodyHtml) {
        int year = Year.now().getValue();
        return "<!DOCTYPE html>\n"
            + "<html lang=\"en\">\n"
            + "<head>\n"
            + "<meta charset=\"UTF-8\" />\n"
            + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n"
            + "<title>EntityKart VIP Dispatch</title>\n"
            + "<style>" + CSS + "</style>\n"
            + "</head>\n"
            + "<body>\n"
            + "<!--[if mso]>\n"
            + "<table role=\"presentation\" width=\"640\" align=\"center\" cellpadding=\"0\" cellspacing=\"0\"><tr><td>\n"
            + "<![endif]-->\n"
            + "<span style=\"display:none;max-height:0;overflow:hidden;opacity:0;\">" + esc(preheader) + "</span>\n"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"wrapper\"><tr><td>\n"
            + "<table role=\"presentation\" width=\"640\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" class=\"container\" align=\"center\"><tr><td style=\"padding:0;\">\n"
            + "<div class=\"topglow\"></div>\n"
            + "<div class=\"topbar\">\n"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\"><tr>\n"
            + "<td align=\"left\" style=\"vertical-align:middle;\">\n"
            + "<span class=\"brand-title\">⚡ Entity<span class=\"brand-accent\">Kart</span></span>\n"
            + "<span class=\"brand-tag\">MONOLITH ENTERPRISE</span>\n"
            + "</td>\n"
            + "<td align=\"right\" style=\"vertical-align:middle;\">\n"
            + "<span class=\"syspill\">🟢 Verified Official Dispatch</span>\n"
            + "</td>\n"
            + "</tr></table>\n"
            + "</div>\n"
            + "<div class=\"hero\" style=\"background:linear-gradient(135deg," + grad1 + "," + grad2 + ");\">\n"
            + "<div class=\"eyebrow\">" + eyebrow + "</div>\n"
            + "<div class=\"badge\">" + badgeEmoji + "</div>\n"
            + "<h1>" + heading + "</h1>\n"
            + "<p class=\"sub\">" + subHeading + "</p>\n"
            + "</div>\n"
            + "<div class=\"content\">" + bodyHtml + "</div>\n"
            + "<div class=\"footer\">\n"
            + "<div class=\"trust-badges\">\n"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\"><tr>\n"
            + "<td align=\"center\" width=\"33.33%\"><span class=\"ticon\">🛡️</span><br/><strong>100% Genuine</strong></td>\n"
            + "<td align=\"center\" width=\"33.33%\"><span class=\"ticon\">🚚</span><br/><strong>Express Delivery</strong></td>\n"
            + "<td align=\"center\" width=\"33.33%\"><span class=\"ticon\">🔒</span><br/><strong>256-Bit SSL Safe</strong></td>\n"
            + "</tr></table>\n"
            + "</div>\n"
            + "<div class=\"support-block\">\n"
            + "<strong>Need Assistance?</strong> Our VIP Concierge is here for you 24/7.<br/>\n"
            + "Email: <a href=\"mailto:entitykart@gmail.com\">entitykart@gmail.com</a> &nbsp;|&nbsp; Toll-Free: <strong>1800-ENTITY-KART</strong>\n"
            + "</div>\n"
            + "<div class=\"footer-nav\">\n"
            + "<a href=\"" + frontendUrl + "/products\">Browse Catalog</a> &bull; "
            + "<a href=\"" + frontendUrl + "/orders\">My Orders</a> &bull; "
            + "<a href=\"" + frontendUrl + "/wishlist\">Wishlist</a> &bull; "
            + "<a href=\"" + frontendUrl + "/profile\">Profile Settings</a>\n"
            + "</div>\n"
            + "<div class=\"legal\">\n"
            + "EntityKart Technologies Private Limited • Next-Gen Monolith Commerce Engine<br/>\n"
            + "Dispatched with end-to-end encryption via Verified SMTP Relay.<br/>\n"
            + "&copy; " + year + " EntityKart. All rights reserved.\n"
            + "</div>\n"
            + "</div>\n"
            + "</td></tr></table>\n"
            + "</td></tr></table>\n"
            + "<!--[if mso]>\n"
            + "</td></tr></table>\n"
            + "<![endif]-->\n"
            + "</body>\n"
            + "</html>\n";
    }

    // ─── ULTRA PRO MAX CSS (Neutral Studio Luxury Theme) ───
    private static final String CSS =
        "@import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap');\n"
        + "*{box-sizing:border-box;}\n"
        + "body{margin:0;padding:0;background-color:#f1f5f9;font-family:'Plus Jakarta Sans',-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;-webkit-text-size-adjust:100%;color:#0f172a;}\n"
        + "img{border:0;line-height:100%;outline:none;text-decoration:none;}\n"
        + "table{border-collapse:collapse;}\n"
        + "a{text-decoration:none;}\n"
        + ".wrapper{width:100%;background-color:#f1f5f9;padding:40px 16px;}\n"
        + ".container{max-width:640px;background-color:#ffffff;border-radius:24px;border:1px solid #e2e8f0;overflow:hidden;box-shadow:0 20px 45px -10px rgba(15,23,42,0.08),0 1px 3px 0 rgba(0,0,0,0.04);}\n"
        + ".topglow{height:5px;background:linear-gradient(90deg,#3b82f6 0%,#8b5cf6 50%,#ec4899 100%);font-size:0;line-height:0;}\n"
        + ".topbar{padding:18px 32px;background:#ffffff;border-bottom:1px solid #f1f5f9;}\n"
        + ".brand-title{font-weight:800;font-size:18px;letter-spacing:-0.4px;color:#0f172a;}\n"
        + ".brand-accent{color:#4f46e5;}\n"
        + ".brand-tag{font-size:9.5px;font-weight:700;text-transform:uppercase;letter-spacing:1.2px;color:#64748b;margin-left:8px;padding:3px 8px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:6px;vertical-align:middle;display:inline-block;}\n"
        + ".syspill{display:inline-block;padding:5px 12px;background:#ecfdf5;border:1px solid #a7f3d0;border-radius:999px;font-size:10.5px;font-weight:700;color:#047857;text-transform:uppercase;letter-spacing:0.5px;}\n"
        + ".hero{padding:38px 32px;text-align:center;color:#ffffff;}\n"
        + ".eyebrow{display:inline-block;padding:4px 14px;background:rgba(255,255,255,0.22);border:1px solid rgba(255,255,255,0.4);border-radius:999px;font-size:10.5px;font-weight:800;letter-spacing:1.8px;text-transform:uppercase;color:#ffffff;margin-bottom:14px;}\n"
        + ".badge{width:68px;height:68px;line-height:68px;border-radius:20px;background:rgba(255,255,255,0.25);border:1px solid rgba(255,255,255,0.4);font-size:32px;display:inline-block;margin-bottom:16px;box-shadow:0 8px 24px rgba(0,0,0,0.15);}\n"
        + ".hero h1{margin:0 0 8px;font-weight:800;font-size:25px;color:#ffffff;letter-spacing:-0.6px;line-height:1.25;}\n"
        + ".hero .sub{margin:0;font-size:14.5px;color:rgba(255,255,255,0.95);line-height:1.5;}\n"
        + ".content{padding:34px 34px 16px;color:#334155;}\n"
        + ".content p{margin:0 0 14px;font-size:14.5px;line-height:1.65;color:#475569;}\n"
        + ".greeting{font-size:17px;color:#0f172a;font-weight:800;margin-bottom:12px;}\n"
        + ".credentials-card{background:#f8fafc;border:1.5px solid #e2e8f0;border-radius:18px;padding:20px 22px;margin:22px 0;box-shadow:0 4px 12px rgba(0,0,0,0.02);}\n"
        + ".credentials-header{font-weight:800;font-size:14px;color:#0f172a;margin-bottom:14px;display:flex;align-items:center;letter-spacing:0.3px;}\n"
        + ".cred-icon{margin-right:8px;font-size:16px;}\n"
        + ".pass-badge{font-family:'Courier New',monospace;font-size:14.5px;font-weight:800;background:#e0e7ff;color:#3730a3;padding:4px 12px;border-radius:6px;border:1px solid #c7d2fe;letter-spacing:1px;}\n"
        + ".security-callout{margin-top:14px;padding:10px 14px;background:#ffffff;border:1px solid #e2e8f0;border-radius:10px;font-size:12px;color:#64748b;line-height:1.55;}\n"
        + ".instruction-box{background:#f1f5f9;border-radius:16px;padding:18px 20px;margin:20px 0;border:1px solid #e2e8f0;}\n"
        + ".instruction-title{font-weight:800;font-size:13.5px;color:#0f172a;margin-bottom:12px;letter-spacing:0.3px;}\n"
        + ".steps-table td{padding:6px 0;font-size:13px;line-height:1.55;color:#475569;vertical-align:top;}\n"
        + ".step-num{width:28px;font-size:16px;}\n"
        + ".receipt{border:1px solid #e2e8f0;border-radius:16px;background:#f8fafc;padding:8px 22px;margin:22px 0;box-shadow:0 2px 6px rgba(0,0,0,0.02);}\n"
        + ".receipt-table{width:100%;}\n"
        + ".receipt-row td{padding:11px 0;font-size:14px;border-bottom:1px solid #f1f5f9;}\n"
        + ".receipt-row:last-child td{border-bottom:none;}\n"
        + ".receipt-row .label{color:#64748b;font-weight:500;}\n"
        + ".receipt-row .value{color:#0f172a;font-weight:700;text-align:right;}\n"
        + ".pill{display:inline-block;padding:4px 12px;border-radius:999px;font-size:11px;font-weight:800;letter-spacing:0.5px;text-transform:uppercase;}\n"
        + ".notice{border-radius:14px;padding:15px 18px;font-size:13.5px;line-height:1.6;margin:18px 0;border-left:4px solid currentColor;}\n"
        + ".codebox{background:#f8fafc;border:2px dashed #6366f1;border-radius:16px;padding:22px;text-align:center;font-family:'Courier New',monospace;font-size:36px;font-weight:800;letter-spacing:8px;color:#4338ca;margin:20px 0;box-shadow:0 4px 16px rgba(99,102,241,0.10);}\n"
        + ".stars{text-align:center;font-size:24px;letter-spacing:6px;color:#f59e0b;margin:6px 0;}\n"
        + ".btn-wrap{text-align:center;margin:28px 0 12px;}\n"
        + ".btn{display:inline-block;padding:16px 38px;border-radius:12px;color:#ffffff !important;text-decoration:none;font-weight:800;font-size:14.5px;box-shadow:0 10px 25px -5px rgba(79,70,229,0.4);letter-spacing:0.5px;}\n"
        + ".perks-grid{width:100%;margin:14px 0 20px;}\n"
        + ".perks-grid td{text-align:center;padding:14px 8px;font-size:12px;color:#334155;width:25%;background:#f8fafc;border-radius:12px;border:1px solid #e2e8f0;}\n"
        + ".perks-grid .picon{font-size:22px;display:block;margin-bottom:6px;}\n"
        + ".perks-grid .psub{font-size:10px;color:#64748b;}\n"
        + ".footer{padding:30px 32px 36px;background:#f8fafc;border-top:1px solid #e2e8f0;text-align:center;}\n"
        + ".trust-badges{margin-bottom:20px;padding-bottom:18px;border-bottom:1px solid #e2e8f0;font-size:11.5px;color:#475569;}\n"
        + ".trust-badges .ticon{font-size:18px;display:inline-block;margin-bottom:4px;}\n"
        + ".support-block{font-size:12px;color:#475569;line-height:1.65;margin-bottom:16px;}\n"
        + ".support-block a{color:#4f46e5;font-weight:700;}\n"
        + ".footer-nav{font-size:12px;color:#64748b;margin-bottom:14px;}\n"
        + ".footer-nav a{color:#475569;font-weight:600;margin:0 4px;}\n"
        + ".footer-nav a:hover{color:#4f46e5;}\n"
        + ".legal{color:#94a3b8;font-size:11px;line-height:1.7;}\n"
        + "@media only screen and (max-width:600px){\n"
        + ".hero{padding:28px 20px 30px;}\n"
        + ".content{padding:24px 20px 8px;}\n"
        + ".footer{padding:22px 20px 28px;}\n"
        + ".hero h1{font-size:21px;}\n"
        + ".codebox{font-size:26px;letter-spacing:5px;padding:16px;}\n"
        + ".perks-grid td{width:50%;display:inline-block;margin-bottom:8px;}\n"
        + "}";

    private String receipt(String... rows) {
        StringBuilder sb = new StringBuilder(
            "<div class=\"receipt\"><table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">");
        for (String r : rows) sb.append(r);
        sb.append("</table></div>");
        return sb.toString();
    }

    private String row(String label, String value) {
        return "<tr class=\"receipt-row\"><td class=\"label\">" + label
             + "</td><td class=\"value\">" + value + "</td></tr>";
    }

    private String pillRow(String label, String value, String pillStyle) {
        return "<tr class=\"receipt-row\"><td class=\"label\">" + label
             + "</td><td class=\"value\"><span class=\"pill\" style=\"" + pillStyle + "\">"
             + value + "</span></td></tr>";
    }

    private String btn(String label, String href, String background) {
        return "<div class=\"btn-wrap\">"
             + "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" align=\"center\"><tr>"
             + "<td style=\"border-radius:12px;background:" + background + ";\">"
             + "<a href=\"" + href + "\" class=\"btn\" style=\"background:" + background + ";\">"
             + label + "</a></td></tr></table></div>";
    }

    private String formatAmount(Double amount) {
        if (amount == null) return "&mdash;";
        return "&#8377;" + String.format("%,.2f", amount);
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
}
