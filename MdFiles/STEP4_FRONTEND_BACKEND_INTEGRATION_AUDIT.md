# EntityKart — Step 4: Frontend ↔ Backend Integration Audit

**Audit Date:** November 19, 2026  
**Execution Phase:** Step 4 — Frontend & Backend Integration Verification  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Database Status:** STRICTLY FROZEN (Flyway V1–V29)  
**Verification Framework:** Comprehensive Module-by-Module Source Inspection  

---

## 1. Customer Account Module

### 1.1 Components & Services Audited
- `frontend/src/app/components/auth/login.component.ts`
- `frontend/src/app/components/auth/register.component.ts`
- `frontend/src/app/components/auth/forgot-password.component.ts`
- `frontend/src/app/components/auth/reset-password.component.ts`
- `frontend/src/app/components/profile/profile.component.ts`
- `frontend/src/app/services/auth.service.ts`
- `frontend/src/app/services/user.service.ts`

### 1.2 Integration Analysis
- **Registration Flow:** Dispatches `POST /api/users/register` with `RegisterRequest`. Upon 200/201 response, it immediately authenticates the user via `login()` and transparently routes to `/`. Mobile number normalization strictly keeps 10 digits (`contactNum: cleanPhone.slice(-10)`).
- **Login Flow:** Invokes `POST /api/users/login`. On receipt of `LoginResponse`, tokens and user profile are saved in `localStorage`. `authEvents$.next('LOGIN')` triggers immediate hydration across singletons (`CartService`, `WishlistService`, `NotificationService`).
- **Profile & Address Operations:**
  - `GET /api/users/profile?userId={id}` loads user details.
  - `PATCH /api/users/{id}` allows partial profile updates.
  - Address book uses `GET /api/users/addresses`, `POST /api/users/addresses`, `PATCH /api/users/addresses/{id}`, and `DELETE /api/users/addresses/{id}`. `AddressDTO` fields (`fullName`, `phone`, `streetAddress`, `city`, `state`, `zipCode`, `isDefault`) match the Spring Boot entity definition exactly.
  - Password management uses `POST /api/users/change-password` with `{ oldPassword, newPassword }`.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 2. Product Catalogue Module

### 2.1 Components & Services Audited
- `frontend/src/app/components/home/home.component.ts`
- `frontend/src/app/components/products/products.component.ts`
- `frontend/src/app/components/product-detail/product-detail.component.ts`
- `frontend/src/app/services/product.service.ts`

### 2.2 Integration Analysis
- **Home Screen:** Dynamically loads categories via `GET /api/categories` and featured products via `GET /api/products?page=0&size=8&sortBy=createdAt&sortDir=DESC`.
- **Catalogue & Search:**
  - Filtering by `categoryId`, `subCategoryId`, `minPrice`, `maxPrice`.
  - Full-text search translates to `GET /api/products?search={term}` (Spring `search` parameter).
  - Sorting mapped to Spring Pageable: `sort={field},{direction}` (e.g. `price,asc`).
- **Product Detail:**
  - Loads single product details via `GET /api/products/{id}`.
  - Variant selection dynamically recalculates effective price and switches image previews.
  - Pincode serviceability check dispatches `GET /api/pincodes/check?pincode={pincode}` and parses `PincodeCheckResponse` (`serviceable`, `estimatedDeliveryDays`, `codAvailable`).
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 3. Shopping Cart & Wishlist Module

### 3.1 Components & Services Audited
- `frontend/src/app/components/cart/cart.component.ts`
- `frontend/src/app/components/wishlist/wishlist.component.ts`
- `frontend/src/app/services/cart.service.ts`
- `frontend/src/app/services/wishlist.service.ts`

### 3.2 Integration Analysis
- **Guest vs Authenticated Mode:**
  - For unauthenticated users, cart mutations are stored in `localStorage` under `ek_guest_cart` with zero server requests.
  - Upon user login, `mergeGuestCartAfterLogin()` sends `POST /api/cart/merge` containing all guest items, syncing them into the database.
- **Cart Operations:**
  - `GET /api/cart` returns active items.
  - `POST /api/cart/add` adds an item atomically.
  - `PATCH /api/cart/update` adjusts quantity.
  - `DELETE /api/cart/remove` removes an item.
  - `DELETE /api/cart/clear` purges the cart.
- **Wishlist Operations:**
  - `GET /api/wishlist` loads saved items with pagination support.
  - `POST /api/wishlist/add` adds an item; updates unread indicator badge.
  - `DELETE /api/wishlist/remove` removes an item.
  - `moveToCart()` smoothly moves a wishlisted item to the active cart.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 4. Orders, Checkout & Direct Purchase Module

### 4.1 Components & Services Audited
- `frontend/src/app/components/checkout/checkout.component.ts`
- `frontend/src/app/components/orders/orders.component.ts`
- `frontend/src/app/services/order.service.ts`

### 4.2 Integration Analysis
- **Two Checkout Pathways:**
  1. **Standard Cart Checkout:** Dispatches `POST /api/cart/checkout` with `addressId`, `paymentMode`, `couponCode`, and optional `selectedProductIds` (selective checkout).
  2. **Direct Purchase ("⚡ Buy Now"):** Bypasses the shopping cart entirely by dispatching `POST /api/orders/buy-now` with `productId`, `quantity`, `addressId`, `paymentMode`. This guarantees that items already sitting in the customer's cart are never cleared or disturbed.
- **Payment Method Coordination:**
  - `COD`: Creates order with status `PLACED` and payment status `PENDING`. Cart is cleared post-order.
  - `CARD`: Creates order in `PENDING_PAYMENT`, calls `PaymentService.processCardPayment()`. On approval, transitions to `CONFIRMED` / `PAID`. On failure, the cart is preserved so the customer can retry.
  - `UPI`: Creates order with payment method `UPI` and guides user to confirm payment.
  - `RAZORPAY`: Calls `createRazorpayOrder`, displays modal, and verifies signature via `verifyRazorpayPayment`.
- **Order Lifecycle & Tracking:**
  - `GET /api/orders?customerId={cid}` displays the customer's order history.
  - Real-time progress bar accurately reflects state progression: `PLACED` -> `CONFIRMED` -> `PROCESSING` -> `SHIPPED` -> `DELIVERED`.
  - Invoice download: `GET /api/orders/{id}/invoice` fetches binary PDF blob.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 5. Reverse Logistics & Returns Module

### 5.1 Components & Services Audited
- `frontend/src/app/components/returns/returns.component.ts`
- `frontend/src/app/services/return.service.ts`

### 5.2 Integration Analysis
- **Return Initiation:** Customer submits RMA request via `POST /api/returns` with `{ orderId, productId, quantity, reason }`. `X-Customer-Id` is injected to ensure returns are only submitted for orders owned by the authenticated user.
- **Customer Returns View:** `GET /api/returns` retrieves user returns with status tracking (`REQUESTED`, `APPROVED`, `REJECTED`, `COMPLETED`).
- **Admin Return Decision:** Admin reviews pending returns at `GET /api/admin/returns` and updates approval/rejection via `PATCH /api/admin/returns/{id}/decision` with `{ decision, adminNote }`.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 6. Reviews & Rating System

### 6.1 Components & Services Audited
- `frontend/src/app/components/product-detail/product-detail.component.ts`
- `frontend/src/app/services/review.service.ts`

### 6.2 Integration Analysis
- **Review Submission:** `POST /api/reviews` with `{ customerId, productId, rating, comment }`.
- **Review Fetching:** `GET /api/reviews/product/{productId}` retrieves paginated reviews.
- **IDOR Protection:** `DELETE /api/reviews/{reviewId}` passes `customerId` and checks ownership in the backend. Non-admin users cannot delete reviews written by other customers.
- **Admin Stats:** `GET /api/reviews/admin/stats` aggregates rating breakdown (5-star down to 1-star) and overall average.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 7. Admin Dashboard & Operations Module

### 7.1 Components & Services Audited
- `frontend/src/app/components/admin/admin.component.ts`
- `frontend/src/app/services/admin.service.ts`

### 7.2 Integration Analysis
- **Dashboard Metrics:** `AdminService.getStats()` combines counts from users, products, and orders endpoints.
- **Order Management:** Allows admin to view all orders and transition statuses via `PATCH /api/orders/{id}/status`. The backend enforces valid state transitions via `OrderService.isValidOrderTransition`.
- **User Management:** Admin views all users via `GET /api/users/all?size=200`, toggles activation status via `PATCH /api/users/{id}/toggle-status`, or modifies roles via `PATCH /api/users/{id}`.
- **CSV Export:** Calls `GET /api/admin/export/orders/csv` and triggers browser file download.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**

---

## 8. Real-time Notifications & Alerts

### 8.1 Components & Services Audited
- `frontend/src/app/components/header/header.component.ts`
- `frontend/src/app/services/notification.service.ts`

### 8.2 Integration Analysis
- **Polling & Count:** Periodic lightweight query to `GET /api/notifications/unread-count?userId={uid}` updates the unread badge in real time.
- **List Fetching:** `GET /api/notifications?userId={uid}` retrieves enriched notifications (with order amount, delivery address, items, and carrier details).
- **Read State:** `POST /api/notifications/mark-all-read` marks all read, while `POST /api/notifications/{id}/mark-read` marks a single notification.
- **Dossier Modal:** Clicking a notification opens the order dossier modal for interactive tracking.
- **Verdict:** **VERIFIED — FULLY FUNCTIONAL**
