package com.entitykart.monolith.service;

import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final WhatsAppService whatsAppService;
    private final com.entitykart.monolith.repository.UserRepository userRepository;
    private final com.entitykart.monolith.repository.OrderRepository orderRepository;
    private final com.entitykart.monolith.repository.OrderItemRepository orderItemRepository;
    private final com.entitykart.monolith.repository.ProductRepository productRepository;
    private final com.entitykart.monolith.repository.AddressRepository addressRepository;
    private final com.entitykart.monolith.repository.PaymentRepository paymentRepository;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private InvoiceService invoiceService;

    @org.springframework.beans.factory.annotation.Autowired
    public NotificationService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            SmsService smsService,
            WhatsAppService whatsAppService,
            com.entitykart.monolith.repository.UserRepository userRepository,
            com.entitykart.monolith.repository.OrderRepository orderRepository,
            com.entitykart.monolith.repository.OrderItemRepository orderItemRepository,
            com.entitykart.monolith.repository.ProductRepository productRepository,
            com.entitykart.monolith.repository.AddressRepository addressRepository,
            com.entitykart.monolith.repository.PaymentRepository paymentRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
        this.smsService = smsService;
        this.whatsAppService = whatsAppService;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.addressRepository = addressRepository;
        this.paymentRepository = paymentRepository;
    }

    public NotificationService(
            NotificationRepository notificationRepository,
            EmailService emailService,
            SmsService smsService,
            WhatsAppService whatsAppService,
            com.entitykart.monolith.repository.UserRepository userRepository,
            com.entitykart.monolith.repository.OrderRepository orderRepository,
            com.entitykart.monolith.repository.OrderItemRepository orderItemRepository,
            com.entitykart.monolith.repository.ProductRepository productRepository
    ) {
        this(notificationRepository, emailService, smsService, whatsAppService,
                userRepository, orderRepository, orderItemRepository, productRepository, null, null);
    }

    public void setInvoiceService(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    public static final String VIP_CARD_IMAGE_URL = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_vip_card.jpg";
    public static final String BRAND_AVATAR_IMAGE_URL = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141968/entitykart_brand_avatar.jpg";
    public static final String GEMINI_AVATAR_IMAGE_URL = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141967/entitykart_gemini_avatar.jpg";
    public static final String DEFAULT_PRODUCT_IMAGE_URL = "https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141969/entitykart_product_aurora_headphones.jpg";

    @Transactional
    public void sendAndSave(Long userId, String email, String subject,
                             String htmlBody, NotificationEntity.NotificationType type,
                             Long orderId, Double amount, String paymentMethod, String txnRef) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setEmail(email);
        notification.setSubject(subject);
        notification.setMessage(htmlBody);
        notification.setType(type);
        notification.setStatus(NotificationEntity.NotificationStatus.PENDING);
        notification.setIsRead(false);
        notification.setOrderId(orderId);
        notification.setAmount(amount);
        notification.setPaymentMethod(paymentMethod);
        notification.setTransactionRef(txnRef);
        notification.setCreatedAt(LocalDateTime.now());
        NotificationEntity saved = notificationRepository.save(notification);

        try {
            emailService.sendHtmlEmail(email, subject, htmlBody);
            saved.setStatus(NotificationEntity.NotificationStatus.SENT);
            saved.setSentAt(LocalDateTime.now());
            notificationRepository.save(saved);
            log.info("Notification dispatched: type={}, to={}, subject={}, orderId={}", type, email, subject, orderId);
        } catch (Exception e) {
            saved.setStatus(NotificationEntity.NotificationStatus.FAILED);
            saved.setErrorMessage(e.getMessage());
            notificationRepository.save(saved);
            log.error("Failed to dispatch notification: type={}, to={}, error={}", type, email, e.getMessage());
        }
    }

    @Transactional
    public void sendAndSave(Long userId, String email, String subject,
                             String htmlBody, NotificationEntity.NotificationType type) {
        sendAndSave(userId, email, subject, htmlBody, type, null, null, null, null);
    }

    private static final ThreadLocal<String> CHANNEL_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<String> TARGET_PHONE_OVERRIDE = new ThreadLocal<>();

    public void setChannelOverride(String channel) {
        CHANNEL_OVERRIDE.set(channel);
    }

    public void clearChannelOverride() {
        CHANNEL_OVERRIDE.remove();
    }

    public void setTargetPhoneOverride(String phone) {
        if (phone != null && !phone.isBlank()) {
            TARGET_PHONE_OVERRIDE.set(normalizePhone(phone));
        }
    }

    public void clearTargetPhoneOverride() {
        TARGET_PHONE_OVERRIDE.remove();
    }

    public void sendSmsAlert(String phone, String text) {
        sendSmsAlert(phone, text, null);
    }

    public void sendSmsAlert(String phone, String text, com.entitykart.monolith.model.SmsPurpose purpose) {
        sendSmsAlert(phone, text, text, null, purpose);
    }

    public void sendSmsAlert(String phone, String smsText, String whatsappText, String mediaImageUrl, com.entitykart.monolith.model.SmsPurpose purpose) {
        if (phone != null && !phone.isBlank()) {
            String normalized = normalizePhone(phone);
            if (normalized != null && !normalized.isBlank()) {
                String activeChannel = CHANNEL_OVERRIDE.get();
                if (activeChannel == null || activeChannel.isBlank()) {
                    activeChannel = "ALL";
                }

                // 1. Dispatch SMS only when channel is SMS or ALL (NEVER when WHATSAPP)
                boolean smsDispatched = false;
                if (!"WHATSAPP".equalsIgnoreCase(activeChannel) && smsService != null) {
                    smsService.sendSms(normalized, smsText, purpose);
                    smsDispatched = true;
                    log.info("SMS dispatched [{}] to {}: {}", purpose != null ? purpose : "AUTO", normalized, smsText);
                }

                // 2. Dispatch WhatsApp only when channel is WHATSAPP or ALL (NEVER when SMS)
                if (!"SMS".equalsIgnoreCase(activeChannel) && whatsAppService != null) {
                    boolean waOk = false;
                    if (mediaImageUrl != null && !mediaImageUrl.isBlank()) {
                        waOk = whatsAppService.sendMediaMessage(normalized, mediaImageUrl, whatsappText != null ? whatsappText : smsText);
                    } else {
                        waOk = whatsAppService.sendMessage(normalized, whatsappText != null ? whatsappText : smsText);
                    }

                    // 3. Real-time enterprise omnichannel failover:
                    // If WhatsApp delivery failed (e.g. Meta Error 131030 sandbox allowed-list block or network failure)
                    // and SMS was not already dispatched, immediately failover to SMS (Jio SIM Gateway) so user never loses alert!
                    if (!waOk && !smsDispatched && smsService != null) {
                        log.warn("⚠️ [Omnichannel Failover] WhatsApp delivery failed for {}. Triggering automatic failover to SMS Gateway (Jio SIM) to guarantee 100% SLA delivery.", normalized);
                        smsService.sendSms(normalized, smsText, purpose);
                    }
                }
            }
        }
    }

    public String resolveUserPhone(Long userId) {
        String overridePhone = TARGET_PHONE_OVERRIDE.get();
        if (overridePhone != null && !overridePhone.isBlank()) {
            return overridePhone;
        }

        if (userId != null) {
            try {
                var userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    String p = userOpt.get().getContactNum();
                    if (p != null && !p.isBlank()) {
                        return normalizePhone(p);
                    }
                }
            } catch (Exception e) {
                log.warn("Could not resolve phone for userId={}: {}", userId, e.getMessage());
            }
        }
        return null;
    }

    public String resolveOrderCustomerPhone(Long orderId, Long customerId) {
        String overridePhone = TARGET_PHONE_OVERRIDE.get();
        if (overridePhone != null && !overridePhone.isBlank()) {
            return overridePhone;
        }

        if (customerId != null) {
            String phone = resolveUserPhone(customerId);
            if (phone != null) return phone;
        }
        if (orderId != null && orderRepository != null) {
            try {
                var orderOpt = orderRepository.findById(orderId);
                if (orderOpt.isPresent()) {
                    var order = orderOpt.get();
                    if (order.getCustomerId() != null) {
                        String phone = resolveUserPhone(order.getCustomerId());
                        if (phone != null) return phone;
                    }
                    if (order.getAddressId() != null && addressRepository != null) {
                        var addrOpt = addressRepository.findById(order.getAddressId());
                        if (addrOpt.isPresent() && addrOpt.get().getPhone() != null && !addrOpt.get().getPhone().isBlank()) {
                            return normalizePhone(addrOpt.get().getPhone());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Could not resolve phone from orderId={}: {}", orderId, e.getMessage());
            }
        }
        if (customerId != null && addressRepository != null) {
            try {
                var addrs = addressRepository.findByUserId(customerId);
                if (addrs != null && !addrs.isEmpty() && addrs.get(0).getPhone() != null && !addrs.get(0).getPhone().isBlank()) {
                    return normalizePhone(addrs.get(0).getPhone());
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        if (digits.startsWith("91") && digits.length() == 12) {
            return digits.substring(2);
        }
        if (digits.startsWith("0") && digits.length() == 11) {
            return digits.substring(1);
        }
        return digits;
    }

    public String formatSms(String icon, String trialText, String fullText) {
        if (smsService != null && smsService.isTrialMode()) {
            return icon + " " + trialText;
        }
        return icon + " " + fullText;
    }

    public List<EmailService.EmailProductItem> resolveOrderItems(Long orderId) {
        if (orderId == null || orderItemRepository == null) {
            return List.of();
        }
        try {
            List<com.entitykart.monolith.entity.OrderItemEntity> items = orderItemRepository.findByOrderId(orderId);
            if (items == null || items.isEmpty()) {
                return List.of();
            }
            return items.stream().map(item -> {
                String name = "Product #" + item.getProductId();
                String brand = "EntityKart Select";
                String imgUrl = null;
                double price = item.getPrice() != null ? item.getPrice() : 0.0;
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;

                if (item.getProductId() != null && productRepository != null) {
                    var prodOpt = productRepository.findById(item.getProductId());
                    if (prodOpt.isPresent()) {
                        var p = prodOpt.get();
                        if (p.getProductName() != null && !p.getProductName().isBlank()) {
                            name = p.getProductName();
                        }
                        if (p.getBrand() != null && !p.getBrand().isBlank()) {
                            brand = p.getBrand();
                        }
                        imgUrl = p.getMainImageURL();
                    }
                }
                return new EmailService.EmailProductItem(name, brand, imgUrl, qty, price);
            }).toList();
        } catch (Exception e) {
            log.warn("Could not resolve order items for orderId={}: {}", orderId, e.getMessage());
            return List.of();
        }
    }

    public String resolveOrderAddress(Long orderId, Long customerId, String fallbackName) {
        String safeName = (fallbackName != null && !fallbackName.isBlank()) ? fallbackName : "Valued Customer";
        if (orderId != null && orderRepository != null && addressRepository != null) {
            try {
                var orderOpt = orderRepository.findById(orderId);
                if (orderOpt.isPresent() && orderOpt.get().getAddressId() != null) {
                    var addrOpt = addressRepository.findById(orderOpt.get().getAddressId());
                    if (addrOpt.isPresent()) {
                        var a = addrOpt.get();
                        return (a.getFullName() != null && !a.getFullName().isBlank() ? a.getFullName() : safeName)
                                + ", " + a.getStreetAddress() + ", " + a.getCity() + ", " + a.getState() + " - " + a.getZipCode();
                    }
                }
            } catch (Exception e) {
                log.warn("Could not resolve address for orderId={}: {}", orderId, e.getMessage());
            }
        }
        if (customerId != null && addressRepository != null) {
            try {
                var addrs = addressRepository.findByUserId(customerId);
                if (addrs != null && !addrs.isEmpty()) {
                    var a = addrs.get(0);
                    return (a.getFullName() != null && !a.getFullName().isBlank() ? a.getFullName() : safeName)
                            + ", " + a.getStreetAddress() + ", " + a.getCity() + ", " + a.getState() + " - " + a.getZipCode();
                }
            } catch (Exception e) {
                log.warn("Could not resolve customer address for customerId={}: {}", customerId, e.getMessage());
            }
        }
        return safeName + ", Registered Delivery Address on File";
    }

    private String formatOrderTimestamp(LocalDateTime time) {
        LocalDateTime t = time != null ? time : LocalDateTime.now();
        return t.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")) + " IST";
    }

    private String buildOrderPlacedWhatsAppText(Long orderId, Long customerId, String safeName, Double total,
                                                List<EmailService.EmailProductItem> items, String deliveryAddress,
                                                String paymentMode) {
        // Dynamic Customer ID resolution
        if (customerId == null && orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent()) customerId = o.get().getCustomerId();
            } catch (Exception ignored) {}
        }

        // Dynamic Customer Name resolution
        if ((safeName == null || safeName.isBlank() || safeName.equalsIgnoreCase("Valued Customer") || safeName.equalsIgnoreCase("Customer"))
                && customerId != null && userRepository != null) {
            try {
                var u = userRepository.findById(customerId);
                if (u.isPresent() && u.get().getName() != null && !u.get().getName().isBlank()) {
                    safeName = u.get().getName();
                }
            } catch (Exception ignored) {}
        }
        if (safeName == null || safeName.isBlank()) safeName = "Valued Customer";

        // Dynamic Total resolution
        if ((total == null || total <= 0) && orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent() && o.get().getTotalAmount() != null) total = o.get().getTotalAmount();
            } catch (Exception ignored) {}
        }

        double net = (total != null && total > 0) ? total : 0.0;
        double itemTotal = net > 0 ? (net / 1.18) : 0.0;
        double igst = net - itemTotal;

        // Dynamic Items resolution
        if ((items == null || items.isEmpty()) && orderId != null) {
            items = resolveOrderItems(orderId);
        }

        String orderDateStr = formatOrderTimestamp(LocalDateTime.now());
        String addr = (deliveryAddress != null && !deliveryAddress.isBlank())
                ? deliveryAddress
                : resolveOrderAddress(orderId, customerId, safeName);

        // Dynamic Payment Mode resolution
        if ((paymentMode == null || paymentMode.isBlank()) && orderId != null && paymentRepository != null) {
            try {
                var payOpt = paymentRepository.findByOrderId(orderId);
                if (payOpt.isPresent() && payOpt.get().getPaymentMode() != null) {
                    paymentMode = payOpt.get().getPaymentMode().name();
                }
            } catch (Exception ignored) {}
        }

        String payModeStr = (paymentMode != null && !paymentMode.isBlank()) ? paymentMode.toUpperCase() : "ONLINE PREPAID";
        if (payModeStr.contains("COD")) {
            payModeStr = "Cash on Delivery (COD)";
        } else if (payModeStr.contains("UPI")) {
            payModeStr = "Instant UPI (Google Pay / PhonePe / Paytm)";
        } else if (payModeStr.contains("CARD") || payModeStr.contains("CREDIT") || payModeStr.contains("DEBIT")) {
            payModeStr = "Debit/Credit Card (256-Bit SSL)";
        } else if (payModeStr.contains("RAZORPAY")) {
            payModeStr = "Razorpay Secure Gateway (UPI/Cards)";
        }

        String payStatusStr = payModeStr.contains("COD") ? "● UNPAID (Collect upon Delivery)" : "● PAID & VERIFIED";
        String custIdStr = (customerId != null) ? "#CUST-" + customerId : "#CUST-VIP";

        StringBuilder sb = new StringBuilder();
        sb.append("🛍️ *ORDER PLACED & CONFIRMED* 🛍️\n");
        sb.append("Official GST Tax Invoice & Order Acknowledgement — EntityKart\n\n");
        sb.append("Dear *").append(safeName).append("*,\n\n");
        sb.append("Woohoo! We have received your Order *#").append(orderId).append("*. Our fulfillment specialists are preparing your package with utmost care.\n\n");
        sb.append("____________________\n");
        sb.append("📋 *ORDER SPECIFICATIONS & TAX BREAKDOWN*\n");
        sb.append("____________________\n\n");
        sb.append("• Customer ID: ").append(custIdStr).append("\n");
        sb.append("• Customer Name: ").append(safeName).append("\n");
        sb.append("• Order Reference: #").append(orderId).append("\n");
        sb.append("• Order Date: ").append(orderDateStr).append("\n");

        boolean isMultiItem = (items != null && items.size() > 1);
        if (items != null && !items.isEmpty()) {
            var it = items.get(0);
            if (isMultiItem) {
                sb.append("• Package Item: 🛍️ Item 1 of ").append(items.size()).append("\n");
            }
            sb.append("• Item: ").append(it.productName() != null ? it.productName() : "Selected Item").append("\n");
            sb.append("• Quantity: ").append(it.quantity() > 0 ? it.quantity() : 1).append(" Unit(s)\n");
            double itPrice = it.price() * (it.quantity() > 0 ? it.quantity() : 1);
            sb.append("• Item Price: ₹").append(String.format("%.2f", itPrice)).append("\n");
        } else {
            sb.append("• Item: EntityKart Order Item(s)\n");
            sb.append("• Quantity: 1 Unit(s)\n");
        }

        sb.append("• Warranty: 1-Year Comprehensive Manufacturer Warranty\n");
        sb.append("• Payment Mode: ").append(payModeStr).append("\n");
        sb.append("• Payment Status: ").append(payStatusStr).append("\n");
        sb.append("• Item Total: ₹").append(String.format("%.2f", itemTotal)).append("\n");
        sb.append("• IGST (18%): ₹").append(String.format("%.2f", igst)).append("\n");
        sb.append("• Net Payable: ₹").append(String.format("%.2f", net)).append("\n\n");
        sb.append("📍 *Delivery Address:*\n").append(addr).append("\n\n");

        // User explicit requirement: "Invoice Download link isko ek hi bar karna hai. wo bhi last me ok."
        // Single item: this message is the last message -> include download link!
        // Multi-item: the invoice download link will be dispatched in the LAST album item message!
        if (!isMultiItem) {
            sb.append("📄 *Download GST Tax Invoice:*\n");
            sb.append("https://entitykart.com/invoices/INV-").append(orderId).append(".pdf\n\n");
        }

        sb.append("📍 *Track Order Live:*\n");
        sb.append("https://entitykart.com/orders/").append(orderId).append("\n\n");
        sb.append("✨ Thank you for choosing 🛍️ Entitykart!");

        return sb.toString();
    }

    private String buildOrderDeliveredWhatsAppText(Long orderId, String safeName, List<EmailService.EmailProductItem> items, String deliveryOtp) {
        String firstItemName = "EntityKart Select Item(s)";
        if (items != null && !items.isEmpty() && items.get(0).productName() != null && !items.get(0).productName().isBlank()) {
            firstItemName = items.get(0).productName();
            if (items.size() > 1) {
                firstItemName += " + " + (items.size() - 1) + " more item(s)";
            }
        } else if (orderId != null) {
            List<EmailService.EmailProductItem> resolved = resolveOrderItems(orderId);
            if (resolved != null && !resolved.isEmpty() && resolved.get(0).productName() != null) {
                firstItemName = resolved.get(0).productName();
                if (resolved.size() > 1) {
                    firstItemName += " + " + (resolved.size() - 1) + " more item(s)";
                }
            }
        }
        String otpInfo = (deliveryOtp != null && !deliveryOtp.isBlank())
                ? "(Verified via OTP " + deliveryOtp + ")"
                : "(Verified Doorstep Handover)";
        String timeStr = formatOrderTimestamp(LocalDateTime.now());
        String returnWindow = LocalDateTime.now().plusDays(7).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"));

        return "🎉 *ORDER DELIVERED SUCCESSFULLY* 🎉\n" +
                "Handover Complete & Warranty Active — 🛍️ Entitykart\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "Your package for Order *#EK-" + orderId + "* has been successfully handed over to you!\n\n" +
                "____________________\n" +
                "📦 *DELIVERED SHIPMENT DOSSIER*\n" +
                "____________________\n\n" +
                "• Order ID: #EK-" + orderId + "\n" +
                "• Product: " + firstItemName + "\n" +
                "• Received By: " + safeName + " " + otpInfo + "\n" +
                "• Timestamp: " + timeStr + "\n\n" +
                "____________________\n" +
                "🛡️ *WARRANTY & POST-PURCHASE*\n" +
                "____________________\n\n" +
                "• Warranty Status: ● 1-YEAR COMPREHENSIVE WARRANTY ACTIVE\n" +
                "• 7-Day Return/Exchange Window: Open until " + returnWindow + "\n" +
                "• Rate & Review Bonus: Share your feedback & earn 50 Coins!\n\n" +
                "⭐ *Review Your Purchase:*\n" +
                "https://entitykart.com/reviews/EK-" + orderId + "\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";
    }

    private String buildPaymentSuccessWhatsAppText(Long orderId, String safeName, String txnRef, Double amount, String paymentMode) {
        double paidAmt = (amount != null && amount > 0) ? amount : 0.0;
        if (paidAmt <= 0 && orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent() && o.get().getTotalAmount() != null) {
                    paidAmt = o.get().getTotalAmount();
                }
            } catch (Exception ignored) {}
        }
        String safeTxn = (txnRef != null && !txnRef.isBlank()) ? txnRef : ("pay_EK" + orderId + (System.currentTimeMillis() % 1000000));
        String digits = safeTxn.replaceAll("[^0-9]", "");
        String rrn = digits.length() >= 6 ? digits : String.valueOf(System.currentTimeMillis() % 10000000000L);

        String payModeStr = (paymentMode != null && !paymentMode.isBlank()) ? paymentMode.toUpperCase() : "ONLINE PAYMENT";
        if (payModeStr.contains("UPI")) {
            payModeStr = "Instant UPI (Google Pay / PhonePe / Paytm)";
        } else if (payModeStr.contains("CARD") || payModeStr.contains("CREDIT") || payModeStr.contains("DEBIT")) {
            payModeStr = "Debit / Credit Card (256-Bit SSL)";
        } else if (payModeStr.contains("COD")) {
            payModeStr = "Cash on Delivery (COD)";
        } else if (payModeStr.contains("RAZORPAY")) {
            payModeStr = "Razorpay Secure Gateway (UPI/Cards/NetBanking)";
        }

        return "💳 *PAYMENT CONFIRMED & VERIFIED* 💳\n" +
                "Official Transaction Receipt — 🛍️ Entitykart\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "We have successfully processed and settled your payment for Order *#EK-" + orderId + "*.\n\n" +
                "____________________\n" +
                "🧾 *TRANSACTION BREAKDOWN*\n" +
                "____________________\n\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• Customer: " + safeName + "\n" +
                "• Total Paid: ₹" + String.format("%.2f", paidAmt) + "\n" +
                "• Payment Gateway: EntityKart / Razorpay Secure\n" +
                "• Payment Mode: " + payModeStr + "\n" +
                "• Transaction ID: " + safeTxn + "\n" +
                "• Bank Reference (RRN / Txn): " + safeTxn + "\n" +
                "• Security: 256-Bit SSL End-to-End Encrypted\n" +
                "• Status: ● SETTLED & VERIFIED\n\n" +
                "📄 *Official Tax Invoice Available in Account:*\n" +
                "https://entitykart.com/account/orders/" + orderId + "\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";
    }

    private String buildPaymentSuccessWhatsAppText(Long orderId, String safeName, String txnRef, Double amount) {
        String paymentMode = null;
        if (orderId != null && paymentRepository != null) {
            try {
                var payOpt = paymentRepository.findByOrderId(orderId);
                if (payOpt.isPresent() && payOpt.get().getPaymentMode() != null) {
                    paymentMode = payOpt.get().getPaymentMode().name();
                }
            } catch (Exception ignored) {}
        }
        return buildPaymentSuccessWhatsAppText(orderId, safeName, txnRef, amount, paymentMode);
    }

    public void handleOrderPlaced(Long orderId, Long customerId, String email,
                                  String name, Double total) {
        handleOrderPlaced(orderId, customerId, email, name, total, null, null, null);
    }

    public void handleOrderPlaced(Long orderId, Long customerId, String email,
                                  String name, Double total, String paymentMode,
                                  String deliveryAddressParam, List<com.entitykart.monolith.dto.response.CartItemDTO> cartItems) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "✅ Order #" + orderId + " Confirmed – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        if ((items == null || items.isEmpty()) && cartItems != null && !cartItems.isEmpty()) {
            items = cartItems.stream().map(c -> new EmailService.EmailProductItem(
                    c.getProductName() != null ? c.getProductName() : "Product #" + c.getProductId(),
                    "EntityKart Select",
                    c.getMainImageURL(),
                    c.getQuantity() != null ? c.getQuantity() : 1,
                    c.getPrice() != null ? c.getPrice() : 0.0
            )).toList();
        }

        String body = emailService.buildOrderPlacedEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.ORDER_PLACED,
                orderId, total, paymentMode, null);

        String smsText = formatSms("🛍️",
                "EK Order #" + orderId + ": INR " + String.format("%.2f", total != null ? total : 0.0) + " Placed!",
                "EntityKart Order Placed: Woohoo! Order #" + orderId + " of INR " + String.format("%.2f", total != null ? total : 0.0) + " is successfully placed. 📦 Packing with care. Track: https://entitykart.com/orders/" + orderId + " 🚀");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String deliveryAddress = (deliveryAddressParam != null && !deliveryAddressParam.isBlank())
                ? deliveryAddressParam
                : resolveOrderAddress(orderId, customerId, safeName);
        String waText = buildOrderPlacedWhatsAppText(orderId, customerId, safeName, total, items, deliveryAddress, paymentMode);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
        dispatchRemainingOrderItemsWhatsAppAlbum(customerPhone, items, orderId, customerId, safeName, total, paymentMode, deliveryAddress);
        dispatchOrderInvoicePdfWhatsApp(customerPhone, orderId);
    }

    public void handleOrderConfirmed(Long orderId, Long customerId, String email,
                                     String name, Double total) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "📦 Order #" + orderId + " has been Confirmed – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildOrderConfirmedEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.ORDER_CONFIRMED);

        String smsText = formatSms("✅",
                "EK Order #" + orderId + ": Confirmed!",
                "EntityKart Confirmed: Order #" + orderId + " is confirmed and verified! 💳 Payment received. Our warehouse is preparing your parcel. Thank you for shopping with us! ✨");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildWhatsAppOrderText("✅", "ORDER CONFIRMED & ALLOCATED", "Inventory Reserved & Handover Scheduled",
                "ALLOCATION DOSSIER", orderId, safeName, total, items,
                "CONFIRMED & ALLOCATED", "https://entitykart.com/orders/" + orderId, customerPhone);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
        dispatchRemainingOrderItemsWhatsAppAlbum(customerPhone, items, orderId);
    }

    public void handleOrderShipped(Long orderId, Long customerId, String email,
                                   String name, Double total) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "🚚 Order #" + orderId + " Shipped! It's on its way – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildOrderShippedEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.ORDER_SHIPPED);

        String smsText = formatSms("🚚",
                "EK Order #" + orderId + ": Shipped!",
                "EntityKart on the Move: Exciting news! Order #" + orderId + " has been SHIPPED. 📦 En route to your address. Track live: https://entitykart.com/orders/" + orderId + " 💨");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildWhatsAppOrderText("✈️", "SHIPMENT IN TRANSIT", "Dispatched via Priority Air Cargo",
                "LOGISTICS DISPATCH DOSSIER", orderId, safeName, total, items,
                "SHIPPED — EN ROUTE", "https://entitykart.com/orders/" + orderId, customerPhone);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
        dispatchRemainingOrderItemsWhatsAppAlbum(customerPhone, items, orderId);
    }

    public void handleOrderDelivered(Long orderId, Long customerId, String email,
                                     String name, Double total) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "🎉 Order #" + orderId + " Delivered Successfully – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildOrderDeliveredEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.ORDER_DELIVERED);

        String smsText = formatSms("🎉",
                "EK Order #" + orderId + ": Delivered!",
                "EntityKart Delivered: Package arrived! Order #" + orderId + " has been successfully delivered. 💖 Hope you love it! Share review: https://entitykart.com/reviews 🌟");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildOrderDeliveredWhatsAppText(orderId, safeName, items, null);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
        dispatchRemainingOrderItemsWhatsAppAlbum(customerPhone, items, orderId);
    }

    public void handleOrderCancelled(Long orderId, Long customerId, String email,
                                     String name, Double total) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "❌ Order #" + orderId + " Cancelled – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildOrderCancelledEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.ORDER_CANCELLED);

        String smsText = formatSms("❌",
                "EK Order #" + orderId + ": Cancelled!",
                "EntityKart Notice: Order #" + orderId + " (INR " + String.format("%.2f", total != null ? total : 0.0) + ") cancelled as requested. 💳 If prepaid, refund reflects in 3-5 days.");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildWhatsAppOrderText("❌", "ORDER CANCELLATION NOTICE", "Refund & Cancellation Confirmed",
                "REFUND SUMMARY DOSSIER", orderId, safeName, total, items,
                "CANCELLED (Refund Initiated)", "https://entitykart.com/orders/" + orderId, customerPhone);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleOrderReturned(Long orderId, Long customerId, String email,
                                    String name, Double total) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "📦 Return for Order #" + orderId + " Initiated – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildOrderReturnedEmail(safeName, orderId, total, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.RETURN_REQUESTED);

        String smsText = formatSms("🔄",
                "EK Order #" + orderId + ": Return Pickup",
                "EntityKart Returns: Return request accepted for Order #" + orderId + ". 📦 Courier executive will arrive for pickup shortly. Keep original tags. 🏷️");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildWhatsAppOrderText("🔄", "RETURN PICKUP SCHEDULED", "Reverse Logistics In Progress",
                "REVERSE LOGISTICS DOSSIER", orderId, safeName, total, items,
                "RETURN PICKUP IN PROGRESS", "https://entitykart.com/orders/" + orderId, customerPhone);

        String productImg = resolveFirstItemImage(items);
        sendSmsAlert(customerPhone, smsText, waText, productImg, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handlePaymentSuccess(Long orderId, Long customerId, String email,
                                      String name, String txnRef, Double amount) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "💳 Payment Confirmed for Order #" + orderId + " – EntityKart";
        List<EmailService.EmailProductItem> items = resolveOrderItems(orderId);
        String body = emailService.buildPaymentSuccessEmail(safeName, orderId, txnRef, amount, items);
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.PAYMENT_SUCCESS,
                orderId, amount, "ONLINE_PAYMENT", txnRef);

        String smsText = formatSms("💳",
                "EK Order #" + orderId + ": Paid INR " + String.format("%.2f", amount != null ? amount : 0.0),
                "EntityKart Payment Success: Payment of INR " + String.format("%.2f", amount != null ? amount : 0.0) + " confirmed for Order #" + orderId + "! 🔖 Ref: " + txnRef + ". 100% Encrypted & Verified. ✨");

        String customerPhone = resolveOrderCustomerPhone(orderId, customerId);
        String waText = buildPaymentSuccessWhatsAppText(orderId, safeName, txnRef, amount);

        sendSmsAlert(customerPhone, smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handlePaymentFailed(Long orderId, Long customerId, String email, String name) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String subject = "⚠️ Payment Failed for Order #" + orderId + " – EntityKart";
        String body = emailService.buildPaymentFailedEmail(safeName, orderId);
        Double amount = null;
        if (orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent()) amount = o.get().getTotalAmount();
            } catch (Exception e) {}
        }
        sendAndSave(customerId, email, subject, body, NotificationEntity.NotificationType.PAYMENT_FAILED,
                orderId, amount, "GATEWAY_CARD_UPI", null);

        String smsText = formatSms("⚠️",
                "EK Order #" + orderId + ": Pay Failed!",
                "EntityKart Payment Alert: Transaction for Order #" + orderId + " could not be completed. 🔄 Don't worry, your items are reserved! Retry securely via UPI/Card or choose COD: https://entitykart.com/checkout 🛒");

        String waText = "⚠️ *PAYMENT TRANSACTION PENDING* ⚠️\n" +
                "Items Reserved in Cart for 60 Minutes\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "The payment attempt for Order *#" + orderId + "* could not be completed by your bank. Don't worry, your selected items are safely reserved in your cart!\n\n" +
                "____________________\n" +
                "🛒 CART RESERVATION STATUS\n" +
                "____________________\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• Payment Status: ● UNPAID / RETRY PENDING\n" +
                "• Cart Reservation: Active for 60 Minutes\n" +
                "• Supported Modes: UPI (GPay / PhonePe), Cards, NetBanking, COD\n" +
                "• Security: 256-Bit SSL End-to-End Encrypted\n\n" +
                "💡 *QUICK 1-CLICK RESOLUTION:*\n" +
                "• Retry payment securely with UPI or switch to Cash on Delivery (COD) at checkout.\n\n" +
                "🛒 *Complete Your Order Now:*\n" +
                "https://entitykart.com/checkout\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveOrderCustomerPhone(orderId, customerId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleReturnStatusUpdate(Long returnId, Long customerId, String email,
                                          String name, String status,
                                          Double refundAmount, String rejectionReason) {
        NotificationEntity.NotificationType type = resolveReturnType(status);
        String subject = buildReturnSubject(returnId, status);
        String body = emailService.buildReturnStatusEmail(name, returnId, status, refundAmount, rejectionReason);
        sendAndSave(customerId, email, subject, body, type);

        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String safeStatus = (status != null) ? status.toUpperCase() : "REQUESTED";
        String phone = resolveUserPhone(customerId);

        String waText;
        String smsText;
        if ("APPROVED".equals(safeStatus)) {
            smsText = formatSms("✅", "Return #" + returnId + " Approved!",
                    "EntityKart Returns: Return #" + returnId + " has been approved! Doorstep reverse pickup scheduled shortly.");
            waText = "✅ *RETURN REQUEST APPROVED* ✅\n" +
                    "Reverse Logistics Collection Queued\n\n" +
                    "Dear *" + safeName + "*,\n\n" +
                    "Your return request for Return *#" + returnId + "* has been formally approved by our claims team.\n\n" +
                    "____________________\n" +
                    "📋 RETURN APPROVAL DOSSIER\n" +
                    "____________________\n" +
                    "• Return Reference: #" + returnId + "\n" +
                    "• Approved Refund: ₹" + String.format("%.2f", refundAmount != null ? refundAmount : 0.0) + "\n" +
                    "• Inspection Status: ● APPROVED & CLEARED\n" +
                    "• Courier Network: Delhivery Reverse Logistics\n" +
                    "• Handover Requirement: Original Packaging & Invoice\n\n" +
                    "🚚 *NEXT STEP:*\n" +
                    "• Our courier executive will visit your address for doorstep collection within 24-48 hours.\n\n" +
                    "📍 *Track Return:*\n" +
                    "https://entitykart.com/account/returns\n\n" +
                    "✨ Thank you for choosing 🛍️ Entitykart!";
        } else if ("REJECTED".equals(safeStatus)) {
            String reason = (rejectionReason != null && !rejectionReason.isBlank()) ? rejectionReason : "Policy verification criteria";
            smsText = formatSms("❌", "Return #" + returnId + " Rejected",
                    "EntityKart Returns: Return #" + returnId + " could not be approved. Reason: " + reason);
            waText = "❌ *RETURN CLAIM NOTICE* ❌\n" +
                    "Verification Assessment Outcome\n\n" +
                    "Dear *" + safeName + "*,\n\n" +
                    "We have completed the assessment for Return *#" + returnId + "*. Unfortunately, it does not meet return policy criteria.\n\n" +
                    "____________________\n" +
                    "🔍 CLAIM ASSESSMENT DOSSIER\n" +
                    "____________________\n" +
                    "• Return Reference: #" + returnId + "\n" +
                    "• Assessment Result: ● REJECTED\n" +
                    "• Assessment Note: " + reason + "\n" +
                    "• Dispute Window: 48 Hours Open\n\n" +
                    "💬 *NEED CLARIFICATION?*\n" +
                    "• You can appeal or speak with our VIP Concierge support team:\n" +
                    "📞 https://entitykart.com/support\n\n" +
                    "✨ Thank you for choosing 🛍️ Entitykart!";
        } else {
            smsText = formatSms("🔄", "Return #" + returnId + " Update",
                    "EntityKart Returns: Status update for Return #" + returnId + ": " + safeStatus);
            waText = "🔄 *RETURN STATUS UPDATE* 🔄\n" +
                    "Claim Progress Notification\n\n" +
                    "Dear *" + safeName + "*,\n\n" +
                    "Here is the latest milestone update regarding your Return *#" + returnId + "*.\n\n" +
                    "____________________\n" +
                    "📋 RETURN PROGRESS DOSSIER\n" +
                    "____________________\n" +
                    "• Return Reference: #" + returnId + "\n" +
                    "• Milestone: ● " + safeStatus + "\n" +
                    "• Estimated Resolution: 2-3 Business Days\n\n" +
                    "📍 *View Details:*\n" +
                    "https://entitykart.com/account/returns\n\n" +
                    "✨ Thank you for choosing 🛍️ Entitykart!";
        }
        sendSmsAlert(phone, smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleWelcome(Long userId, String email, String name, String profilePicUrl) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Member";
        String subject = "🎉 Welcome to EntityKart VIP, " + safeName + "!";
        String body = emailService.buildWelcomeEmail(safeName, email, profilePicUrl);
        sendAndSave(userId, email, subject, body, NotificationEntity.NotificationType.WELCOME);
        String phone = resolveUserPhone(userId);
        if (phone != null) {
            String smsText = formatSms("🎉",
                    "Welcome to EntityKart, " + safeName + "!",
                    "Welcome to EntityKart VIP, " + safeName + "! 🌟 Your account is now active. Enjoy exclusive VIP discounts, lightning-fast delivery & 1,000+ trending products. Start shopping: https://entitykart.com 🛍️");

            String phoneClean = phone.replaceAll("[^0-9]", "");
            String phoneLast4 = phoneClean.length() >= 4 ? phoneClean.substring(phoneClean.length() - 4) : "2026";
            String accountId = "#EK-VIP-" + java.time.Year.now().getValue() + "-" + phoneLast4;

            String custIdStr = userId != null ? "#CUST-" + userId : accountId;
            String userEmail = email;
            if ((userEmail == null || userEmail.isBlank()) && userId != null && userRepository != null) {
                try {
                    var u = userRepository.findById(userId);
                    if (u.isPresent()) userEmail = u.get().getEmail();
                } catch (Exception ignored) {}
            }
            if (userEmail == null || userEmail.isBlank()) userEmail = "Registered Member Email";

            String waText = "🌟 WELCOME TO ENTITYKART VIP ELITE 🌟\n" +
                    "Official Welcome & Membership Activation\n\n" +
                    "Dear " + safeName + ",\n\n" +
                    "Congratulations! Your account has been officially verified and upgraded to *VIP Elite Platinum Tier*. Enjoy our white-glove e-commerce experience!\n\n" +
                    "____________________\n" +
                    "👤 VIP MEMBER DOSSIER\n" +
                    "____________________\n\n" +
                    "• Customer ID: " + custIdStr + "\n" +
                    "• Member Name: " + safeName + "\n" +
                    "• Registered Email:\n" +
                    userEmail + "\n" +
                    "• Account ID: " + custIdStr + "\n" +
                    "• Status: ● ACTIVE & VERIFIED\n" +
                    "• Security Level: 256-Bit SSL End-to-End Encrypted\n\n" +
                    "🎁 EXCLUSIVE WELCOME PRIVILEGES:\n" +
                    "• Code WELCOME100: Flat ₹100 OFF on your first purchase\n" +
                    "• 100 EntityKart Reward Coins automatically credited to your wallet\n" +
                    "• Free Air Priority Shipping on all eligible orders\n" +
                    "• 7-Day Zero-Question Return Guarantee\n" +
                    "• Dedicated 24/7 VIP Concierge Support\n\n" +
                    "🛍️ Start Shopping:\n" +
                    "https://entitykart.com/products\n\n" +
                    "✨ Thank you for choosing 🛍️ Entitykart!";

            String welcomeCardUrl = (profilePicUrl != null && !profilePicUrl.isBlank())
                    ? profilePicUrl
                    : VIP_CARD_IMAGE_URL;

            sendSmsAlert(phone, smsText, waText, welcomeCardUrl, com.entitykart.monolith.model.SmsPurpose.WELCOME);
        }
    }

    private String resolveFirstItemImage(List<EmailService.EmailProductItem> items) {
        if (items != null && !items.isEmpty()) {
            for (var it : items) {
                if (it.imageUrl() != null && !it.imageUrl().isBlank()) {
                    return it.imageUrl();
                }
            }
        }
        return DEFAULT_PRODUCT_IMAGE_URL;
    }

    public void dispatchRemainingOrderItemsWhatsAppAlbum(String customerPhone, List<EmailService.EmailProductItem> items, Long orderId) {
        dispatchRemainingOrderItemsWhatsAppAlbum(customerPhone, items, orderId, null, null, null, null, null);
    }

    public void dispatchRemainingOrderItemsWhatsAppAlbum(String customerPhone, List<EmailService.EmailProductItem> items, Long orderId,
                                                         Long customerId, String safeName, Double total, String paymentMode, String deliveryAddress) {
        if (customerPhone == null || customerPhone.isBlank() || items == null || items.size() <= 1) {
            return;
        }
        String activeChannel = CHANNEL_OVERRIDE.get();
        if ("SMS".equalsIgnoreCase(activeChannel) || whatsAppService == null) {
            return;
        }

        String normalized = normalizePhone(customerPhone);
        if (normalized == null || normalized.isBlank()) return;

        // Dynamic Customer ID resolution
        if (customerId == null && orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent()) customerId = o.get().getCustomerId();
            } catch (Exception ignored) {}
        }

        // Dynamic Customer Name resolution
        if ((safeName == null || safeName.isBlank() || safeName.equalsIgnoreCase("Valued Customer") || safeName.equalsIgnoreCase("Customer"))
                && customerId != null && userRepository != null) {
            try {
                var u = userRepository.findById(customerId);
                if (u.isPresent() && u.get().getName() != null && !u.get().getName().isBlank()) {
                    safeName = u.get().getName();
                }
            } catch (Exception ignored) {}
        }
        if (safeName == null || safeName.isBlank()) safeName = "Valued Customer";

        // Dynamic Total resolution
        if ((total == null || total <= 0) && orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent() && o.get().getTotalAmount() != null) total = o.get().getTotalAmount();
            } catch (Exception ignored) {}
        }

        double net = (total != null && total > 0) ? total : 0.0;
        double itemTotal = net > 0 ? (net / 1.18) : 0.0;
        double igst = net - itemTotal;

        String orderDateStr = formatOrderTimestamp(LocalDateTime.now());
        String addr = (deliveryAddress != null && !deliveryAddress.isBlank())
                ? deliveryAddress
                : resolveOrderAddress(orderId, customerId, safeName);

        // Dynamic Payment Mode resolution
        if ((paymentMode == null || paymentMode.isBlank()) && orderId != null && paymentRepository != null) {
            try {
                var payOpt = paymentRepository.findByOrderId(orderId);
                if (payOpt.isPresent() && payOpt.get().getPaymentMode() != null) {
                    paymentMode = payOpt.get().getPaymentMode().name();
                }
            } catch (Exception ignored) {}
        }

        String payModeStr = (paymentMode != null && !paymentMode.isBlank()) ? paymentMode.toUpperCase() : "ONLINE PREPAID";
        if (payModeStr.contains("COD")) {
            payModeStr = "Cash on Delivery (COD)";
        } else if (payModeStr.contains("UPI")) {
            payModeStr = "Instant UPI (Google Pay / PhonePe / Paytm)";
        } else if (payModeStr.contains("CARD") || payModeStr.contains("CREDIT") || payModeStr.contains("DEBIT")) {
            payModeStr = "Debit/Credit Card (256-Bit SSL)";
        } else if (payModeStr.contains("RAZORPAY")) {
            payModeStr = "Razorpay Secure Gateway (UPI/Cards)";
        }

        String payStatusStr = payModeStr.contains("COD") ? "● UNPAID (Collect upon Delivery)" : "● PAID & VERIFIED";
        String custIdStr = (customerId != null) ? "#CUST-" + customerId : "#CUST-VIP";

        for (int i = 1; i < items.size(); i++) {
            EmailService.EmailProductItem item = items.get(i);
            String itemImg = (item.imageUrl() != null && !item.imageUrl().isBlank())
                    ? item.imageUrl()
                    : DEFAULT_PRODUCT_IMAGE_URL;

            int itemIndex = i + 1;
            boolean isLastItem = (itemIndex == items.size());
            double lineTotal = item.price() * (item.quantity() > 0 ? item.quantity() : 1);

            StringBuilder sb = new StringBuilder();
            sb.append("🛍️ *Package Item ").append(itemIndex).append(" of ").append(items.size()).append("*\n");
            sb.append("Official GST Tax Invoice & Order Acknowledgement — EntityKart\n\n");
            sb.append("Dear *").append(safeName).append("*,\n\n");
            sb.append("Woohoo! We have received your Order *#").append(orderId).append("*. Our fulfillment specialists are preparing your package with utmost care.\n\n");
            sb.append("____________________\n");
            sb.append("📋 *ORDER SPECIFICATIONS & TAX BREAKDOWN*\n");
            sb.append("____________________\n\n");
            sb.append("• Customer ID: ").append(custIdStr).append("\n");
            sb.append("• Customer Name: ").append(safeName).append("\n");
            sb.append("• Order Reference: #").append(orderId).append("\n");
            sb.append("• Order Date: ").append(orderDateStr).append("\n");
            sb.append("• Package Item: 🛍️ Item ").append(itemIndex).append(" of ").append(items.size()).append("\n");
            sb.append("• Item: ").append(item.productName() != null ? item.productName() : "Selected Item").append("\n");
            sb.append("• Quantity: ").append(item.quantity() > 0 ? item.quantity() : 1).append(" Unit(s)\n");
            sb.append("• Item Price: ₹").append(String.format("%.2f", lineTotal)).append("\n");
            sb.append("• Warranty: 1-Year Comprehensive Manufacturer Warranty\n");
            sb.append("• Payment Mode: ").append(payModeStr).append("\n");
            sb.append("• Payment Status: ").append(payStatusStr).append("\n");

            if (isLastItem) {
                sb.append("• Item Total: ₹").append(String.format("%.2f", itemTotal)).append("\n");
                sb.append("• IGST (18%): ₹").append(String.format("%.2f", igst)).append("\n");
                sb.append("• Net Payable: ₹").append(String.format("%.2f", net)).append("\n\n");
            } else {
                sb.append("• Net Payable: ₹").append(String.format("%.2f", net)).append("\n\n");
            }

            sb.append("📍 *Delivery Address:*\n").append(addr).append("\n\n");

            // User requirement: "Invoice Download link isko ek hi bar karna hai. wo bhi last me ok."
            if (isLastItem) {
                sb.append("📄 *Download GST Tax Invoice:*\n");
                sb.append("https://entitykart.com/invoices/INV-").append(orderId).append(".pdf\n\n");
            }

            sb.append("📍 *Track Order Live:*\n");
            sb.append("https://entitykart.com/orders/").append(orderId).append("\n\n");
            sb.append("✨ Thank you for choosing 🛍️ Entitykart!");

            try {
                // Micro-pause (200ms) ensures sequential arrival for native WhatsApp photo album grouping
                Thread.sleep(200);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            whatsAppService.sendMediaMessage(normalized, itemImg, sb.toString());
            log.info("Dispatched sequential WhatsApp album item [{}/{}] for order #{} to {}", itemIndex, items.size(), orderId, normalized);
        }
    }

    public void dispatchOrderInvoicePdfWhatsApp(String customerPhone, Long orderId) {
        if (customerPhone == null || customerPhone.isBlank() || orderId == null || whatsAppService == null) {
            return;
        }
        String activeChannel = CHANNEL_OVERRIDE.get();
        if ("SMS".equalsIgnoreCase(activeChannel)) {
            return;
        }

        String normalized = normalizePhone(customerPhone);
        if (normalized == null || normalized.isBlank()) return;

        if (invoiceService != null) {
            try {
                byte[] pdfBytes = invoiceService.generateInvoicePdf(orderId);
                if (pdfBytes != null && pdfBytes.length > 0) {
                    String fileName = "Invoice_EK_" + orderId + ".pdf";
                    String caption = "📄 *Official GST Tax Invoice — Order #EK-" + orderId + "*\n\n" +
                            "Here is your official GST-compliant tax invoice. Save or print for your records & warranty.\n\n" +
                            "✨ Thank you for choosing EntityKart!";

                    try {
                        Thread.sleep(250);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }

                    boolean docSent = whatsAppService.sendDocumentMessage(normalized, pdfBytes, fileName, caption);
                    log.info("Dispatched WhatsApp PDF Invoice for order #{} to {}: result={}", orderId, normalized, docSent);
                }
            } catch (Exception e) {
                log.warn("Could not generate/dispatch PDF invoice for order #{}: {}", orderId, e.getMessage());
            }
        }
    }

    private String buildWhatsAppOrderText(String eventIcon, String eventTitle, String subtitle,
                                          String dossierCategory, Long orderId, String customerName,
                                          Double total, List<EmailService.EmailProductItem> items,
                                          String trackingStatus, String trackingUrl, String customerPhone) {
        StringBuilder sb = new StringBuilder();
        sb.append(eventIcon).append(" *").append(eventTitle).append("* ").append(eventIcon).append("\n");
        if (subtitle != null && !subtitle.isBlank()) {
            sb.append(subtitle).append("\n");
        }
        sb.append("\n");

        String safeName = (customerName != null && !customerName.isBlank()) ? customerName : "Valued Customer";
        sb.append("Dear *").append(safeName).append("*,\n\n");

        if ("DELIVERED".equalsIgnoreCase(trackingStatus)) {
            sb.append("Your package for Order *#").append(orderId).append("* has been successfully delivered! We hope you love your new purchase.\n\n");
        } else if (trackingStatus != null && trackingStatus.toUpperCase().contains("CANCEL")) {
            sb.append("As requested, your Order *#").append(orderId).append("* has been cancelled. Any payment made will be refunded to your original source.\n\n");
        } else if (trackingStatus != null && trackingStatus.toUpperCase().contains("RETURN")) {
            sb.append("Your return request for Order *#").append(orderId).append("* has been accepted and reverse pickup is scheduled.\n\n");
        } else if (trackingStatus != null && trackingStatus.toUpperCase().contains("SHIP")) {
            sb.append("Great news! Your Order *#").append(orderId).append("* has been dispatched and is en route via Express Priority Air.\n\n");
        } else if (trackingStatus != null && trackingStatus.toUpperCase().contains("CONFIRM")) {
            sb.append("Your Order *#").append(orderId).append("* is confirmed! Inventory has been allocated and transferred to our packing hub.\n\n");
        } else {
            sb.append("Thank you for choosing EntityKart! Your Order *#").append(orderId).append("* is received and being processed with priority care.\n\n");
        }

        // Image 1 exact double-underline dossier header
        sb.append("____________________\n");
        sb.append(eventIcon).append(" ").append(dossierCategory != null ? dossierCategory : "ORDER SPECIFICATIONS").append("\n");
        sb.append("____________________\n");
        String custIdStr = "#CUST-VIP";
        if (orderId != null && orderRepository != null) {
            try {
                var o = orderRepository.findById(orderId);
                if (o.isPresent() && o.get().getCustomerId() != null) {
                    custIdStr = "#CUST-" + o.get().getCustomerId();
                }
            } catch (Exception ignored) {}
        }
        sb.append("• Customer ID: ").append(custIdStr).append("\n");
        sb.append("• Customer Name: ").append(safeName).append("\n");
        sb.append("• Order Reference: #").append(orderId).append("\n");
        if (total != null) {
            sb.append("• Total Amount: ₹").append(String.format("%.2f", total)).append(" (Verified)\n");
        }
        sb.append("• Order Status: ● ").append(trackingStatus != null ? trackingStatus : "PROCESSING").append("\n");
        sb.append("• Logistics Partner: BlueDart Express Air Priority\n");
        sb.append("• Security Level: 256-Bit SSL End-to-End Encrypted\n\n");

        if (items != null && !items.isEmpty()) {
            sb.append("📦 *ORDERED ITEMS:*\n");
            for (var it : items) {
                sb.append("• *").append(it.productName()).append("*\n");
                sb.append("  Qty: ").append(it.quantity()).append(" | Price: ₹").append(String.format("%.2f", it.price()));
                if (it.brand() != null && !it.brand().isBlank()) {
                    sb.append(" | Brand: ").append(it.brand());
                }
                sb.append("\n");
            }
            sb.append("\n");
        }

        sb.append("🛡️ *VIP PRIVILEGES & PROMISE:*\n");
        sb.append("• 100% Genuine Brand Certified\n");
        sb.append("• 7-Day Hassle-Free Zero-Question Return Window\n");
        sb.append("• Dedicated 24/7 VIP Concierge Support\n\n");

        if (trackingUrl != null && !trackingUrl.isBlank()) {
            sb.append("📍 *Track Live Shipment:*\n").append(trackingUrl).append("\n\n");
        }

        sb.append("✨ Thank you for choosing 🛍️ Entitykart!");
        return sb.toString();
    }

    public void handleWelcome(Long userId, String email, String name, String profilePicUrl, String rawPassword) {
        handleWelcome(userId, email, name, profilePicUrl);
    }

    public void handleWelcome(Long userId, String email, String name) {
        handleWelcome(userId, email, name, null);
    }

    public void sendOtpAlert(String phone, String email, String name, String otp, String channel, String purpose) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Member";
        String safePurpose = (purpose != null && !purpose.isBlank()) ? purpose : "Security Verification";
        String safeChannel = (channel != null && !channel.isBlank()) ? channel.toUpperCase() : "ALL";
        String normalizedPhone = normalizePhone(phone);

        String accountId = "#CUST-VIP";
        if (email != null && !email.isBlank() && userRepository != null) {
            try {
                var uOpt = userRepository.findByEmail(email);
                if (uOpt.isPresent()) accountId = "#CUST-" + uOpt.get().getId();
            } catch (Exception ignored) {}
        }

        String smsText = formatSms("🔐",
                "EK OTP: " + otp + " (Valid 15m)",
                "EntityKart Security: Your " + safePurpose + " OTP is: " + otp + ". ⏳ Valid for 15 minutes. Never share this code with anyone.");

        String waText = "🔐 *SECURITY AUTHENTICATION OTP* 🔐\n" +
                "One-Time Password Verification — 🛍️ Entitykart\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "Your one-time authentication code for *" + safePurpose + "* is ready.\n\n" +
                "____________________\n" +
                "🔐 VIP SECURITY DOSSIER\n" +
                "____________________\n\n" +
                "• Account ID: " + accountId + "\n" +
                "• Customer Name: " + safeName + "\n" +
                "• Verification OTP: *" + otp + "*\n" +
                "• Validity: 15 Minutes\n" +
                "• Purpose: " + safePurpose + "\n" +
                "• Security Standard: 256-Bit SSL Encrypted\n\n" +
                "👉  *" + otp + "*  👈\n\n" +
                "🛡️ *Security Advisory:*\n" +
                "• EntityKart staff will NEVER ask for your OTP, password, or UPI PIN over call, SMS, or WhatsApp. Do NOT share this code with anyone.\n" +
                "• If you did not request this OTP, lock your account immediately:\n" +
                "🔒 https://entitykart.com/security/lock\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        if (normalizedPhone != null) {
            if ("WHATSAPP".equals(safeChannel)) {
                // High-Speed WhatsApp Media Message with Brand Banner
                if (whatsAppService != null) {
                    whatsAppService.sendMediaMessage(normalizedPhone, BRAND_AVATAR_IMAGE_URL, waText);
                    log.info("Dispatched VIP Security OTP via WhatsApp to {}: OTP={}", normalizedPhone, otp);
                }

                // 2. Email confirmation if email exists
                if (email != null && !email.isBlank()) {
                    try {
                        String subject = "🔐 Your EntityKart " + safePurpose + " OTP: " + otp;
                        String body = emailService.buildPasswordResetOtpEmail(safeName, otp);
                        emailService.sendHtmlEmail(email, subject, body);
                        log.info("Dispatched OTP email to {}", email);
                    } catch (Exception e) {
                        log.warn("OTP email note: {}", e.getMessage());
                    }
                }
            } else if ("SMS".equals(safeChannel)) {
                if (smsService != null) {
                    smsService.sendSms(normalizedPhone, smsText, com.entitykart.monolith.model.SmsPurpose.OTP);
                    log.info("Dispatched OTP strictly via SMS to {}: OTP={}", normalizedPhone, otp);
                }
            } else {
                // ALL or AUTO: Dual-transport priority with Pure Text
                sendSmsAlert(normalizedPhone, smsText, waText, null, com.entitykart.monolith.model.SmsPurpose.OTP);
            }
        }

        if (email != null && !email.isBlank() && (!"SMS".equals(safeChannel) && !"WHATSAPP".equals(safeChannel))) {
            try {
                String subject = "🔐 Your EntityKart " + safePurpose + " OTP: " + otp;
                String body = emailService.buildPasswordResetOtpEmail(safeName, otp);
                emailService.sendHtmlEmail(email, subject, body);
            } catch (Exception e) {
                log.warn("Failed to send OTP email to {}: {}", email, e.getMessage());
            }
        }
    }

    public void handleWarehousePacking(Long orderId, Long customerId, String email, String name, String batchId, String warehouseLocation) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String safeBatch = (batchId != null && !batchId.isBlank()) ? batchId : "WH-B904";
        String safeLocation = (warehouseLocation != null && !warehouseLocation.isBlank()) ? warehouseLocation : "Bengaluru Fulfillment Center (FC-BLR1)";

        String smsText = formatSms("📦",
                "EK Order #" + orderId + ": Packed!",
                "EntityKart Packing: Order #" + orderId + " packed with tamper-evident seal at " + safeLocation + ". 📦 Handover to BlueDart shortly.");

        String waText = "📦 *WAREHOUSE PACKING & QUALITY CHECK* 📦\n" +
                "Fulfillment Center Processing Underway\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "Great news! Order *#" + orderId + "* has passed our automated 3-point quality inspection and is now safely sealed in tamper-evident packaging.\n\n" +
                "____________________\n" +
                "📋 STATUS CHECKLIST\n" +
                "____________________\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• Fulfillment Hub: " + safeLocation + "\n" +
                "• Packing Batch: #" + safeBatch + "\n" +
                "• Quality Inspection: ● 100% PASSED & VERIFIED\n" +
                "• Seal Integrity: Tamper-Evident Security Hologram Applied\n" +
                "• Logistics Partner: BlueDart Priority Air Express\n\n" +
                "🚚 *DISPATCH PREPARATION:*\n" +
                "• Package is staged at the outbound loading bay awaiting courier carrier handover.\n\n" +
                "📍 *Track Live Progress:*\n" +
                "https://entitykart.com/orders/" + orderId + "\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveOrderCustomerPhone(orderId, customerId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleOutForDelivery(Long orderId, Long customerId, String email, String name, String executiveName, String executivePhone, String deliveryOtp) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String safeExec = (executiveName != null && !executiveName.isBlank()) ? executiveName : "Rahul Verma";
        String safePhone = (executivePhone != null && !executivePhone.isBlank()) ? executivePhone : "+91 98765 43210";
        String safeOtp = (deliveryOtp != null && !deliveryOtp.isBlank()) ? deliveryOtp : "6294";

        String smsText = formatSms("📍",
                "EK Order #" + orderId + ": Out for Delivery! OTP: " + safeOtp,
                "EntityKart Alert: Order #" + orderId + " is out for delivery with " + safeExec + " (" + safePhone + "). 🛵 Share secure OTP " + safeOtp + " only upon handover.");

        String waText = "🚚 *OUT FOR DELIVERY TODAY* 🚚\n" +
                "Your Package Will Arrive Shortly\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "The final leg of delivery has commenced! Your package for Order *#" + orderId + "* will arrive at your address today.\n\n" +
                "____________________\n" +
                "🚚 DELIVERY EXECUTIVE CONTACT\n" +
                "____________________\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• Delivery Executive: *" + safeExec + "*\n" +
                "• Direct Contact: *" + safePhone + "*\n" +
                "• Estimated Handover: *Today by 07:00 PM*\n" +
                "• Courier Network: BlueDart Last-Mile Fleet\n\n" +
                "🔐 *SECURE HANDOVER OTP:*\n" +
                "👉  *`" + safeOtp + "`*  👈\n\n" +
                "⚠️ *SAFETY NOTICE:*\n" +
                "• Share this OTP with the delivery executive ONLY after physically inspecting the sealed tamper-proof parcel.\n\n" +
                "📍 *Track Rider Live:*\n" +
                "https://entitykart.com/orders/" + orderId + "\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveOrderCustomerPhone(orderId, customerId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleReturnPickupScheduled(Long orderId, Long customerId, String email, String name, String rmaNumber, String pickupDate, String courierPartner) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String safeRma = (rmaNumber != null && !rmaNumber.isBlank()) ? rmaNumber : "RMA-EK-84920";
        String safeDate = (pickupDate != null && !pickupDate.isBlank()) ? pickupDate : "Tomorrow (10:00 AM - 02:00 PM)";
        String safeCourier = (courierPartner != null && !courierPartner.isBlank()) ? courierPartner : "Delhivery Reverse Logistics";

        String smsText = formatSms("🔄",
                "EK Order #" + orderId + ": Return Pickup " + safeRma,
                "EntityKart Returns: Reverse pickup for Order #" + orderId + " scheduled on " + safeDate + " via " + safeCourier + ". Keep items packed with tags.");

        String waText = "🔄 *RETURN PICKUP SCHEDULED* 🔄\n" +
                "Reverse Logistics Collection Dispatched\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "Your reverse pickup request for Order *#" + orderId + "* is confirmed and scheduled.\n\n" +
                "____________________\n" +
                "🚚 REVERSE LOGISTICS DOSSIER\n" +
                "____________________\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• RMA Reference: *`" + safeRma + "`*\n" +
                "• Reverse Courier: *" + safeCourier + "*\n" +
                "• Pickup Window: *" + safeDate + "*\n" +
                "• Refund Trigger: Instant after doorstep barcode scan\n\n" +
                "📋 *HANDOVER CHECKLIST:*\n" +
                "1. Keep product in original box with all accessories & manuals.\n" +
                "2. Ensure manufacturer tags & seals are intact.\n" +
                "3. Collect physical or digital pickup acknowledgment slip.\n\n" +
                "📍 *Manage Return:*\n" +
                "https://entitykart.com/orders/" + orderId + "\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveOrderCustomerPhone(orderId, customerId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleRefundCredited(Long orderId, Long customerId, String email, String name, Double refundAmount, String utrNumber, String refundMode) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Customer";
        String safeUtr = (utrNumber != null && !utrNumber.isBlank()) ? utrNumber : "UPI/9028472910/REF";
        String safeMode = (refundMode != null && !refundMode.isBlank()) ? refundMode : "Original Payment Method (Instant UPI)";
        Double safeAmt = (refundAmount != null) ? refundAmount : 4999.00;

        String smsText = formatSms("💰",
                "EK Order #" + orderId + ": Refunded INR " + String.format("%.2f", safeAmt),
                "EntityKart Refund: INR " + String.format("%.2f", safeAmt) + " credited for Order #" + orderId + ". UTR: " + safeUtr + ". Settled to your " + safeMode + ".");

        String waText = "💰 *REFUND CREDITED & SETTLED* 💰\n" +
                "Bank Remittance Completed\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "Good news! We have successfully processed and settled your refund for Order *#" + orderId + "*.\n\n" +
                "____________________\n" +
                "🏦 BANK SETTLEMENT DOSSIER\n" +
                "____________________\n" +
                "• Order Reference: #" + orderId + "\n" +
                "• Refund Amount: *₹" + String.format("%.2f", safeAmt) + "*\n" +
                "• Destination: *" + safeMode + "*\n" +
                "• Bank Reference (UTR): *`" + safeUtr + "`*\n" +
                "• Settlement Status: *● SUCCESS / CREDITED*\n\n" +
                "ℹ️ *BANK REMITTANCE ADVISORY:*\n" +
                "• Funds reflect in your bank account immediately or within 2 hours per RBI IMPS/UPI guidelines.\n\n" +
                "📄 *Refund Receipt:*\n" +
                "https://entitykart.com/account/refunds\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveOrderCustomerPhone(orderId, customerId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.TRANSACTIONAL);
    }

    public void handleSecurityLoginAudit(Long userId, String email, String name, String device, String browser, String ip, String location) {
        String safeName = (name != null && !name.isBlank()) ? name : "Md Sadique Amin";
        String safeDevice = (device != null && !device.isBlank()) ? device : "Windows 11 PC (Chrome 128.0)";
        String safeBrowser = (browser != null && !browser.isBlank()) ? browser : "Chrome 128.0";
        String safeIp = (ip != null && !ip.isBlank()) ? ip : "103.246.xx.xx (ISP Verified)";
        String safeLoc = (location != null && !location.isBlank()) ? location : "Kolkata, West Bengal, India";
        String timeStr = formatOrderTimestamp(LocalDateTime.now());

        String title = "New Device Sign-in Detected";
        String smsText = formatSms("🛡️",
                "EK Security: New Login",
                "EntityKart Security: New sign-in detected from " + safeDevice + " (" + safeLoc + "). If not you, lock account: https://entitykart.com/security/lock");

        String waText = "🛡️ *SECURITY AUDIT: NEW LOGIN DETECTED* 🛡️\n" +
                "Account Telemetry Alert — 🛍️ Entitykart\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "We noticed a new sign-in to your EntityKart account:\n\n" +
                "____________________\n" +
                "🔍 SESSION TELEMETRY DOSSIER\n" +
                "____________________\n\n" +
                "• Device: " + safeDevice + "\n" +
                "• Location: " + safeLoc + "\n" +
                "• IP Address: " + safeIp + "\n" +
                "• Timestamp: " + timeStr + "\n" +
                "• Browser: " + safeBrowser + "\n" +
                "• Security Status: ● Active Session Verified\n\n" +
                "🛡️ *Security Advisory:*\n" +
                "• If this was you, no action is required.\n" +
                "• If you do NOT recognize this activity, protect your account and terminate all active sessions immediately:\n" +
                "🔒 https://entitykart.com/security/lock\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveUserPhone(userId), smsText, waText, BRAND_AVATAR_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.OTP);

        if (email != null && !email.isBlank()) {
            try {
                handleSecurityAlert(userId, email, safeName, title, "Device: " + safeDevice + ", Location: " + safeLoc + ", IP: " + safeIp);
            } catch (Exception ignored) {}
        }
    }

    public void handleGeminiConcierge(Long userId, String email, String name, String phone) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Member";
        String safePhone = (phone != null && !phone.isBlank()) ? phone : resolveUserPhone(userId);

        String waText = "✨ *ENTITYKART GEMINI AI CONCIERGE* ✨\n" +
                "Personalized VIP Shopping & Support Assistant\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "I am *Gemini*, your dedicated 24/7 AI Personal Shopping Concierge at EntityKart.\n\n" +
                "____________________\n" +
                "🤖 AI CONCIERGE DOSSIER\n" +
                "____________________\n" +
                "• Assistant Name: *Gemini Enterprise AI*\n" +
                "• Account Status: *Enterprise Profile Synchronized*\n" +
                "• Special Privilege: *Electronics & Audio up to 50% OFF*\n" +
                "• Response Speed: *Real-time < 500ms*\n\n" +
                "⚡ *ACTIVE CONCIERGE FEATURES:*\n" +
                "• 24/7 Live Order & Courier Dispatch Tracking\n" +
                "• Instant Natural Language & Voice Product Search\n" +
                "• Automated Best-Price & Flash Sale Drop Alerts\n" +
                "• 1-Click Return & Instant Warranty Claims\n\n" +
                "🛍️ *Explore Your AI Recommendations:*\n" +
                "https://entitykart.com/ai-recommendations\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        if (safePhone != null) {
            sendSmsAlert(safePhone,
                    "EntityKart Gemini AI Assistant activated for " + safeName + "! Reply to chat or visit https://entitykart.com/ai-recommendations 🛍️",
                    waText,
                    GEMINI_AVATAR_IMAGE_URL,
                    com.entitykart.monolith.model.SmsPurpose.WELCOME);
        }
    }

    public void handlePasswordReset(Long userId, String email, String name, String token) {
        String subject = "🔑 Reset Your EntityKart Password";
        String body = emailService.buildPasswordResetEmail(name, token);
        sendAndSave(userId, email, subject, body, NotificationEntity.NotificationType.PASSWORD_RESET);

        String phone = resolveUserPhone(userId);
        sendOtpAlert(phone, email, name, token, "ALL", "Password Reset");
    }

    public void handlePasswordResetOtp(Long userId, String email, String name, String otp) {
        String subject = "🔐 Your EntityKart Password Reset OTP: " + otp;
        String body = emailService.buildPasswordResetOtpEmail(name, otp);
        sendAndSave(userId, email, subject, body, NotificationEntity.NotificationType.PASSWORD_RESET);

        String phone = resolveUserPhone(userId);
        sendOtpAlert(phone, email, name, otp, "ALL", "Password Reset");
    }

    public EmailService getEmailService() {
        return emailService;
    }

    public void handleSecurityAlert(Long userId, String email, String name, String title, String details) {
        String safeName = (name != null && !name.isBlank()) ? name : "Valued Member";
        String subject = "🛡️ " + title + " – EntityKart Security";
        String body = emailService.buildSecurityAlertEmail(safeName, title, details);
        sendAndSave(userId, email, subject, body, NotificationEntity.NotificationType.SECURITY_ALERT);

        String smsText = formatSms("🛡️",
                "Security: " + title,
                "EntityKart Security: " + title + " — " + details);

        String waText = "🛡️ *SECURITY ALERT: " + title.toUpperCase() + "* 🛡️\n" +
                "Account Protection & Safety Notice\n\n" +
                "Dear *" + safeName + "*,\n\n" +
                "We detected security-sensitive activity on your EntityKart account: *" + details + "*.\n\n" +
                "____________________\n" +
                "🔍 SECURITY INCIDENT DOSSIER\n" +
                "____________________\n" +
                "• Account Holder: *" + safeName + "*\n" +
                "• Alert Classification: *" + title + "*\n" +
                "• Incident Detail: *" + details + "*\n" +
                "• Security Status: ● ACTION RECOMMENDED\n" +
                "• Protection: 256-Bit SSL End-to-End Encrypted\n\n" +
                "🛡️ *RECOMMENDED ACTION:*\n" +
                "• If this was initiated by you, no further action is needed.\n" +
                "• If this was NOT you, lock your account immediately to prevent unauthorized access:\n" +
                "🔒 https://entitykart.com/security/lock\n\n" +
                "✨ Thank you for choosing 🛍️ Entitykart!";

        sendSmsAlert(resolveUserPhone(userId), smsText, waText, VIP_CARD_IMAGE_URL, com.entitykart.monolith.model.SmsPurpose.OTP);
    }


    @Transactional(readOnly = true)
    public List<NotificationEntity> getAllNotifications() {
        return notificationRepository.findAll(
                org.springframework.data.domain.PageRequest.of(0, 1000))
                .getContent();
    }

    @Transactional(readOnly = true)
    public List<NotificationEntity> getByUser(Long userId) {
        return notificationRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<NotificationEntity> getFailedNotifications() {
        return notificationRepository.findByStatus(NotificationEntity.NotificationStatus.FAILED);
    }

    @Transactional
    public void retryFailed(Long notificationId) {
        NotificationEntity notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + notificationId));
        if (notification.getStatus() != NotificationEntity.NotificationStatus.FAILED) {
            throw new RuntimeException("Only FAILED notifications can be retried");
        }
        notification.setStatus(NotificationEntity.NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
        notification.setErrorMessage(null);
        notificationRepository.save(notification);
        emailService.sendHtmlEmail(
                notification.getEmail(), notification.getSubject(), notification.getMessage());
        log.info("Retrying notification id={} to {}", notificationId, notification.getEmail());
    }

    private NotificationEntity.NotificationType resolveReturnType(String status) {
        return switch (status.toUpperCase()) {
            case "APPROVED"  -> NotificationEntity.NotificationType.RETURN_APPROVED;
            case "REJECTED"  -> NotificationEntity.NotificationType.RETURN_REJECTED;
            case "REFUNDED"  -> NotificationEntity.NotificationType.REFUND_PROCESSED;
            default          -> NotificationEntity.NotificationType.RETURN_REQUESTED;
        };
    }

    private String buildReturnSubject(Long returnId, String status) {
        return switch (status.toUpperCase()) {
            case "APPROVED" -> "✅ Return #" + returnId + " Approved – EntityKart";
            case "REJECTED" -> "❌ Return #" + returnId + " Rejected – EntityKart";
            case "REFUNDED" -> "💰 Refund Initiated for Return #" + returnId + " – EntityKart";
            default         -> "📦 Return #" + returnId + " Update – EntityKart";
        };
    }
}
