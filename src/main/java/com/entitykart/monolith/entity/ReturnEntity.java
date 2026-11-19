package com.entitykart.monolith.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import lombok.Data;

@Entity
@Table(name = "returns")
@SQLDelete(sql = "UPDATE returns SET deleted = true, deleted_at = NOW() WHERE return_id = ?")
@SQLRestriction("deleted = false")
@Data
public class ReturnEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long returnId;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReturnStatus status;

    private Double refundAmount;

    private String adminNote;

    private String rejectionReason;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private boolean deleted = false;

    private LocalDateTime deletedAt;

    public enum ReturnStatus {
        PENDING,
        REQUESTED,    // DB seeder uses REQUESTED (initial state)
        APPROVED,
        REJECTED,
        COMPLETED,    // DB seeder uses COMPLETED (return fully processed)
        REFUNDED
    }


    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = ReturnStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
