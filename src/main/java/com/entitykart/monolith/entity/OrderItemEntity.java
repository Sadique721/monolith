package com.entitykart.monolith.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import lombok.Data;

@Entity
@Table(name = "order_items")
@SQLDelete(sql = "UPDATE order_items SET deleted = true, deleted_at = NOW() WHERE order_item_id = ?")
@SQLRestriction("deleted = false")
@Data
public class OrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderItemId;

    @Column(name = "order_id")
    private Long orderId;

    private Long productId;

    @Column(name = "variant_id")
    private Long variantId;

    @Column(length = 100)
    private String sku;

    @Column(length = 255)
    private String variantName;

    private Integer quantity;
    private Double price;

    /** DB-computed: quantity * price. Do NOT set manually — MySQL generates this. */
    @jakarta.persistence.Column(insertable = false, updatable = false)
    private Double subtotal;

    @Column(nullable = false)
    private boolean deleted = false;

    private LocalDateTime deletedAt;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", insertable = false, updatable = false)
    private OrderEntity order;
}
