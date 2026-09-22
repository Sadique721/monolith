package com.entitykart.monolith;

import com.entitykart.monolith.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.FileWriter;
import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
class EmailTemplatePreviewTest {

    @Autowired
    private EmailService emailService;

    @Test
    void exportEmailPreviews() throws Exception {
        List<EmailService.EmailProductItem> mockItems = List.of(
            new EmailService.EmailProductItem(
                "Apple iPhone 15 Pro Max (256GB, Titanium Black)",
                "Apple",
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=300&q=80",
                1,
                159900.00
            ),
            new EmailService.EmailProductItem(
                "Sony WH-1000XM5 Wireless Noise Cancelling Headphones",
                "Sony",
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=300&q=80",
                1,
                29990.00
            )
        );

        String placedHtml = emailService.buildOrderPlacedEmail("Md Sadique Amin", 10842L, 189890.00, mockItems);
        try (var writer = new FileWriter("src/main/resources/preview_order_placed.html")) {
            writer.write(placedHtml);
        }

        String deliveredHtml = emailService.buildOrderDeliveredEmail("Md Sadique Amin", 10842L, 189890.00, mockItems);
        try (var writer = new FileWriter("src/main/resources/preview_order_delivered.html")) {
            writer.write(deliveredHtml);
        }

        System.out.println(">>> Previews exported successfully!");
    }
}
