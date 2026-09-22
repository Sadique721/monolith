package com.entitykart.monolith.unit;

import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.model.SmsPurpose;
import com.entitykart.monolith.repository.NotificationRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.service.EmailService;
import com.entitykart.monolith.service.NotificationService;
import com.entitykart.monolith.service.SmsService;
import com.entitykart.monolith.service.WhatsAppService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.entitykart.monolith.service.InvoiceService;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.entity.ProductEntity;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationServiceImage1VipTest {

    private NotificationRepository notificationRepository;
    private EmailService emailService;
    private SmsService smsService;
    private WhatsAppService whatsAppService;
    private UserRepository userRepository;
    private OrderRepository orderRepository;
    private OrderItemRepository orderItemRepository;
    private ProductRepository productRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        emailService = mock(EmailService.class);
        smsService = mock(SmsService.class);
        whatsAppService = mock(WhatsAppService.class);
        userRepository = mock(UserRepository.class);
        orderRepository = mock(OrderRepository.class);
        orderItemRepository = mock(OrderItemRepository.class);
        productRepository = mock(ProductRepository.class);

        notificationService = new NotificationService(
                notificationRepository,
                emailService,
                smsService,
                whatsAppService,
                userRepository,
                orderRepository,
                orderItemRepository,
                productRepository
        );

        UserEntity mockUser = new UserEntity();
        mockUser.setId(2L);
        mockUser.setName("Md Sadique Amin");
        mockUser.setContactNum("9318302850");
        when(notificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser));
    }

    private void assertImage1DossierStandard(String waText, String imageUrl, String expectedDossierName) {
        assertNotNull(imageUrl, "Image URL banner must never be null");
        assertTrue(imageUrl.startsWith("https://res.cloudinary.com/"), "Image must be from Cloudinary CDN");
        assertNotNull(waText, "WhatsApp message body must not be null");
        assertTrue(waText.contains("____________________"), "WhatsApp message must contain Image 1 double-underline separator");
        assertTrue(waText.contains(expectedDossierName), "WhatsApp message must contain exact dossier title: " + expectedDossierName);
        assertTrue(waText.contains("• "), "WhatsApp message must contain bulleted metadata");
        assertTrue(waText.contains("✨ Thank you for choosing 🛍️ Entitykart!"), "WhatsApp message must contain brand VIP sign-off");
    }

    @Test
    @DisplayName("Event 1: handleWelcome complies with Image 1 VIP Member Dossier")
    void testEvent1Welcome() {
        notificationService.handleWelcome(2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "VIP MEMBER DOSSIER");
        assertTrue(textCaptor.getValue().contains("Md Sadique Amin"));
        assertTrue(textCaptor.getValue().contains("WELCOME100"));
    }

    @Test
    @DisplayName("Event 2: handleOrderPlaced complies with Image 1 Order Specifications")
    void testEvent2OrderPlaced() {
        notificationService.handleOrderPlaced(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "ORDER SPECIFICATIONS");
        assertTrue(textCaptor.getValue().contains("#90482"));
        assertTrue(textCaptor.getValue().contains("4999.00"));
    }

    @Test
    @DisplayName("Event 3: handleOrderConfirmed complies with Image 1 Allocation Dossier")
    void testEvent3OrderConfirmed() {
        notificationService.handleOrderConfirmed(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "ALLOCATION DOSSIER");
    }

    @Test
    @DisplayName("Event 4: handleWarehousePacking complies with Image 1 Status Checklist")
    void testEvent4WarehousePacking() {
        notificationService.handleWarehousePacking(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "WH-B904", "Bengaluru FC");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "STATUS CHECKLIST");
        assertTrue(textCaptor.getValue().contains("WH-B904"));
    }

    @Test
    @DisplayName("Event 5: handleOrderShipped complies with Image 1 Logistics Dispatch Dossier")
    void testEvent5OrderShipped() {
        notificationService.handleOrderShipped(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "LOGISTICS DISPATCH DOSSIER");
    }

    @Test
    @DisplayName("Event 6: handleOutForDelivery complies with Image 1 Delivery Executive Contact")
    void testEvent6OutForDelivery() {
        notificationService.handleOutForDelivery(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "Rahul Verma", "+91 98765 43210", "6294");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "DELIVERY EXECUTIVE CONTACT");
        assertTrue(textCaptor.getValue().contains("Rahul Verma"));
        assertTrue(textCaptor.getValue().contains("6294"));
    }

    @Test
    @DisplayName("Event 7: handleOrderDelivered complies with Image 1 Delivered Shipment Dossier")
    void testEvent7OrderDelivered() {
        notificationService.handleOrderDelivered(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "DELIVERED SHIPMENT DOSSIER");
    }

    @Test
    @DisplayName("Event 8: handleOrderCancelled complies with Image 1 Refund Summary Dossier")
    void testEvent8OrderCancelled() {
        notificationService.handleOrderCancelled(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "REFUND SUMMARY DOSSIER");
    }

    @Test
    @DisplayName("Event 9: handleReturnPickupScheduled complies with Image 1 Reverse Logistics Dossier")
    void testEvent9ReturnPickupScheduled() {
        notificationService.handleReturnPickupScheduled(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "RMA-EK-84920", "Tomorrow", "Delhivery");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "REVERSE LOGISTICS DOSSIER");
        assertTrue(textCaptor.getValue().contains("RMA-EK-84920"));
    }

    @Test
    @DisplayName("Event 10: handlePaymentSuccess complies with Image 1 Transaction Breakdown")
    void testEvent10PaymentSuccess() {
        notificationService.handlePaymentSuccess(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "TXN-928472910", 4999.00);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "TRANSACTION BREAKDOWN");
        assertTrue(textCaptor.getValue().contains("TXN-928472910"));
    }

    @Test
    @DisplayName("Event 11: handlePaymentFailed complies with Image 1 Cart Reservation Status")
    void testEvent11PaymentFailed() {
        notificationService.handlePaymentFailed(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "CART RESERVATION STATUS");
    }

    @Test
    @DisplayName("Event 12: handleRefundCredited complies with Image 1 Bank Settlement Dossier")
    void testEvent12RefundCredited() {
        notificationService.handleRefundCredited(90482L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 4999.00, "UTR9028472910", "Instant UPI");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "BANK SETTLEMENT DOSSIER");
        assertTrue(textCaptor.getValue().contains("UTR9028472910"));
    }

    @Test
    @DisplayName("Event 13: sendOtpAlert complies with Image 1 VIP Security Dossier")
    void testEvent13OtpAlert() {
        notificationService.sendOtpAlert("+919318302850", "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "849869", "WHATSAPP", "Password Reset");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        assertImage1DossierStandard(textCaptor.getValue(), imgCaptor.getValue(), "VIP SECURITY DOSSIER");
        assertTrue(textCaptor.getValue().contains("849869"));
        assertTrue(textCaptor.getValue().contains("15 Minutes"));
    }

    @Test
    @DisplayName("Event 14: handleSecurityLoginAudit complies with Image 1 Session Telemetry Dossier")
    void testEvent14SecurityLoginAudit() {
        notificationService.handleSecurityLoginAudit(2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", "Windows 11 PC", "Chrome 128", "103.246.xx.xx", "Kolkata, India");

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> imgCaptor = ArgumentCaptor.forClass(String.class);
        verify(whatsAppService, atLeastOnce()).sendMediaMessage(eq("+919318302850"), imgCaptor.capture(), textCaptor.capture());

        boolean hasSessionTelemetry = textCaptor.getAllValues().stream()
                .anyMatch(text -> text.contains("SESSION TELEMETRY DOSSIER") && text.contains("Windows 11 PC"));
        assertTrue(hasSessionTelemetry, "Expected SESSION TELEMETRY DOSSIER in WhatsApp dispatch");
        assertImage1DossierStandard(textCaptor.getAllValues().get(0), imgCaptor.getAllValues().get(0), "DOSSIER");
    }

    @Test
    @DisplayName("Event 15: Multi-item order triggers sequential WhatsApp album and PDF invoice dispatch")
    void testEvent15MultiItemOrderPlacedSequentialAlbumAndPdfInvoice() {
        InvoiceService mockInvoiceService = mock(InvoiceService.class);
        when(mockInvoiceService.generateInvoicePdf(90483L)).thenReturn(new byte[]{0x25, 0x50, 0x44, 0x46});
        notificationService.setInvoiceService(mockInvoiceService);

        OrderItemEntity item1 = new OrderItemEntity();
        item1.setProductId(101L);
        item1.setQuantity(1);
        item1.setPrice(1299.0);

        OrderItemEntity item2 = new OrderItemEntity();
        item2.setProductId(102L);
        item2.setQuantity(2);
        item2.setPrice(499.0);

        when(orderItemRepository.findByOrderId(90483L)).thenReturn(List.of(item1, item2));

        ProductEntity prod1 = new ProductEntity();
        prod1.setProductId(101L);
        prod1.setProductName("Nike Air Shoes");
        prod1.setBrand("Nike");
        prod1.setMainImageURL("https://example.com/nike.jpg");

        ProductEntity prod2 = new ProductEntity();
        prod2.setProductId(102L);
        prod2.setProductName("Classic Watch");
        prod2.setBrand("Casio");
        prod2.setMainImageURL("https://example.com/watch.jpg");

        when(productRepository.findById(101L)).thenReturn(Optional.of(prod1));
        when(productRepository.findById(102L)).thenReturn(Optional.of(prod2));

        notificationService.handleOrderPlaced(90483L, 2L, "mdsadiqueamin721@gmail.com", "Md Sadique Amin", 2297.00);

        // Verify sequential album media calls: 1 for lead item, 1 for 2nd item
        verify(whatsAppService, atLeast(2)).sendMediaMessage(eq("+919318302850"), anyString(), anyString());

        // Verify PDF invoice dispatch
        verify(whatsAppService).sendDocumentMessage(eq("+919318302850"), any(byte[].class), eq("Invoice_EK_90483.pdf"), contains("Official GST Tax Invoice"));
    }
}
