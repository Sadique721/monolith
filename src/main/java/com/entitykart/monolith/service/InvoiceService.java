package com.entitykart.monolith.service;

import com.entitykart.monolith.entity.AddressEntity;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.OrderItemRepository;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    private static final DecimalFormat CURRENCY_FMT = new DecimalFormat("#,##0.00");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public byte[] generateInvoicePdf(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + orderId));

        List<OrderItemEntity> items = orderItemRepository.findByOrderId(order.getOrderId());
        Optional<AddressEntity> addressOpt = order.getAddressId() != null
                ? addressRepository.findById(order.getAddressId())
                : Optional.empty();

        Optional<UserEntity> userOpt = order.getCustomerId() != null
                ? userRepository.findById(order.getCustomerId())
                : Optional.empty();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            // Colors
            Color primaryColor = new Color(79, 70, 229);      // Indigo #4F46E5
            Color darkBg = new Color(30, 41, 59);             // Slate #1E293B
            Color lightBg = new Color(248, 250, 252);         // Slate #F8FAFC
            Color borderColor = new Color(226, 232, 240);     // #E2E8F0
            Color textMuted = new Color(100, 116, 139);       // #64748B
            Color accentSuccess = new Color(16, 185, 129);    // #10B981

            // Fonts
            Font logoFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, primaryColor);
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, darkBg);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, darkBg);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 9, darkBg);
            Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 8, textMuted);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, primaryColor);

            // 1. Top Header (Brand & Document Info)
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{60f, 40f});

            // Left: Logo & Company Details
            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph("EntityKart", logoFont));
            Paragraph tagLine = new Paragraph("India's Premier Verified E-Commerce Marketplace", smallFont);
            tagLine.setSpacingAfter(4);
            leftHeader.addElement(tagLine);
            leftHeader.addElement(new Paragraph("GSTIN: 24AAACE1234F1Z5 | EntityKart Retail India Pvt Ltd", smallFont));
            leftHeader.addElement(new Paragraph("Registered Office: Tech Hub, SG Highway, Ahmedabad, Gujarat - 380058", smallFont));
            headerTable.addCell(leftHeader);

            // Right: Tax Invoice Title & Metadata
            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph docTitle = new Paragraph("TAX INVOICE / BILL OF SUPPLY", titleFont);
            docTitle.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(docTitle);

            String invNo = "INV-2026-" + String.format("%05d", order.getOrderId());
            Paragraph invP = new Paragraph("Invoice No: " + invNo, boldFont);
            invP.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(invP);

            String orderDateStr = order.getOrderDate() != null ? order.getOrderDate().format(DATE_FMT) : "N/A";
            Paragraph dateP = new Paragraph("Order Date: " + orderDateStr, normalFont);
            dateP.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(dateP);

            Paragraph orderIdP = new Paragraph("Order ID: #" + order.getOrderId(), normalFont);
            orderIdP.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(orderIdP);

            headerTable.addCell(rightHeader);
            document.add(headerTable);

            document.add(new Paragraph(" "));

            // 2. Billing & Shipping Info
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{50f, 50f});

            // Shipping Address Cell
            PdfPCell shipCell = new PdfPCell();
            shipCell.setBackgroundColor(lightBg);
            shipCell.setBorderColor(borderColor);
            shipCell.setPadding(10);
            shipCell.addElement(new Paragraph("DELIVERY / SHIPPING ADDRESS", boldFont));

            if (addressOpt.isPresent()) {
                AddressEntity addr = addressOpt.get();
                shipCell.addElement(new Paragraph(addr.getFullName(), boldFont));
                shipCell.addElement(new Paragraph(addr.getStreetAddress(), normalFont));
                shipCell.addElement(new Paragraph(addr.getCity() + ", " + addr.getState() + " - " + addr.getZipCode(), normalFont));
                shipCell.addElement(new Paragraph("Phone: " + addr.getPhone(), normalFont));
            } else if (userOpt.isPresent()) {
                UserEntity u = userOpt.get();
                shipCell.addElement(new Paragraph(u.getName(), boldFont));
                shipCell.addElement(new Paragraph("Email: " + u.getEmail(), normalFont));
                shipCell.addElement(new Paragraph("Default Delivery Destination", smallFont));
            } else {
                shipCell.addElement(new Paragraph("Default Customer Address", normalFont));
            }
            infoTable.addCell(shipCell);

            // Payment & Order Status Cell
            PdfPCell orderMetaCell = new PdfPCell();
            orderMetaCell.setBackgroundColor(lightBg);
            orderMetaCell.setBorderColor(borderColor);
            orderMetaCell.setPadding(10);
            orderMetaCell.addElement(new Paragraph("PAYMENT & FULFILLMENT STATUS", boldFont));
            
            String paymentMethod = "Instant UPI / QR Code (Md Sadique Amin)";
            orderMetaCell.addElement(new Paragraph("Payment Method: " + paymentMethod, normalFont));
            orderMetaCell.addElement(new Paragraph("Payment Status: " + (order.getPaymentStatus() != null ? order.getPaymentStatus().name() : "PAID"), boldFont));
            orderMetaCell.addElement(new Paragraph("Order Status: " + (order.getOrderStatus() != null ? order.getOrderStatus().name() : "CONFIRMED"), normalFont));
            orderMetaCell.addElement(new Paragraph("Shipping Rail: Express Priority Delivery Across India", smallFont));
            infoTable.addCell(orderMetaCell);

            document.add(infoTable);
            document.add(new Paragraph(" "));

            // 3. Line Items Table
            PdfPTable itemsTable = new PdfPTable(6);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{6f, 44f, 15f, 10f, 12f, 13f});

            // Table Headers
            String[] headers = {"#", "Item Description", "SKU / ID", "Qty", "Price (INR)", "Total (INR)"};
            for (String h : headers) {
                PdfPCell th = new PdfPCell(new Phrase(h, headerFont));
                th.setBackgroundColor(darkBg);
                th.setPadding(6);
                th.setHorizontalAlignment(h.contains("INR") || h.equals("Qty") ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                itemsTable.addCell(th);
            }

            int index = 1;
            double calculatedTotal = 0.0;
            for (OrderItemEntity item : items) {
                Color rowBg = (index % 2 == 0) ? lightBg : Color.WHITE;

                // Product Lookup for Name
                String prodName = "Product #" + item.getProductId();
                if (item.getProductId() != null) {
                    try {
                        Optional<ProductEntity> pOpt = productRepository.findById(item.getProductId());
                        if (pOpt.isPresent()) {
                            prodName = pOpt.get().getProductName();
                        }
                    } catch (Exception ignored) {}
                }

                double unitPrice = item.getPrice() != null ? item.getPrice() : 0.0;
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                double lineTotal = unitPrice * qty;
                calculatedTotal += lineTotal;

                PdfPCell cIndex = new PdfPCell(new Phrase(String.valueOf(index), normalFont));
                cIndex.setBackgroundColor(rowBg);
                cIndex.setBorderColor(borderColor);
                cIndex.setPadding(6);
                itemsTable.addCell(cIndex);

                PdfPCell cName = new PdfPCell(new Phrase(prodName, normalFont));
                cName.setBackgroundColor(rowBg);
                cName.setBorderColor(borderColor);
                cName.setPadding(6);
                itemsTable.addCell(cName);

                PdfPCell cSku = new PdfPCell(new Phrase("#" + item.getProductId(), smallFont));
                cSku.setBackgroundColor(rowBg);
                cSku.setBorderColor(borderColor);
                cSku.setPadding(6);
                itemsTable.addCell(cSku);

                PdfPCell cQty = new PdfPCell(new Phrase(String.valueOf(qty), normalFont));
                cQty.setBackgroundColor(rowBg);
                cQty.setBorderColor(borderColor);
                cQty.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cQty.setPadding(6);
                itemsTable.addCell(cQty);

                PdfPCell cPrice = new PdfPCell(new Phrase("₹" + CURRENCY_FMT.format(unitPrice), normalFont));
                cPrice.setBackgroundColor(rowBg);
                cPrice.setBorderColor(borderColor);
                cPrice.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cPrice.setPadding(6);
                itemsTable.addCell(cPrice);

                PdfPCell cTotal = new PdfPCell(new Phrase("₹" + CURRENCY_FMT.format(lineTotal), boldFont));
                cTotal.setBackgroundColor(rowBg);
                cTotal.setBorderColor(borderColor);
                cTotal.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cTotal.setPadding(6);
                itemsTable.addCell(cTotal);

                index++;
            }

            document.add(itemsTable);

            // 4. Financial Calculation Summary Table
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(40);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            summaryTable.setWidths(new float[]{55f, 45f});

            addSummaryRow(summaryTable, "Items Subtotal:", "₹" + CURRENCY_FMT.format(calculatedTotal), normalFont, borderColor);
            addSummaryRow(summaryTable, "Delivery Charges:", "FREE", normalFont, borderColor);
            addSummaryRow(summaryTable, "GST / Taxes (18%):", "Included", smallFont, borderColor);

            double grandTotal = order.getTotalAmount() != null && order.getTotalAmount() > 0 ? order.getTotalAmount() : calculatedTotal;
            PdfPCell totalLblCell = new PdfPCell(new Phrase("Grand Total:", totalFont));
            totalLblCell.setBackgroundColor(new Color(238, 242, 255));
            totalLblCell.setBorderColor(primaryColor);
            totalLblCell.setPadding(8);
            summaryTable.addCell(totalLblCell);

            PdfPCell totalValCell = new PdfPCell(new Phrase("₹" + CURRENCY_FMT.format(grandTotal), totalFont));
            totalValCell.setBackgroundColor(new Color(238, 242, 255));
            totalValCell.setBorderColor(primaryColor);
            totalValCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalValCell.setPadding(8);
            summaryTable.addCell(totalValCell);

            document.add(summaryTable);

            // 5. Notes & Footer
            document.add(new Paragraph(" "));
            Paragraph terms = new Paragraph("Terms & Conditions:", boldFont);
            document.add(terms);
            document.add(new Paragraph("1. All items are covered under EntityKart 7-Day Replacement Guarantee.", smallFont));
            document.add(new Paragraph("2. This is a computer-generated tax invoice and requires no physical or digital signature.", smallFont));
            document.add(new Paragraph("3. For queries or return assistance, email entitykart@gmail.com or visit entitykart.com/returns.", smallFont));

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate PDF invoice for orderId={}: {}", orderId, e.getMessage(), e);
            throw new RuntimeException("Error generating invoice PDF: " + e.getMessage());
        }
    }

    private void addSummaryRow(PdfPTable table, String label, String value, Font font, Color borderColor) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, font));
        lCell.setBorderColor(borderColor);
        lCell.setPadding(5);
        table.addCell(lCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, font));
        vCell.setBorderColor(borderColor);
        vCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        vCell.setPadding(5);
        table.addCell(vCell);
    }
}
