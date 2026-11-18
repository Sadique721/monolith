package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.request.BuyNowRequest;
import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.dto.response.OrderResponse;
import com.entitykart.monolith.service.OrderService;
import com.entitykart.monolith.event.CartCheckoutEvent;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.entitykart.monolith.service.InvoiceService;

import com.entitykart.monolith.exception.UnauthorizedException;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final InvoiceService invoiceService;

    @GetMapping("/{orderId}/invoice")
    public ResponseEntity<byte[]> downloadInvoice(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {

        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInCustomerId == null && !isAdmin) {
            throw new UnauthorizedException("Unauthorized: Authentication required to download invoice");
        }
        OrderDTO order = orderService.getOrder(orderId);
        if (!order.getCustomerId().equals(loggedInCustomerId) && !isAdmin) {
            throw new UnauthorizedException("Unauthorized to download invoice for this order");
        }

        byte[] pdfBytes = invoiceService.generateInvoicePdf(orderId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Invoice_Order_" + orderId + ".pdf\"; filename*=UTF-8''Invoice_Order_" + orderId + ".pdf")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header("X-Content-Type-Options", "nosniff")
                .body(pdfBytes);
    }

    @GetMapping(value = "/{orderId}/invoice/view", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> viewInvoiceInline(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {

        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInCustomerId == null && !isAdmin) {
            throw new UnauthorizedException("Unauthorized: Authentication required to view invoice");
        }
        OrderDTO order = orderService.getOrder(orderId);
        if (!order.getCustomerId().equals(loggedInCustomerId) && !isAdmin) {
            throw new UnauthorizedException("Unauthorized to view invoice for this order");
        }

        byte[] pdfBytes = invoiceService.generateInvoicePdf(orderId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"Invoice_Order_" + orderId + ".pdf\"; filename*=UTF-8''Invoice_Order_" + orderId + ".pdf")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header("X-Content-Type-Options", "nosniff")
                .body(pdfBytes);
    }

    @PostMapping
    public OrderDTO createOrder(@RequestBody CartCheckoutEvent event) {
        return orderService.createOrder(event);
    }

    @GetMapping("/{orderId}")
    public OrderDTO getOrder(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInCustomerId == null && !isAdmin) {
            throw new UnauthorizedException("Unauthorized: Authentication required to view this order");
        }
        OrderDTO order = orderService.getOrder(orderId);
        if (!order.getCustomerId().equals(loggedInCustomerId) && !isAdmin) {
            throw new UnauthorizedException("Unauthorized to view this order");
        }
        return order;
    }

    @GetMapping("/customer/{customerId}")
    public Page<OrderDTO> getCustomerOrders(
            @PathVariable Long customerId,
            Pageable pageable,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInCustomerId == null && !isAdmin) {
            throw new UnauthorizedException("Unauthorized: Authentication required to view these orders");
        }
        if (!customerId.equals(loggedInCustomerId) && !isAdmin) {
            throw new UnauthorizedException("Unauthorized to view these orders");
        }
        return orderService.getOrdersByCustomer(customerId, pageable, isAdmin);
    }

    @GetMapping({"", "/all"})
    public Page<OrderDTO> getAllOrders(
            @RequestParam(value = "customerId", required = false) Long customerId,
            @RequestParam(value = "all", required = false, defaultValue = "false") boolean fetchAll,
            Pageable pageable,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        
        // Admin Portal explicit all-orders view
        if (isAdmin && fetchAll && customerId == null) {
            return orderService.getAllOrders(pageable);
        }

        Long targetId = customerId != null ? customerId : loggedInCustomerId;
        if (targetId != null) {
            if (loggedInCustomerId != null && !targetId.equals(loggedInCustomerId) && !isAdmin) {
                throw new RuntimeException("Unauthorized to view these orders");
            }
            return orderService.getOrdersByCustomer(targetId, pageable, isAdmin);
        }

        if (isAdmin) {
            return orderService.getAllOrders(pageable);
        }
        throw new RuntimeException("Access denied: Authentication required to view orders");
    }

    @PostMapping("/{orderId}/cancel")
    public OrderDTO cancelOrder(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        return orderService.cancelOrder(orderId, loggedInCustomerId, isAdmin);
    }

    @PostMapping("/buy-now")
    public OrderResponse buyNow(
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole,
            @RequestBody BuyNowRequest request) {
        if (loggedInCustomerId != null && request.getCustomerId() != null &&
                !loggedInCustomerId.equals(request.getCustomerId()) && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Unauthorized: cannot place direct order for another customer");
        }
        if (request.getCustomerId() == null && loggedInCustomerId != null) {
            request.setCustomerId(loggedInCustomerId);
        }
        return orderService.buyNow(request);
    }

    @PutMapping("/{orderId}/status")
    public void updateStatus(
            @PathVariable Long orderId,
            @RequestParam String status,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (loggedInCustomerId != null && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access Denied: Admin role required to update order status");
        }
        orderService.updateOrderStatus(orderId, status);
    }

    @PatchMapping("/{orderId}/status")
    public void patchStatus(
            @PathVariable Long orderId,
            @RequestParam String status,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (loggedInCustomerId != null && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access Denied: Admin role required to update order status");
        }
        orderService.updateOrderStatus(orderId, status);
    }

    @PutMapping("/{orderId}/payment-status")
    public void updatePaymentStatus(
            @PathVariable Long orderId,
            @RequestParam String status,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInCustomerId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole) {
        if (loggedInCustomerId != null && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access Denied: Admin role required to update payment status");
        }
        orderService.updatePaymentStatus(orderId, status);
    }
}
