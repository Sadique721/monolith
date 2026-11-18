package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    List<OrderEntity> findByCustomerId(Long customerId);

    long countByCustomerId(Long customerId);

    Page<OrderEntity> findByCustomerIdOrderByOrderDateDesc(Long customerId, Pageable pageable);

    Page<OrderEntity> findByCustomerIdAndOrderStatusNotOrderByOrderDateDesc(Long customerId, OrderEntity.OrderStatus status, Pageable pageable);

    Page<OrderEntity> findAllByOrderByOrderDateDesc(Pageable pageable);

    List<OrderEntity> findByOrderStatus(OrderEntity.OrderStatus status);

    List<OrderEntity> findByOrderStatusAndOrderDateBefore(OrderEntity.OrderStatus status, java.time.LocalDateTime cutoff);

    java.util.Optional<OrderEntity> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE OrderEntity o SET o.orderStatus = :newStatus, o.updatedAt = :now " +
            "WHERE o.orderId = :orderId AND o.orderStatus IN :allowedStatuses")
    int updateOrderStatusIfIn(@org.springframework.data.repository.query.Param("orderId") Long orderId,
                              @org.springframework.data.repository.query.Param("newStatus") OrderEntity.OrderStatus newStatus,
                              @org.springframework.data.repository.query.Param("allowedStatuses") List<OrderEntity.OrderStatus> allowedStatuses,
                              @org.springframework.data.repository.query.Param("now") java.time.LocalDateTime now);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE OrderEntity o SET o.paymentStatus = :paymentStatus, o.updatedAt = :now WHERE o.orderId = :orderId")
    int updatePaymentStatus(@org.springframework.data.repository.query.Param("orderId") Long orderId,
                            @org.springframework.data.repository.query.Param("paymentStatus") OrderEntity.PaymentStatus paymentStatus,
                            @org.springframework.data.repository.query.Param("now") java.time.LocalDateTime now);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("UPDATE OrderEntity o SET o.orderStatus = :orderStatus, o.paymentStatus = :paymentStatus, o.updatedAt = :now " +
            "WHERE o.orderId = :orderId AND o.orderStatus = :expectedOrderStatus")
    int updateOrderStatusAndPaymentStatusIfIn(@org.springframework.data.repository.query.Param("orderId") Long orderId,
                                             @org.springframework.data.repository.query.Param("orderStatus") OrderEntity.OrderStatus orderStatus,
                                             @org.springframework.data.repository.query.Param("paymentStatus") OrderEntity.PaymentStatus paymentStatus,
                                             @org.springframework.data.repository.query.Param("expectedOrderStatus") OrderEntity.OrderStatus expectedOrderStatus,
                                             @org.springframework.data.repository.query.Param("now") java.time.LocalDateTime now);
}
