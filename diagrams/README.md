# EntityKart Architecture & Flow Diagrams

This folder contains all architectural, workflow, sequence, state, and entity diagrams for the **EntityKart Monolith** project.

---

## 1. Inventory & Concurrency: Two-Level Atomic Conditional Update Pattern
*File: `diagrams/01_inventory_two_level_atomic_update_flow.mmd`*

```mermaid
flowchart TD
    A[Checkout Request] --> B{Variant ID Provided?}
    B -- Yes --> C[Atomic Variant Stock Deduction]
    C -->|deductStockIfAvailable variant| D{Variant Stock >= Qty?}
    D -- No --> E[Reject: Insufficient Variant Stock]
    D -- Yes --> F[Atomic Parent Product Stock Deduction]
    F -->|deductStockIfAvailable product| G{Product Stock >= Qty?}
    G -- No --> H[Compensate: Restore Variant Stock & Reject]
    G -- Yes --> I[Save Order & OrderItems with variant_id]
    B -- No --> J[Atomic Parent Product Stock Deduction]
    J --> G
    I --> K[Set Order PENDING_PAYMENT]
    K --> L{Payment Result}
    L -- SUCCESS --> M[Order PLACED / PAID]
    L -- FAILED --> N[Immediate Atomic Stock Restoration]
    L -- Timeout 15m --> O[Reconciler Atomic Stock Restoration]
    O --> P{Late Webhook Arrives?}
    P -- Yes --> Q[Initiate Auto-Refund / Hold for Review - Do NOT Resell]
```

---

## 2. Payment State Machine & Lifecycle Transitions
*File: `diagrams/02_payment_state_machine.mmd`*

```mermaid
stateDiagram-v2
    [*] --> CREATED: Checkout / Order Initiated
    CREATED --> PENDING: Payment Link / Gateway Session Issued
    CREATED --> FAILED: Immediate Gateway Rejection

    PENDING --> SUCCESS: Cryptographic Checkout Verify / Webhook payment.captured / COD on Delivery
    PENDING --> FAILED: Gateway Failure / Timeout / Declined

    FAILED --> PENDING: Customer Payment Retry

    SUCCESS --> REFUNDED: Admin / System Refund Processed

    note right of SUCCESS
      PROTECTED TERMINAL STATE:
      - Cannot be overwritten by FAILED
      - Duplicate SUCCESS is an idempotent NO-OP
      - Replays emit no duplicate emails or cart events
    end note

    REFUNDED --> [*]
```

---

## 3. Inventory & Order Data Model (Entity Relationship)
*File: `diagrams/03_inventory_entity_relationship.mmd`*

```mermaid
erDiagram
    products ||--o{ product_variants : "has variants"
    products ||--o{ cart_items : "referenced in cart"
    products ||--o{ order_items : "referenced in order"
    orders ||--o{ order_items : "contains"
    orders ||--o{ payments : "has payments"

    products {
        bigint product_id PK
        int stock_quantity "Maintained & decremented"
        varchar status "Available / OutOfStock"
        decimal price
    }

    product_variants {
        bigint variant_id PK
        bigint product_id FK
        varchar sku
        int stock_quantity "Variant specific stock"
        decimal price
    }

    cart_items {
        bigint cart_item_id PK
        bigint customer_id "UQ (customer_id, product_id, variant_id)"
        bigint product_id "FK products"
        bigint variant_id "FK product_variants"
        int quantity
    }

    orders {
        bigint order_id PK
        bigint customer_id
        varchar order_status "PENDING_PAYMENT, PLACED, CANCELLED"
        varchar payment_status "UNPAID, PAID, FAILED, REFUNDED"
        decimal total_amount
    }

    order_items {
        bigint order_item_id PK
        bigint order_id FK
        bigint product_id FK
        bigint variant_id "Variant tracking"
        int quantity
        decimal price
        double subtotal
    }
```

---

## 4. End-to-End Inventory & Checkout Sequence Flow
*File: `diagrams/04_inventory_call_flow_sequence.mmd`*

```mermaid
sequenceDiagram
    autonumber
    actor User as Customer / Client
    participant CartCtrl as CartController
    participant CartSvc as CartService
    participant OrderSvc as OrderService
    participant ProdRepo as ProductRepository
    participant VarRepo as ProductVariantRepository
    participant OrderRepo as OrderRepository
    participant PaySvc as PaymentService
    participant Gateway as Payment Gateway / Webhook

    User->>CartCtrl: POST /api/cart/checkout
    CartCtrl->>CartSvc: checkout(request)
    CartSvc->>OrderSvc: createOrder(CartCheckoutEvent)
    
    alt Variant ID Present
        OrderSvc->>VarRepo: deductStockIfAvailable(variantId, qty)
        VarRepo-->>OrderSvc: 1 (Success) / 0 (Insufficient)
    end
    
    OrderSvc->>ProdRepo: deductStockIfAvailable(productId, qty)
    ProdRepo-->>OrderSvc: 1 (Success) / 0 (Insufficient)
    
    OrderSvc->>OrderRepo: save(order) [PENDING_PAYMENT]
    OrderSvc-->>CartSvc: OrderDTO
    CartSvc-->>User: OrderResponse

    alt Payment Success via Webhook
        Gateway->>PaySvc: POST /api/payments/razorpay/webhook (payment.captured)
        PaySvc->>PaySvc: verifyWebhookSignature()
        PaySvc->>OrderSvc: updatePaymentStatus(orderId, PAID)
        OrderSvc->>OrderRepo: setOrderStatus(PLACED)
    else Payment Failure / Expired 15m
        Gateway->>PaySvc: payment.failed / 15m Reconciler
        PaySvc->>OrderSvc: restoreStock()
        OrderSvc->>ProdRepo: restoreStock(productId, qty)
        OrderSvc->>VarRepo: restoreStock(variantId, qty)
    end
```

---

## 5. Phase 1B: Corrected Enterprise Inventory, Payment & Reconciliation Lifecycle
*File: `diagrams/05_corrected_inventory_payment_lifecycle.mmd`*

```mermaid
flowchart TD
    subgraph S1 [1. Checkout Initiation & Idempotency]
        A[Client Checkout Request] --> B{Idempotency Key Present?}
        B -- Yes --> C[Atomic Insert Idempotency Key]
        C -->|Duplicate Key / Processing| D[Return Cached Response or 409 Conflict]
        C -->|New Key Claimed| E[Sort Items by ID to Prevent Deadlocks]
        B -- No --> E
    end

    subgraph S2 [2. Authoritative Stock Reservation]
        E --> F{Item Has Variant?}
        F -- Yes (variant_id > 0) --> G[Atomic UPDATE product_variants stock WHERE stock >= qty]
        G -->|rowsAffected == 0| H[Rollback TX & Throw Insufficient Stock]
        G -->|rowsAffected == 1| I[Item Reserved]
        F -- No (variant_id == 0/null) --> J[Atomic UPDATE products stock WHERE stock >= qty]
        J -->|rowsAffected == 0| H
        J -->|rowsAffected == 1| I
        I --> K{All Items Reserved?}
        K -- No --> H
        K -- Yes --> L[Create Order in PENDING_PAYMENT & Save OrderItems with variant_id]
        L --> M[Mark Idempotency Key COMPLETED]
    end

    subgraph S3 [3. Payment & Webhook Coordination]
        L --> N{Payment Gateway Callback}
        N -- SUCCESS within 15m --> O[Atomically transition Order to PLACED / PAID]
        N -- FAILED within 15m --> P[Record Payment FAILED - Keep Order PENDING_PAYMENT for retry]
        N -- User Cancels --> Q[Atomic CAS Order to CANCELLED & Immediately Restore Stock]
    end

    subgraph S4 [4. 15-Minute Reconciler vs. Late Webhook]
        L --> R[Scheduler Scans PENDING_PAYMENT older than 15m]
        R --> S[Atomic CAS: UPDATE orders SET CANCELLED WHERE PENDING_PAYMENT]
        S -->|rowsAffected == 1| T[Restore Authoritative Stock: Variant or Product]
        S -->|rowsAffected == 0 (Already claimed/paid)| U[Skip Order]
        
        T --> V{Late Webhook payment.captured Arrives?}
        V -- Yes --> W[Order ALREADY CANCELLED: Do NOT Resell]
        W --> X[Mark Payment PAID & Trigger Auto-Refund API to Customer]
    end
```

---

## 6. Deadlock-Free Inventory Composite Lock Ordering
*File: `diagrams/06_deadlock_free_composite_locking.mmd`*

```mermaid
flowchart TD
    subgraph Input [Cart Items with Mixed Products & Variants]
        I1["Item A: Product #12 (Simple Product)"]
        I2["Item B: Product #3 (Simple Product)"]
        I3["Item C: Variant #45 (Product #8)"]
        I4["Item D: Variant #10 (Product #2)"]
    end

    subgraph Normalization [1. Map to Composite Lock Target]
        N1["('PRODUCT', 12)"]
        N2["('PRODUCT', 3)"]
        N3["('VARIANT', 45)"]
        N4["('VARIANT', 10)"]
    end

    subgraph Sorting [2. Global Deterministic Total Ordering]
        S["Sort Criteria:<br/>1. inventory_type ASC ('PRODUCT' < 'VARIANT')<br/>2. inventory_id ASC"]
        O1["Lock Target 1: ('PRODUCT', 3)"]
        O2["Lock Target 2: ('PRODUCT', 12)"]
        O3["Lock Target 3: ('VARIANT', 10)"]
        O4["Lock Target 4: ('VARIANT', 45)"]
    end

    subgraph Execution [3. Deadlock-Free Sequential Atomic Locking]
        E1["UPDATE products SET stock = stock - qty WHERE product_id = 3 AND stock >= qty"]
        E2["UPDATE products SET stock = stock - qty WHERE product_id = 12 AND stock >= qty"]
        E3["UPDATE product_variants SET stock = stock - qty WHERE variant_id = 10 AND stock >= qty"]
        E4["UPDATE product_variants SET stock = stock - qty WHERE variant_id = 45 AND stock >= qty"]
    end

    subgraph Outcome [4. Safe Execution Guarantee]
        R["Global Total Ordering Eliminates Circular Wait (Coffman Condition 4)<br/>Deadlocks are Mathematically Impossible Across Concurrent Checkouts"]
    end

    I1 --> N1
    I2 --> N2
    I3 --> N3
    I4 --> N4

    N1 & N2 & N3 & N4 --> S
    S --> O1 --> O2 --> O3 --> O4
    O1 --> E1
    O2 --> E2
    O3 --> E3
    O4 --> E4
    E4 --> R
```

---

## 7. Durable Late-Payment Refund Workflow (Transactional Outbox)
*File: `diagrams/07_durable_refund_outbox_workflow.mmd`*

```mermaid
flowchart TD
    subgraph Trigger [Late Webhook Ingestion]
        W1[Razorpay Webhook: payment.captured] --> W2[Verify Raw Body HMAC-SHA256 Signature]
        W2 --> W3{Check Order Status}
        W3 -->|order_status == CANCELLED| L1[Late Payment Detected: Inventory already released!]
    end

    subgraph OutboxTransaction [Atomic Outbox Enrollment TX]
        L1 --> T1[Record Payment Status = 'SUCCESS' / 'CAPTURED']
        T1 --> T2["Insert into payment_refund_tasks:<br/>status = 'PENDING'<br/>idempotency_key = 'REFUND_ORD_{orderId}_{paymentId}'<br/>amount = totalAmount<br/>retry_count = 0"]
        T2 --> T3[Commit DB Transaction & Return 200 OK to Gateway]
    end

    subgraph DurableWorker [Resilient Refund Outbox Worker]
        R1[Scheduled Task: Every 30 seconds] --> R2["SELECT * FROM payment_refund_tasks<br/>WHERE status = 'PENDING' OR (status = 'RETRY' AND next_retry_at <= NOW())<br/>FOR UPDATE SKIP LOCKED"]
        R2 --> R3[Call Razorpay Refund API with Idempotency-Key]
        R3 -->|200 OK / Refund Created| S1["Update payment_refund_tasks:<br/>status = 'SUCCESS'<br/>gateway_refund_id = rzp_ref_xxx"]
        S1 --> S2["Update payments:<br/>payment_status = 'REFUNDED'"]
        
        R3 -->|Gateway Error / Timeout| F1{retry_count < max_retries?}
        F1 -->|Yes| F2["status = 'RETRY'<br/>retry_count = retry_count + 1<br/>next_retry_at = NOW() + 2^retries * 30s"]
        F1 -->|No| F3["status = 'MANUAL_REVIEW'<br/>Alert Operations & Finance Team"]
    end
```

---

## 8. Order Cancellation & Stock Restoration State Machine
*File: `diagrams/08_order_cancellation_state_machine.mmd`*

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: Online Checkout Created
    [*] --> PLACED: COD Order Created

    PENDING_PAYMENT --> PLACED: Payment Captured (SUCCESS within 15m)
    PENDING_PAYMENT --> CANCELLED: Customer Cancels [CAS rowsAffected == 1 -> Restore Stock]
    PENDING_PAYMENT --> CANCELLED: Admin Cancels [CAS rowsAffected == 1 -> Restore Stock]
    PENDING_PAYMENT --> CANCELLED: 15-Min Scheduler Cancels [CAS rowsAffected == 1 -> Restore Stock]

    PLACED --> CONFIRMED: Admin / Merchant Confirms
    PLACED --> CANCELLED: Customer Cancels [CAS rowsAffected == 1 -> Restore Stock]
    PLACED --> CANCELLED: Admin Cancels [CAS rowsAffected == 1 -> Restore Stock]

    CONFIRMED --> PROCESSING: Warehouse Fulfillment Starts
    CONFIRMED --> CANCELLED: Admin Cancels [CAS rowsAffected == 1 -> Restore Stock]

    PROCESSING --> SHIPPED: Courier Dispatched
    PROCESSING --> CANCELLED: Admin Cancels [CAS rowsAffected == 1 -> Restore Stock]

    SHIPPED --> DELIVERED: Customer Receives Order
    
    note right of SHIPPED
        Cancellation FORBIDDEN.
        Customer must initiate RETURN workflow after delivery.
    end note

    DELIVERED --> RETURNED: Return Approved & Refund Issued
    DELIVERED --> [*]

    CANCELLED --> [*]: Terminal State. Stock Restored Exactly Once.
    RETURNED --> [*]: Terminal State.
```

---

## 9. Global Database Lock Ordering Hierarchy
*File: `diagrams/09_global_database_lock_ordering_hierarchy.mmd`*

```mermaid
flowchart TD
    subgraph ResourceHierarchy [Global Database Resource Hierarchy: Strict Ascending Lock Order]
        direction TB
        L1["Level 1: Idempotency Keys (checkout_idempotency_keys)"]
        L2["Level 2: Orders (orders) - Sorted by order_id ASC"]
        L3["Level 3: Order Items (order_items)"]
        L4["Level 4: Authoritative Inventory - Sorted by (inventory_type, inventory_id) ASC"]
        L5["Level 5: Cart Items (cart_items)"]
        L6["Level 6: Payments (payments) - Sorted by payment_id ASC"]
        L7["Level 7: Outbox / Webhook Events (payment_refund_tasks, payment_webhook_events)"]
        
        L1 --> L2 --> L3 --> L4 --> L5 --> L6 --> L7
    end

    subgraph Operation1 [Checkout / Buy Now Transaction]
        C1["1. Lock/Insert Idempotency Key (L1)"]
        C2["2. Lock Inventory: Sort targets by (type, id) ASC (L4)"]
        C3["3. Insert Order & Order Items (L2, L3)"]
        C4["4. Delete Cart Items (L5)"]
        C5["5. Update Idempotency Key (L1)"]
        C1 --> C2 --> C3 --> C4 --> C5
    end

    subgraph Operation2 [Cancellation Transaction (Customer / Admin / Scheduler)]
        X1["1. Atomic CAS UPDATE orders SET CANCELLED (L2)"]
        X2["2. If rowsAffected == 1: Sort order items by (type, id) ASC (L4)"]
        X3["3. Execute Stock Restoration in Strict Sorted Order (L4)"]
        X4["4. If Paid: Insert into payment_refund_tasks (L7)"]
        X1 --> X2 --> X3 --> X4
    end

    subgraph DeadlockSafety [Deadlock Immunity Proof]
        P["Both Checkout and Cancellation acquire Level 4 Inventory locks in the EXACT SAME deterministic sorted order (PRODUCT < VARIANT, id ASC).<br/>Therefore, Circular Wait (Coffman Condition 4) is mathematically eliminated."]
    end
```

---

## 10. Webhook and Scheduler CAS Concurrency Race
*File: `diagrams/10_webhook_scheduler_cas_flow.mmd`*

```mermaid
sequenceDiagram
    autonumber
    participant Sch as 15-Minute Reconciler Scheduler
    participant DB as MySQL Database (orders, inventory, payments, outbox)
    participant Wh as Payment Webhook (payment.captured)

    Note over Sch,Wh: Concurrency Race: Minute 15:00.000
    par Scenario A: Scheduler Wins CAS
        Sch->>DB: UPDATE orders SET order_status='CANCELLED' WHERE id=101 AND order_status='PENDING_PAYMENT'
        DB-->>Sch: rowsAffected = 1 (Scheduler Won!)
        Sch->>DB: Restore Inventory in Sorted (type, id) Order
        DB-->>Sch: Stock Restored Successfully
        Note over Wh: Webhook arrives at 15:00.050
        Wh->>DB: SELECT order_status, payment_status FROM orders WHERE id=101
        DB-->>Wh: order_status='CANCELLED', payment_status='UNPAID'
        Note over Wh: Order is already CANCELLED! Do NOT resell stock!
        Wh->>DB: UPDATE payments SET payment_status='SUCCESS', gateway_tx_id='pay_xxx' WHERE order_id=101
        Wh->>DB: INSERT into payment_refund_tasks (status='PENDING', idempotency_key='REFUND_ORD_101_pay_xxx')
        DB-->>Wh: TX Committed! Return HTTP 200 OK to Razorpay
    and Scenario B: Webhook Wins CAS
        Wh->>DB: UPDATE orders SET order_status='PLACED', payment_status='PAID' WHERE id=101 AND order_status='PENDING_PAYMENT'
        DB-->>Wh: rowsAffected = 1 (Webhook Won!)
        Wh->>DB: UPDATE payments SET payment_status='SUCCESS'
        DB-->>Wh: TX Committed! Return HTTP 200 OK to Razorpay
        Note over Sch: Scheduler tries to cancel at 15:00.050
        Sch->>DB: UPDATE orders SET order_status='CANCELLED' WHERE id=101 AND order_status='PENDING_PAYMENT'
        DB-->>Sch: rowsAffected = 0 (Order is already PLACED/PAID!)
        Note over Sch: CAS Failed! Scheduler skips order. Zero stock restored.
    end
```

---

## 11. Paid Order Cancellation & Durable Refund Outbox Lifecycle
*File: `diagrams/11_paid_order_cancellation_refund_lifecycle.mmd`*

```mermaid
flowchart TD
    subgraph Trigger [Cancellation Request Ingress]
        C1[Client / Admin / Scheduler: POST /api/orders/{id}/cancel] --> C2{Initiated By Who?}
        C2 -->|Customer| C3["Validate Status IN ('PENDING_PAYMENT', 'PLACED')<br/>AND order.customerId == principal.id"]
        C2 -->|Admin| C4["Validate Status IN ('PENDING_PAYMENT', 'PLACED', 'CONFIRMED', 'PROCESSING')"]
        C2 -->|Scheduler| C5["Validate Status == 'PENDING_PAYMENT' AND age > 15m"]
    end

    subgraph Atomic_CAS [Atomic State Transition & Lock Order]
        C3 & C4 & C5 --> S1["Atomic CAS Update:<br/>UPDATE orders SET order_status='CANCELLED', updated_at=NOW()<br/>WHERE order_id=:id AND order_status IN (:allowedStatuses)"]
        S1 -->|rowsAffected == 0| S2[Reject: Order already transitioned / cancelled]
        S1 -->|rowsAffected == 1| S3{Is Warehouse Allocated / Physically Shipped?}
    end

    subgraph Inventory_Evaluation [Physical vs Virtual Stock Check]
        S3 -->|Yes (e.g. Courier in transit)| I1[Do NOT restore to active stock! Move to Quarantine / Return Inspection]
        S3 -->|No (Virtual Allocation / Pending / Placed)| I2["Sort Order Items by (type, id) ASC<br/>Restore Stock Atomically"]
    end

    subgraph Financial_Reconciliation [Paid Order Refund Outbox Enrollment]
        I2 --> P1{Was Order Paid? (payment_status == 'PAID')}
        P1 -->|No (COD / Unpaid Online)| P2[No Refund Needed. Order CANCELLED.]
        P1 -->|Yes (Prepaid Online / Razorpay)| P3["Find exact captured Payment record (gateway_tx_id)"]
        P3 --> P4["Insert into payment_refund_tasks:<br/>status='PENDING'<br/>idempotency_key='REFUND_ORD_{orderId}_{paymentId}'<br/>amount=order.totalAmount<br/>retry_count=0"]
        P4 --> P5["Update orders SET payment_status='REFUND_PENDING'"]
    end

    subgraph Outbox_Execution [Durable Refund Worker]
        P4 --> W1[PaymentRefundWorker Background Poller]
        W1 --> W2[Call Razorpay Refund API with Idempotency Key]
        W2 -->|HTTP 200| W3["Task SUCCESS -> payment_status = 'REFUNDED'"]
        W2 -->|Error| W4[Retry with exponential backoff -> Max retries -> MANUAL_REVIEW]
    end
```

---

## 12. Safe Cart Data Reconciliation & Orphan Quarantine
*File: `diagrams/12_safe_cart_data_reconciliation_flow.mmd`*

```mermaid
flowchart TD
    subgraph RawData [1. Unmigrated Cart Items with Duplicates & Orphans]
        R1["Group A: Duplicate simple product rows for Customer #10, Product #5"]
        R2["Group B: Duplicate variant rows for Customer #25, Product #2, Variant #12"]
        R3["Group C: Orphan variant row: Customer #14, Product #8, Variant #999 (Deleted Variant)"]
    end

    subgraph OrphanIsolation [2. Safe Orphan Variant Quarantine]
        R3 --> Q1["SELECT from cart_items WHERE variant_id NOT IN (SELECT variant_id FROM product_variants)"]
        Q1 --> Q2["INSERT INTO cart_items_quarantine (cart_item_id, customer_id, product_id, variant_id, reason, quarantined_at)"]
        Q2 --> Q3["DELETE orphan rows from cart_items<br/>(Prevents dangerous accidental substitution with base product)"]
    end

    subgraph DataPreservingAggregation [3. Safe Deduplication & Quantity Aggregation]
        R1 & R2 --> D1["Identify duplicate groups by (customer_id, product_id, COALESCE(variant_id, 0))"]
        D1 --> D2["Designate Keeper Row: MIN(cart_item_id)"]
        D2 --> D3["Calculate Aggregates:<br/>- new_quantity = LEAST(100, SUM(quantity))<br/>- preserved_added_at = MIN(added_at)<br/>- reconciled_price = Latest valid product/variant price"]
        D3 --> D4["UPDATE keeper cart_item SET quantity = new_quantity, added_at = preserved_added_at, price = reconciled_price"]
        D4 --> D5["DELETE secondary duplicate rows (cart_item_id != keeper_id)"]
    end

    subgraph SafeSchemaTransition [4. Safe Index & Constraint Application]
        D5 & Q3 --> S1["ADD COLUMN variant_key GENERATED ALWAYS AS (COALESCE(variant_id, 0)) STORED"]
        S1 --> S2["ADD CONSTRAINT uq_cart_customer_product_variant UNIQUE (customer_id, product_id, variant_key)"]
        S2 --> S3["ADD CONSTRAINT fk_cart_variant FOREIGN KEY (variant_id) REFERENCES product_variants(variant_id) ON DELETE CASCADE"]
    end
```

---

## 13. Decoupled Deadlock-Free Outbox Lock Architecture
*File: `diagrams/13_decoupled_deadlock_free_outbox_locks.mmd`*

```mermaid
flowchart TD
    subgraph LockInversionElimination [Decoupled Two-Phase Outbox Pattern: Zero Lock Inversion]
        direction TB

        subgraph WorkerPhase1 [Phase 1: Lease Claim Transaction (Short TX)]
            W1["1. UPDATE payment_refund_tasks<br/>SET status = 'PROCESSING', lease_expires_at = NOW() + 2m<br/>WHERE task_id = :id AND (status IN ('PENDING', 'RETRY') OR lease_expired)<br/>LIMIT 10"]
            W2["2. Commit TX 1: Task leased in memory. ZERO DB row locks held!"]
            W1 --> W2
        end

        subgraph WorkerExternalCall [Zero DB Locks Held During Network I/O]
            E1["Call Razorpay Refund API (POST /v1/payments/{id}/refund)<br/>Pass X-Payout-Idempotency Header with idempotency_key"]
            E2{"Gateway Response"}
            E1 --> E2
        end

        subgraph WorkerPhase2 [Phase 2: Completion Transaction (Canonical Lock Order)]
            C0["Begin TX 2 adhering strictly to Global Hierarchy:"]
            C1["1. Lock & Update orders (Level 2: order_id = :orderId)"]
            C2["2. Lock & Update payments (Level 6: payment_id = :paymentId)"]
            C3["3. Lock & Update payment_refund_tasks (Level 7: task_id = :taskId)"]
            C4["Commit TX 2"]
            C0 --> C1 --> C2 --> C3 --> C4
        end

        subgraph CancellationWorkflow [Cancellation Workflow: Identical Lock Order]
            X1["1. Lock & Update orders (Level 2: order_id = :orderId)"]
            X2["2. Lock & Update payments (Level 6: payment_id = :paymentId)"]
            X3["3. Insert into payment_refund_tasks (Level 7)"]
            X1 --> X2 --> X3
        end

        W2 --> E1
        E2 -->|Success / Response Received| C0
    end

    subgraph MathematicalGuarantee [Deadlock Immunity Proof]
        G["Both Cancellation and Worker Phase 2 acquire locks in the EXACT SAME direction:<br/>ORDERS (L2) → PAYMENTS (L6) → REFUND_TASKS (L7).<br/>Because Phase 1 releases immediately before network I/O, no circular wait can ever form."]
    end
```

---

## 14. Warehouse-Aware Cancellation Lifecycle
*File: `diagrams/14_warehouse_aware_cancellation_flow.mmd`*

```mermaid
stateDiagram-v2
    [*] --> PROCESSING: Warehouse Fulfillment Starts (Items picked/packed)

    PROCESSING --> CANCEL_REQUESTED: Customer / Admin requests cancellation
    
    state CANCEL_REQUESTED {
        [*] --> PhysicalCheck: Alert Warehouse Supervisor
        PhysicalCheck --> ParcelIntercepted: Goods intercepted on packing bench
        PhysicalCheck --> ParcelLoadedOnTruck: Goods already on courier vehicle
    }

    ParcelIntercepted --> CANCELLED: Supervisor confirms un-pick (Stock safely returned to shelf)
    ParcelLoadedOnTruck --> SHIPPED: Cancellation Rejected (Physical goods already left facility)

    state CANCELLED {
        [*] --> RestoreVirtualStock: Sort order items by (type, id) & increment catalog stock
        RestoreVirtualStock --> EnrollRefundOutbox: If prepaid, insert into payment_refund_tasks
    }

    state SHIPPED {
        [*] --> InTransit: Customer notified parcel dispatched
        InTransit --> PostDeliveryReturn: Customer must initiate Return workflow after delivery
    }
```

---

## 15. Canonical Global Resource Lock Order & Contradiction Resolution
*File: `diagrams/15_canonical_global_lock_hierarchy.mmd`*

```mermaid
flowchart TD
    subgraph CanonicalHierarchy [Canonical Global Database Resource Lock Order]
        direction TB
        L1["Level 1: checkout_idempotency_keys (customer_id, idempotency_key)"]
        L2["Level 2: orders (order_id ASC)"]
        L3["Level 3: order_items (order_item_id ASC)"]
        L4["Level 4: Inventory (products & product_variants sorted by type ASC, id ASC)"]
        L5["Level 5: cart_items (customer_id, cart_item_id ASC)"]
        L6["Level 6: payments (payment_id ASC)"]
        L7["Level 7: payment_refund_tasks (task_id ASC)"]
        L8["Level 8: payment_webhook_events (event_id)"]

        L1 --> L2 --> L3 --> L4 --> L5 --> L6 --> L7 --> L8
    end

    subgraph OperationCheckout [1. Checkout / Buy Now: Strict L1 -> L2 -> L3 -> L4 -> L5]
        O1["1. Pre-TX: Insert/Claim Idempotency Key (L1)"]
        O2["2. Main TX: Insert Order in PENDING_PAYMENT (L2)"]
        O3["3. Main TX: Insert Order Items with variant_id (L3)"]
        O4["4. Main TX: Lock & Deduct Inventory sorted by (type ASC, id ASC) (L4)"]
        O5["5. Main TX: Delete Cart Items (L5)"]
        O6["6. Main TX: Complete Idempotency Key (L1)"]
        O1 --> O2 --> O3 --> O4 --> O5 --> O6
    end

    subgraph OperationCancel [2. Cancellation / Scheduler: Strict L2 -> L4 -> L6 -> L7]
        C1["1. Atomic CAS UPDATE orders SET CANCELLED (L2)"]
        C2["2. If rowsAffected == 1: Lock & Restore Inventory sorted by (type ASC, id ASC) (L4)"]
        C3["3. Update payments to REFUND_PENDING (L6)"]
        C4["4. Insert payment_refund_tasks (L7)"]
        C1 --> C2 --> C3 --> C4
    end

    subgraph OperationWebhook [3. Webhook: Autonomous Dedup (L8) -> Business TX (L2 -> L6 -> L7)]
        W1["1. Autonomous Event Claim TX: INSERT payment_webhook_events (L8)"]
        W2["2. Business TX: Atomic CAS UPDATE orders (L2)"]
        W3["3. Business TX: Lock & Update/Insert payments (L6)"]
        W4["4. Business TX: If late payment, Insert payment_refund_tasks (L7)"]
        W1 --> W2 --> W3 --> W4
    end

    subgraph OperationWorker [4. Refund Worker: Autonomous Lease (L7) -> Gateway -> Canonical Update (L2 -> L6 -> L7)]
        R1["1. Autonomous Lease TX: UPDATE payment_refund_tasks SET status='PROCESSING' (L7)"]
        R2["2. External Network Call: Razorpay POST /v1/payments/{id}/refund (Zero DB Locks)"]
        R3["3. Completion TX: Lock & Update orders (L2)"]
        R4["4. Completion TX: Lock & Update payments (L6)"]
        R5["5. Completion TX: Lock & Update payment_refund_tasks (L7)"]
        R1 --> R2 --> R3 --> R4 --> R5
    end
```

---

## 16. Complete Idempotency Crash-Recovery Matrix
*File: `diagrams/16_complete_idempotency_crash_recovery_matrix.mmd`*

```mermaid
flowchart TD
    subgraph RequestIngress [Incoming Checkout Request with Idempotency-Key]
        A[POST /api/cart/checkout] --> B["Calculate SHA-256 Request Hash<br/>(customerId + items + addressId + totalAmount)"]
        B --> C["Autonomous Pre-TX: INSERT INTO checkout_idempotency_keys<br/>(customer_id, key, hash, status='PROCESSING')"]
    end

    subgraph BranchingLogic [Idempotency Key Inspection]
        C -->|Insert Success| D[Claim Acquired: Execute Main Checkout TX]
        C -->|Duplicate Key Exception| E["SELECT status, request_hash, order_id, response_body, created_at<br/>FROM checkout_idempotency_keys WHERE customer_id=:cid AND key=:key"]
    end

    subgraph Evaluation [Duplicate Key Scenarios]
        E --> F{Request Hash Matches?}
        F -->|No: Different Payload| G[Reject: HTTP 422 Unprocessable Entity]
        F -->|Yes: Same Payload| H{Current Status?}
        
        H -->|COMPLETED| I[Return Cached response_body HTTP 200]
        H -->|PROCESSING| J{Age of Record?}
        
        J -->|< 30 Seconds (Active)| K[Reject: HTTP 409 Conflict Retry-After: 5]
        J -->|>= 30 Seconds (Suspected Crash)| L["Crash Recovery Check:<br/>SELECT * FROM orders WHERE customer_id=:cid AND idempotency_key=:key"]
    end

    subgraph RecoveryScenarios [Crash Recovery Resolution]
        L -->|Order Found in DB| M["Order was committed!<br/>1. Synthesize OrderResponse<br/>2. UPDATE checkout_idempotency_keys SET status='COMPLETED', order_id=order.id<br/>3. Return HTTP 200 OK"]
        L -->|Order NOT Found in DB| N["Main TX rolled back or crashed before order INSERT!<br/>1. DELETE / Reset stale record in checkout_idempotency_keys<br/>2. Allow current request to proceed to Main Checkout TX"]
    end

    D --> O["Main Checkout TX: Order & Inventory Reserved<br/>Correlate orders.idempotency_key = :key"]
    N --> O
    O --> P["Commit Main TX & Update Key status='COMPLETED'"]
    P --> Q[Return HTTP 201 Created]
```

---

## Direct Interactive Viewer

You can also view these diagrams in an interactive web browser dashboard at [diagrams/index.html](file:///d:/current%20using%20file/Mine/Projects/entitykart-monolith/diagrams/index.html).
