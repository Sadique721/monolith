package com.entitykart.monolith.mapper;

import com.entitykart.monolith.dto.response.OrderDTO;
import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.OrderItemEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PaymentRepository paymentRepository;

    public OrderDTO toDTO(OrderEntity entity, List<OrderItemEntity> items) {
        if (entity == null) {
            return null;
        }
        OrderDTO dto = new OrderDTO();
        dto.setOrderId(entity.getOrderId());
        dto.setCustomerId(entity.getCustomerId());
        dto.setAddressId(entity.getAddressId());
        dto.setTotalAmount(entity.getTotalAmount());
        dto.setOrderStatus(entity.getOrderStatus().name());
        dto.setPaymentStatus(entity.getPaymentStatus().name());
        dto.setOrderDate(entity.getOrderDate());
        dto.setCreatedAt(entity.getCreatedAt());

        if (entity.getCustomerId() != null) {
            try {
                userRepository.findById(entity.getCustomerId()).ifPresent(u -> {
                    dto.setCustomerName(u.getName());
                    dto.setCustomerEmail(u.getEmail());
                    dto.setCustomerPhone(u.getContactNum());
                });
            } catch (Exception ignored) {}
        }

        if (entity.getAddressId() != null) {
            try {
                addressRepository.findById(entity.getAddressId()).ifPresent(a -> {
                    String fullAddr = String.format("%s, %s, %s - %s", 
                            a.getStreetAddress(), a.getCity(), a.getState(), a.getZipCode());
                    dto.setShippingAddress(fullAddr);
                });
            } catch (Exception ignored) {}
        }

        try {
            paymentRepository.findByOrderId(entity.getOrderId()).ifPresent(p -> {
                if (p.getPaymentMode() != null) {
                    dto.setPaymentMethod(p.getPaymentMode().name());
                }
            });
        } catch (Exception ignored) {}

        if (dto.getPaymentMethod() == null) {
            dto.setPaymentMethod("COD");
        }

        if (items != null) {
            dto.setItems(items.stream().map(item -> {
                OrderDTO.OrderItemDTO d = new OrderDTO.OrderItemDTO();
                d.setProductId(item.getProductId());
                d.setVariantId(item.getVariantId());
                d.setVariantName(item.getVariantName());
                d.setQuantity(item.getQuantity());
                d.setPrice(item.getPrice());
                d.setSubtotal(item.getQuantity() * item.getPrice());

                if (item.getProductId() != null) {
                    try {
                        Optional<ProductEntity> productOpt = productRepository.findById(item.getProductId());
                        if (productOpt.isPresent()) {
                            ProductEntity p = productOpt.get();
                            d.setProductName(p.getProductName());
                            d.setProductImageURL(p.getMainImageURL());
                        }
                    } catch (Exception ignored) {
                    }
                }
                return d;
            }).collect(Collectors.toList()));
        }
        return dto;
    }

}
