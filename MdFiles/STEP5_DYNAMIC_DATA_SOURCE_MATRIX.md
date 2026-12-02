# ENTITYKART — STEP 5: DYNAMIC DATA SOURCE MATRIX

**Execution Phase:** Step 5 — Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  

---

## 1. Overview

This matrix documents the complete data flow for every UI component across the EntityKart Angular application. It maps UI view models directly to their authoritative Spring Boot REST backend endpoints, caching strategies, and state triggers.

---

## 2. Complete Component-to-Backend Data Source Matrix

| Component | UI Section / Field | Data Type | Backend REST Endpoint | HTTP Method | State Management & Cache | Mutation / Refresh Trigger |
|-----------|--------------------|-----------|-----------------------|-------------|--------------------------|----------------------------|
| `products` | Product Grid, Facets, Cards | `Product[]`, `Page` | `/api/products` | GET | Angular Component state | Search input, Category filter, Price range, Pagination |
| `products` | Total Product Count | `number` | `/api/products` | GET | Extracted from `Page.totalElements` | Query param changes |
| `product-detail` | Product Details, Gallery, Stock | `ProductDetailDTO` | `/api/products/{id}` | GET | Angular Component state | Route param `:id` change |
| `product-detail` | Product Reviews & Rating | `Review[]`, `ReviewStatsDTO` | `/api/reviews/product/{id}` | GET | Component reactive signal | Initial load, New review submission |
| `product-detail` | Customer Review Post | `ReviewDTO` | `/api/reviews` | POST | Component state | Form submit (`submitReview()`) |
| `home` | Curated Categories | `CategoryDTO[]` | `/api/categories` | GET | Component state | Initial component init |
| `home` | Featured Products Grid | `Product[]` | `/api/products?page=0&size=8` | GET | Component state | Initial component init |
| `home` | Hero Banners | `Slide[]` | Frontend UI presentation metadata | Static UI | Static array in `home.component.ts` | Static carousel interval |
| `cart` | Cart Items, Subtotal, Qty | `CartDTO`, `CartItemDTO[]` | `/api/cart` (Auth) / LocalStorage (Guest) | GET | Signal `cart()` in `cart.service.ts` | Add to cart, update qty, remove, merge |
| `cart` | Item Quantity Update | `CartDTO` | `/api/cart/items/{id}` | PATCH | Server response updates `cart()` signal | Qty plus/minus buttons |
| `cart` | Remove Cart Item | `void` | `/api/cart/items/{id}` | DELETE | Immediate server sync | Remove button click |
| `checkout` | Saved Addresses List | `AddressDTO[]` | `/api/addresses` | GET | Component `addresses` array | Initial load, New address created |
| `checkout` | Create Delivery Address | `AddressDTO` | `/api/addresses` | POST | Appends to address array & sets default | Form submit in checkout modal |
| `checkout` | Create Order (COD/Direct) | `OrderResponseDTO` | `/api/orders` | POST | Server response with Order ID & status | "Place Order" button click |
| `checkout` | Initiate Razorpay Payment | `RazorpayOrderDTO` | `/api/payments/razorpay/order` | POST | Gateway SDK order reference | "Pay via Razorpay" button click |
| `checkout` | Verify Razorpay Payment | `PaymentStatusDTO` | `/api/payments/razorpay/verify` | POST | Server cryptographic HMAC verification | Razorpay SDK `handler` callback |
| `orders` | Customer Order History | `OrderDTO[]` | `/api/orders` | GET | Component `orders` array | Initial load, Search input, Filter |
| `orders` | GST Tax Invoice PDF | Binary / Stream | `/api/orders/{id}/invoice` | GET | Direct browser stream download | "Download Invoice" click |
| `orders` | Cancel Order | `OrderDTO` | `/api/orders/{id}/cancel` | POST | State update in list | "Cancel Order" click |
| `orders` | Submit Return Request | `ReturnDTO` | `/api/returns` | POST | Return submitted toast & status sync | "Request Return" submit |
| `wishlist` | Saved Products List | `WishlistItem[]` | `/api/wishlist` | GET | Signal `wishlist()` in `wishlist.service.ts` | Initial load, add, remove |
| `wishlist` | Add / Toggle Item | `WishlistItem` | `/api/wishlist` | POST | Signal updated, badge incremented | Heart button click |
| `wishlist` | Remove Saved Item | `void` | `/api/wishlist/{productId}` | DELETE | Signal filtered, badge decremented | Remove button click |
| `header` | Cart Item Badge Count | `number` | Computed from `cartService.itemCount()` | Client Signal | Signal updated reactively | Any cart mutation or merge |
| `header` | Wishlist Badge Count | `number` | Computed from `wishlistService.wishlistCount()` | Client Signal | Signal updated reactively | Any wishlist mutation |
| `header` | Live Notifications Feed | `NotificationDTO[]` | `/api/notifications` | GET | Signal `notifications()` | Background interval polling (30s) |
| `header` | Unread Notification Count | `number` | `/api/notifications/unread-count` | GET | Signal `unreadCount()` | Background interval polling (30s) |
| `profile` | User Account Details | `UserDTO` | `/api/users/profile` | GET | LocalStorage + Signal `currentUser()` | Initial load, Profile update |
| `profile` | Update Profile Info | `UserDTO` | `/api/users/profile` | PATCH | LocalStorage sync + Signal update | "Save Changes" form submit |
| `profile` | Saved Address Book | `AddressDTO[]` | `/api/addresses` | GET | Component `addresses` array | Initial load, Add, Edit, Delete |
| `admin` | Overall Metrics & KPIs | `AdminMetricsDTO` | `/api/admin/metrics` | GET | Component `stats` object | Admin tab switch, Manual refresh |
| `admin` | Order Management List | `OrderDTO[]` | `/api/admin/orders` | GET | Component `orders` array | Search, Filter, Status filter |
| `admin` | Update Order Status | `OrderDTO` | `/api/admin/orders/{id}/status` | PATCH | Immediate list refresh | Dropdown select change |
| `admin` | Inventory Stock Adjustment| `ProductDTO` | `/api/admin/products/{id}/stock`| PATCH | Immediate product list update | Stock adjustment form submit |
| `admin` | Category CRUD | `CategoryDTO` | `/api/admin/categories` | POST/PATCH/DELETE | Component `categories` list | Admin Category drawer actions |

---

## 3. Data Integrity & Concurrency Architecture

1. **Atomic Inventory Operations**: All quantity validations and inventory decrements execute exclusively inside database transactions in the Spring Boot backend (`ProductRepository` / `OrderItemRepository`). The frontend never mutates or overrides stock counts directly.
2. **Server-Authoritative Pricing**: Discount computations, GST tax rates, coupon discounts, and order subtotals are validated and calculated by `OrderService` on the backend. The frontend displays prices strictly as reported by the API.
3. **Optimistic UI with Synchronous Rollback**: Cart counter badges update reactively via Angular Signals; if the backend network request fails, error handlers revert the signal state and display a user-friendly error toast.
4. **Idempotent Order & Payment Creation**: Razorpay order tokens and payment verification signatures are verified against backend secret keys using server-side HMAC-SHA256, eliminating any possibility of client-side payment tampering.
