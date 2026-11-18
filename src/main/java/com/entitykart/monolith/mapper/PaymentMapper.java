package com.entitykart.monolith.mapper;

import com.entitykart.monolith.dto.response.PaymentDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    @Autowired(required = false)
    private OrderRepository orderRepository;

    @Autowired(required = false)
    private UserRepository userRepository;

    public PaymentDTO toDTO(PaymentEntity entity) {
        if (entity == null) {
            return null;
        }
        PaymentDTO dto = new PaymentDTO();
        dto.setPaymentId(entity.getPaymentId());
        dto.setOrderId(entity.getOrderId());
        dto.setAmount(entity.getAmount());
        
        String mode = entity.getPaymentMode() != null ? entity.getPaymentMode().name() : "COD";
        dto.setPaymentMode(mode);
        dto.setPaymentMethod(mode);

        String ref = entity.getTransactionRef() != null ? entity.getTransactionRef() : ("TXN_REF_" + entity.getPaymentId());
        dto.setTransactionRef(ref);
        dto.setTransactionReference(ref);

        String status = entity.getPaymentStatus() != null ? entity.getPaymentStatus().name() : "PENDING";
        dto.setPaymentStatus(status);
        dto.setStatus(status);

        dto.setPaymentDate(entity.getPaymentDate() != null ? entity.getPaymentDate() : entity.getCreatedAt());
        dto.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt() : entity.getPaymentDate());
        dto.setGatewayTransactionId(entity.getGatewayTransactionId());

        if (entity.getOrderId() != null && orderRepository != null) {
            try {
                orderRepository.findById(entity.getOrderId()).ifPresent(order -> {
                    if (order.getCustomerId() != null && userRepository != null) {
                        try {
                            userRepository.findById(order.getCustomerId()).ifPresent(user -> {
                                dto.setCustomerName(user.getName());
                                dto.setCustomerEmail(user.getEmail());
                            });
                        } catch (Exception ignored) {}
                    }
                });
            } catch (Exception ignored) {}
        }

        return dto;
    }

    public PaymentEntity toEntity(PaymentDTO dto) {
        if (dto == null) {
            return null;
        }
        PaymentEntity entity = new PaymentEntity();
        entity.setPaymentId(dto.getPaymentId());
        entity.setOrderId(dto.getOrderId());
        entity.setAmount(dto.getAmount());
        if (dto.getPaymentMode() != null && !dto.getPaymentMode().isEmpty()) {
            try {
                entity.setPaymentMode(PaymentEntity.PaymentMode.valueOf(dto.getPaymentMode().toUpperCase()));
            } catch (Exception e) {
                entity.setPaymentMode(PaymentEntity.PaymentMode.CARD);
            }
        }
        entity.setTransactionRef(dto.getTransactionRef());
        if (dto.getPaymentStatus() != null && !dto.getPaymentStatus().isEmpty()) {
            try {
                entity.setPaymentStatus(PaymentEntity.PaymentStatus.valueOf(dto.getPaymentStatus().toUpperCase()));
            } catch (Exception e) {
                entity.setPaymentStatus(PaymentEntity.PaymentStatus.PENDING);
            }
        }
        entity.setPaymentDate(dto.getPaymentDate());
        return entity;
    }
}
