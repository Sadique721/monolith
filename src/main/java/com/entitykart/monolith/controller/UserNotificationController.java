package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.UserNotificationDTO;
import com.entitykart.monolith.entity.NotificationEntity;
import com.entitykart.monolith.repository.NotificationRepository;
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
public class UserNotificationController {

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
