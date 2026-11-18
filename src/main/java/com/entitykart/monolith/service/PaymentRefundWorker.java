package com.entitykart.monolith.service;

import com.entitykart.monolith.entity.OrderEntity;
import com.entitykart.monolith.entity.PaymentEntity;
import com.entitykart.monolith.entity.PaymentRefundTaskEntity;
import com.entitykart.monolith.repository.OrderRepository;
import com.entitykart.monolith.repository.PaymentRefundTaskRepository;
import com.entitykart.monolith.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentRefundWorker {

    private final PaymentRefundTaskRepository paymentRefundTaskRepository;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final RazorpayService razorpayService;

    private final String workerId = "REFUND_WORKER_" + UUID.randomUUID().toString().substring(0, 8);

    @Scheduled(fixedDelay = 15000)
    public void processPendingRefundTasks() {
        LocalDateTime now = LocalDateTime.now();
        List<PaymentRefundTaskEntity> claimableTasks;
        try {
            claimableTasks = paymentRefundTaskRepository.findClaimableTasksForWorker(now, 10);
        } catch (Exception e) {
            log.error("Failed to query claimable refund tasks: {}", e.getMessage());
            return;
        }

        if (claimableTasks == null || claimableTasks.isEmpty()) {
            return;
        }

        log.info("Processing {} claimable refund tasks with workerId={}", claimableTasks.size(), workerId);

        for (PaymentRefundTaskEntity task : claimableTasks) {
            processSingleTask(task);
        }
    }

    private void processSingleTask(PaymentRefundTaskEntity task) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime leaseExpiresAt = now.plusSeconds(60);

        // Phase 1: Claim lease
        int claimed = paymentRefundTaskRepository.claimTaskLease(task.getTaskId(), workerId, leaseExpiresAt, now);
        if (claimed == 0) {
            log.info("Task #{} was claimed by another worker. Skipping.", task.getTaskId());
            return;
        }

        // Phase 2: Call payment gateway outside of DB lock
        RazorpayService.RazorpayRefundResponse refundRes = null;
        String errorMessage = null;
        try {
            refundRes = razorpayService.issueRefund(
                    task.getGatewayPaymentId(),
                    task.getAmount().doubleValue(),
                    task.getIdempotencyKey()
            );
        } catch (Exception ex) {
            errorMessage = ex.getMessage();
            log.warn("Gateway refund failed for task #{}: {}", task.getTaskId(), errorMessage);
        }

        // Phase 3: Completion transaction (lock order: orders -> payments -> payment_refund_tasks)
        completeRefundTask(task.getTaskId(), refundRes, errorMessage);
    }

    @Transactional(rollbackFor = Exception.class)
    public void completeRefundTask(Long taskId, RazorpayService.RazorpayRefundResponse refundRes, String errorMessage) {
        PaymentRefundTaskEntity task = paymentRefundTaskRepository.findById(taskId).orElse(null);
        if (task == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        if (refundRes != null && ("processed".equalsIgnoreCase(refundRes.getStatus()) || refundRes.isMock())) {
            task.setStatus("SUCCESS");
            task.setGatewayRefundId(refundRes.getRefundId());
            task.setErrorMessage(null);
            task.setUpdatedAt(now);
            paymentRefundTaskRepository.save(task);

            // Update payment record
            Optional<PaymentEntity> paymentOpt = paymentRepository.findById(task.getPaymentId());
            if (paymentOpt.isEmpty() && task.getOrderId() != null) {
                paymentOpt = paymentRepository.findByOrderId(task.getOrderId());
            }

            paymentOpt.ifPresent(payment -> {
                payment.transitionTo(PaymentEntity.PaymentStatus.REFUNDED);
                payment.setGatewayResponseText("Refund processed: " + refundRes.getRefundId());
                paymentRepository.save(payment);
            });

            // Reconcile order refund balance
            if (task.getOrderId() != null) {
                BigDecimal totalRefunded = paymentRefundTaskRepository.sumSuccessfulRefundsByOrderId(task.getOrderId());
                orderRepository.findById(task.getOrderId()).ifPresent(order -> {
                    BigDecimal orderTotal = BigDecimal.valueOf(order.getTotalAmount() != null ? order.getTotalAmount() : 0.0);
                    if (totalRefunded.compareTo(orderTotal) >= 0) {
                        order.setPaymentStatus(OrderEntity.PaymentStatus.REFUNDED);
                        order.setUpdatedAt(now);
                        orderRepository.save(order);
                        log.info("Order #{} payment status transitioned to REFUNDED (total refunded: {})", order.getOrderId(), totalRefunded);
                    }
                });
            }

            log.info("Refund task #{} COMPLETED successfully. RefundId={}", task.getTaskId(), refundRes.getRefundId());
        } else {
            int retries = task.getRetryCount() + 1;
            task.setRetryCount(retries);
            task.setErrorMessage(errorMessage != null ? errorMessage : "Gateway returned null or non-success status");
            task.setUpdatedAt(now);

            if (retries >= task.getMaxRetries()) {
                task.setStatus("MANUAL_REVIEW");
                log.error("Refund task #{} reached max retries ({}). Marked MANUAL_REVIEW.", task.getTaskId(), task.getMaxRetries());

                if (task.getOrderId() != null) {
                    orderRepository.findById(task.getOrderId()).ifPresent(order -> {
                        order.setPaymentStatus(OrderEntity.PaymentStatus.REFUND_FAILED);
                        order.setUpdatedAt(now);
                        orderRepository.save(order);
                    });
                }
            } else {
                task.setStatus("RETRY");
                long delaySeconds = 30L * (1L << (retries - 1));
                task.setNextRetryAt(now.plusSeconds(delaySeconds));
                log.info("Refund task #{} scheduled for RETRY in {} seconds (attempt {}/{})", task.getTaskId(), delaySeconds, retries, task.getMaxRetries());
            }

            paymentRefundTaskRepository.save(task);
        }
    }
}
