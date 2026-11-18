package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.PaymentRefundTaskEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRefundTaskRepository extends JpaRepository<PaymentRefundTaskEntity, Long> {

    Optional<PaymentRefundTaskEntity> findByIdempotencyKey(String idempotencyKey);

    List<PaymentRefundTaskEntity> findByOrderId(Long orderId);

    List<PaymentRefundTaskEntity> findByPaymentId(Long paymentId);

    @Query(value = "SELECT * FROM payment_refund_tasks " +
            "WHERE (status IN ('PENDING', 'RETRY') AND next_retry_at <= :now) " +
            "   OR (status = 'PROCESSING' AND lease_expires_at IS NOT NULL AND lease_expires_at <= :now) " +
            "ORDER BY task_id ASC LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<PaymentRefundTaskEntity> findClaimableTasksForWorker(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM PaymentRefundTaskEntity r WHERE r.orderId = :orderId AND r.status = 'SUCCESS'")
    BigDecimal sumSuccessfulRefundsByOrderId(@Param("orderId") Long orderId);

    @Query("SELECT COUNT(r) FROM PaymentRefundTaskEntity r WHERE r.orderId = :orderId AND r.status NOT IN ('SUCCESS', 'MANUAL_REVIEW')")
    long countNonTerminalTasksByOrderId(@Param("orderId") Long orderId);

    @Modifying
    @Query("UPDATE PaymentRefundTaskEntity r SET r.status = 'PROCESSING', r.workerId = :workerId, " +
            "r.leaseExpiresAt = :leaseExpiresAt, r.updatedAt = :now WHERE r.taskId = :taskId")
    int claimTaskLease(@Param("taskId") Long taskId, @Param("workerId") String workerId,
                       @Param("leaseExpiresAt") LocalDateTime leaseExpiresAt, @Param("now") LocalDateTime now);
}
