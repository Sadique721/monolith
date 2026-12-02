# ENTITYKART — STEP 5: FALLBACK AUDIT

**Execution Phase:** Step 5 — Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  

---

## 1. Overview & Fallback Safety Principles

Fallbacks in modern e-commerce applications must satisfy two mandatory engineering rules:
1. **No Silent Data Fabrication**: A network failure or missing record must NEVER result in synthetic mock records (e.g., fake products or fabricated orders) being displayed to the customer as if they were real.
2. **Graceful Degraded State without Deception**: When background polling fails (e.g. notifications badge or guest cart sync), returning an empty set (`[]` or `{ count: 0 }`) or a neutral vector placeholder (`/images/placeholder-product.svg`) is safe and standard, provided that critical user operations (checkout, payment, profile updates) surface actionable error toasts to the user.

---

## 2. Comprehensive Fallback Inspection

### A. RxJS `catchError` Handlers in Services

Every `catchError` block in Angular services was inspected for silent concealment or synthetic data injection:

| Service File | Line | Observable Pipeline | Fallback Returned | Safety Evaluation |
|--------------|------|---------------------|-------------------|-------------------|
| `cart.service.ts` | 144 | `mergeGuestCart()` | `of(undefined)` | **SAFE / DEGRADED**: If guest cart merge fails (e.g. item no longer in stock), the application proceeds with the authenticated user's existing DB cart rather than hard-crashing during login. |
| `cart.service.ts` | 164 | `clearCart()` | `of(undefined)` | **SAFE**: If cart clear API fails on logout, local state is cleaned up anyway. |
| `notification.service.ts` | 130 | `loadNotifications()` | `of([])` | **SAFE / DEGRADED**: If notification background poll fails due to temporary network outage, it returns an empty array to avoid breaking the header dropdown. No fabricated notifications are returned. |
| `notification.service.ts` | 140 | `loadUnreadCount()` | `of({ count: 0 })` | **SAFE / DEGRADED**: Prevents header badge from displaying broken `NaN` or unhandled error state on polling failure. |
| `notification.service.ts` | 162 | `markAsRead()` | `of(null)` | **SAFE**: Non-blocking optimistic update. |
| `notification.service.ts` | 178 | `markAllAsRead()` | `of(null)` | **SAFE**: Non-blocking optimistic update. |
| `jwt.interceptor.ts` | 38 | HTTP 401 retry | `throwError(() => error)` | **SAFE**: 401 interceptor attempts refresh token rotation once; if refresh fails, it cleans up session and re-throws the error to route the user to `/login`. |

**Verdict:** Zero services return mock data or fabricated business models in `catchError`. All critical transactional services (`order.service.ts`, `payment.service.ts`, `user.service.ts`, `product.service.ts`) propagate HTTP errors to component subscribers for visible toast error handling.

---

### B. Broken Image Fallbacks & Static Asset Auditing

| Component / Template | Original Broken Fallback | Root Cause / Risk | Remediation Implemented | Status |
|----------------------|--------------------------|-------------------|-------------------------|--------|
| `header.component.html:463` | `'https://res.cloudinary.com/.../entitykart_product_aurora_headphones.jpg'` | Hardcoded headphone picture showed for any ordered item with missing image | Replaced with neutral local vector `/images/placeholder-product.svg` | **REMEDIATED** |
| `home.component.html:76` | `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"` | Giant promotional hero banner (1920x600) displayed in place of square product thumbnail | Replaced with clean vector `/images/placeholder-product.svg` | **REMEDIATED** |
| `products.component.html:81` | `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"` | Hero banner displayed on product card failure | Replaced with clean vector `/images/placeholder-product.svg` | **REMEDIATED** |
| `product-detail.component.html:22` | `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"` | Hero banner displayed in main PDP gallery | Replaced with clean vector `/images/placeholder-product.svg` | **REMEDIATED** |
| `product-detail.component.html:200` | `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"` | Hero banner displayed in "Buy Now" modal preview | Replaced with clean vector `/images/placeholder-product.svg` | **REMEDIATED** |
| `wishlist.service.ts:66-67` | `'assets/placeholder.jpg'` | Image file did not exist on disk, producing 404 network errors | Replaced with verified `/images/placeholder-product.svg` | **REMEDIATED** |

---

### C. Client Storage (LocalStorage) Fallbacks

The application uses `localStorage` exclusively for essential client-side state:

| Storage Key | Fallback on Null | Purpose | Assessment |
|-------------|------------------|---------|------------|
| `token` | `null` | Active JWT access token | Legitimate security token |
| `refreshToken` | `null` | Refresh token for rotation | Legitimate security token |
| `user` | `null` | Cached user profile DTO | Legitimate session cache |
| `ek_guest_cart` | `[]` | Temporary cart for unauthenticated guests | Standard e-commerce practice, merged upon login |
| `wishlist_count` | `'0'` | Header badge counter | UI optimization |
| `wishlist_seen_count` | `'0'` | Unread badge indicator | UI optimization |
| `ek_user_avatar_frame_*` | `null` | User-selected cosmetic avatar frame | Safe UI cosmetic customization |

---

## 3. Summary of Verification

1. **No Fabricated Business Data**: No component or service returns fake mock objects when backend APIs fail.
2. **Neutral Vector Placeholders**: All image error fallbacks now point to `/images/placeholder-product.svg`, guaranteeing high-resolution, lightweight, and professional visual rendering across all devices.
3. **Transparent Error Feedback**: Critical operations (Checkout, Payment, Profile, Reviews, Admin actions) clearly present error messages received from the backend API via toast alerts.
