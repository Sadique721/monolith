# ENTITYKART — STEP 5: FRONTEND SOURCE INVENTORY

**Execution Phase:** Step 5 — Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Database Status:** STRICTLY FROZEN  
**Audit Scope:** 100% Frontend Source Files (`frontend/src/`)  

---

## 1. Executive Summary

A comprehensive, automated source catalog was performed across the modernized Angular 21 frontend application (`frontend/src/`). Every file was inspected, classified by architectural role, and measured for size, lines of code, and dependencies.

- **Total Frontend Files Cataloged:** 70 source files
- **Total Components:** 16 TypeScript components (`src/app/components/`)
- **Total Templates:** 10 HTML view templates
- **Total Stylesheets:** 11 CSS stylesheets (including global `styles.css`)
- **Total Angular Services:** 11 Injectable services (`src/app/services/`)
- **Total Guards:** 1 Route guard (`src/app/guards/auth.guard.ts`)
- **Total Interceptors:** 1 Functional HTTP Interceptor (`src/app/interceptors/jwt.interceptor.ts`)
- **Total DTO Models / Interfaces:** 5 Model definition files (`src/app/models/`)
- **Total Utilities:** 1 Utility file (`src/app/utils/category-meta.util.ts`)
- **Total Environment Configs:** 2 Environment files (`src/environments/`)
- **Total Test Suites (Specs):** 7 Active Vitest/Jasmine spec files
- **Total Root / Config Files:** 4 Core runtime configuration files (`main.ts`, `app.config.ts`, `app.routes.ts`, `app.component.ts`)

---

## 2. Complete File-by-File Catalog

### A. Angular Components (`src/app/components/`)

| # | Component Directory | TypeScript File | Template File | Stylesheet File | Architectural Role |
|---|---------------------|-----------------|---------------|-----------------|--------------------|
| 1 | `admin/` | `admin.component.ts` (77 KB) | `admin.component.html` (124 KB) | `admin.component.css` (24 KB) | Store operations, catalog, orders, users, reviews management |
| 2 | `auth/` | `login.component.ts` (33 KB) | Inline Template & CSS | Inline | Customer & admin authentication, SVG captcha, OAuth |
| 3 | `auth/` | `register.component.ts` (14 KB) | Inline Template & CSS | Inline | New user account registration with validation |
| 4 | `auth/` | `forgot-password.component.ts` (10 KB) | Inline Template & CSS | Inline | Multi-channel OTP initiation (Email / SMS / WhatsApp) |
| 5 | `auth/` | `reset-password.component.ts` (9.5 KB) | Inline Template & CSS | Inline | Password reset completion with token/OTP verification |
| 6 | `cart/` | `cart.component.ts` (9.5 KB) | `cart.component.html` (7.6 KB) | `cart.component.css` (4.4 KB) | Shopping cart management, quantity adjusting, promo code |
| 7 | `checkout/` | `checkout.component.ts` (33 KB) | `checkout.component.html` (28 KB) | `checkout.component.css` (9.7 KB) | Multi-rail checkout, address selection, payment execution |
| 8 | `footer/` | `footer.component.ts` (5.2 KB) | Inline Template & CSS | Inline | Global enterprise footer, trust badges, navigation links |
| 9 | `header/` | `header.component.ts` (39 KB) | `header.component.html` (39 KB) | `header.component.css` (27 KB) | Global header, search, live notification center, order dossier |
| 10 | `home/` | `home.component.ts` (4.8 KB) | `home.component.html` (4.7 KB) | `home.component.css` (5.9 KB) | Landing page, promotional hero carousel, curated departments |
| 11 | `orders/` | `orders.component.ts` (14 KB) | `orders.component.html` (18 KB) | `orders.component.css` (10 KB) | Order history, tracking, invoice download, returns initiation |
| 12 | `product-detail/` | `product-detail.component.ts` (28 KB) | `product-detail.component.html` (26 KB) | `product-detail.component.css` (17 KB) | Full PDP, variant switcher, reviews submission, buy-now modal |
| 13 | `products/` | `products.component.ts` (8.5 KB) | `products.component.html` (4.6 KB) | `products.component.css` (4.2 KB) | Product catalog grid, search filtering, category facets, sorting |
| 14 | `profile/` | `profile.component.ts` (13 KB) | `profile.component.html` (14 KB) | `profile.component.css` (7.2 KB) | Customer account management, addresses, password security |
| 15 | `returns/` | `returns.component.ts` (10 KB) | Inline Template & CSS | Inline | Return/refund status tracking and escalation view |
| 16 | `wishlist/` | `wishlist.component.ts` (8.2 KB) | `wishlist.component.html` (5.5 KB) | `wishlist.component.css` (5.7 KB) | Saved items wishlist, move to cart, remove items |

---

### B. Angular Services (`src/app/services/`)

| # | Service File | Size | Role & Managed API Domain |
|---|--------------|------|---------------------------|
| 1 | `admin.service.ts` | 13.9 KB | Admin operations (catalog, orders, users, reviews, payments, metrics) |
| 2 | `auth.service.ts` | 6.5 KB | Authentication, JWT storage, refresh token rotation, user signal |
| 3 | `cart.service.ts` | 7.9 KB | Cart operations (guest local storage, database sync, merge endpoint) |
| 4 | `category.service.ts` | 1.8 KB | Category & Subcategory taxonomy retrieval |
| 5 | `notification.service.ts` | 7.7 KB | Live notification polling, unread counts, mark-as-read, clear |
| 6 | `order.service.ts` | 4.3 KB | Order creation, listing, tracking, invoice generation, cancellation |
| 7 | `payment.service.ts` | 4.6 KB | Razorpay order creation, payment verification, webhook triggers |
| 8 | `product.service.ts` | 3.2 KB | Product catalog retrieval, search queries, category filtering, PDP |
| 9 | `return.service.ts` | 3.3 KB | Customer return requests, item return status tracking |
| 10 | `review.service.ts` | 2.5 KB | Product reviews retrieval, customer review creation & deletion |
| 11 | `user.service.ts` | 3.5 KB | Customer profile, delivery address CRUD, default address selection |

---

### C. Infrastructure, Routing, Interceptors & Guards

| # | File Path | Size | Architectural Role |
|---|-----------|------|--------------------|
| 1 | `src/app/guards/auth.guard.ts` | 1.5 KB | Route access control for `/admin` (ROLE_ADMIN) and protected customer routes |
| 2 | `src/app/interceptors/jwt.interceptor.ts` | 2.4 KB | Bearer token injection, customer/admin headers, 401 refresh token retry |
| 3 | `src/app/app.routes.ts` | 2.2 KB | Client-side routing definitions for 16 primary routes |
| 4 | `src/app/app.config.ts` | 1.1 KB | Application providers (`provideRouter`, `provideHttpClient(withInterceptors)`) |
| 5 | `src/app/app.component.ts` | 1.2 KB | Root component holding `<app-header>`, `<router-outlet>`, `<app-footer>` |
| 6 | `src/main.ts` | 450 B | Application bootstrap file |
| 7 | `src/environments/environment.ts` | 280 B | Local development configuration (`apiUrl: '/api'`) |
| 8 | `src/environments/environment.prod.ts` | 310 B | Production configuration (`apiUrl: '/api'`) |
| 9 | `src/app/utils/category-meta.util.ts` | 8.8 KB | Visual styling map (gradients, icons, accents) for category departments |

---

### D. Automated Unit Test Suites (`src/app/**/*.spec.ts`)

| # | Spec File | Tests | Status |
|---|-----------|-------|--------|
| 1 | `src/app/guards/auth.guard.spec.ts` | 8 tests | 100% Passed |
| 2 | `src/app/interceptors/jwt.interceptor.spec.ts` | 4 tests | 100% Passed |
| 3 | `src/app/services/auth.service.spec.ts` | 3 tests | 100% Passed |
| 4 | `src/app/services/cart.service.spec.ts` | 7 tests | 100% Passed |
| 5 | `src/app/services/order.service.spec.ts` | 4 tests | 100% Passed |
| 6 | `src/app/services/product.service.spec.ts` | 4 tests | 100% Passed |
| 7 | `src/app/components/checkout/checkout.component.spec.ts` | 3 tests | 100% Passed |
| **Total** | **7 Spec Files** | **33 Tests** | **33 / 33 PASSED (100%)** |

---

## 3. Architecture Verification Verdict

The frontend is a clean, modern, standalone Angular 21 Single Page Application (SPA). All obsolete AngularJS legacy files in `frontend/js/`, `frontend/views/`, and `frontend/css/` have been removed. Every active component strictly communicates via typed Angular services against the frozen Spring Boot REST backend.
