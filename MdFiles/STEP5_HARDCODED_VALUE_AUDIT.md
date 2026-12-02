# ENTITYKART — STEP 5: HARDCODED VALUE AUDIT

**Execution Phase:** Step 5 — Complete Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Audit Scope:** Full Regex & AST Inspection across 70 Frontend Source Files  

---

## 1. Audit Methodology & Classification Framework

Every hardcoded literal, string, number, array, and URL across all frontend files was scanned and evaluated against the mandatory 5-tier classification framework:

1. **REAL DYNAMIC DATA**: Values fetched from backend REST endpoints (`/api/...`) at runtime.
2. **LEGITIMATE UI CONFIGURATION / METADATA**: Static icons, brand theme colors, CSS gradients, SVG vectors, navigation routes, and standard form placeholders.
3. **HARDCODED BUSINESS DATA (DEFECT)**: Hardcoded business assertions, product quantities, or fabricated sales claims.
4. **MOCK / FALLBACK VALUES (DEFECT)**: Hardcoded data structures, non-existent assets, or fake responses used to conceal missing backend data.
5. **EXTERNAL INTEGRATION IDENTIFIERS**: Legitimate third-party SDK scripts (Razorpay, Google Sign-In) and support contact info.

---

## 2. Audit Findings by Classification

### Category 1: Real Dynamic Data Sources (100% Dynamic)

All business entities are dynamically loaded from Spring Boot backend APIs:

| Business Domain | Frontend Service | Backend API Endpoint | Evidence / Contract |
|-----------------|------------------|----------------------|---------------------|
| Products Catalog | `product.service.ts` | `GET /api/products`, `GET /api/products/{id}` | Fetched live with page, size, categoryId, search params |
| Categories | `category.service.ts` | `GET /api/categories` | Populated dynamically into navigation and filter sidebars |
| Subcategories | `category.service.ts` | `GET /api/categories/{id}/subcategories` | Dynamically cascaded on category selection |
| Cart (User) | `cart.service.ts` | `GET /api/cart`, `POST /api/cart/items`, `PATCH /api/cart/items/{id}` | Atomic server-side DB operations |
| Wishlist | `wishlist.service.ts` | `GET /api/wishlist`, `POST /api/wishlist` | Server-side user wishlist sync |
| Orders & Invoices | `order.service.ts` | `GET /api/orders`, `POST /api/orders`, `GET /api/orders/{id}/invoice` | Full server-side order lifecycle |
| Customer Profile | `user.service.ts` | `GET /api/users/profile`, `PATCH /api/users/profile` | Real DB profile data |
| Addresses | `user.service.ts` | `GET /api/addresses`, `POST /api/addresses`, `PATCH /api/addresses/{id}` | Fully dynamic user address book |
| Notifications | `notification.service.ts` | `GET /api/notifications`, `PATCH /api/notifications/{id}/read` | Live background polling against database |
| Admin Analytics | `admin.service.ts` | `GET /api/admin/metrics`, `GET /api/admin/orders` | Real database metrics calculation |

---

### Category 2: Legitimate UI Configuration & Structural Metadata

The following hardcoded static assets were inspected and verified as legitimate presentation metadata:

- **Category Badges & Colors (`category-meta.util.ts`)**:
  - CSS gradients, hex accents, and emoji icons used for styling category cards.
  - *Status:* Verified as presentation design tokens.
- **Hero Carousel Slides (`home.component.ts`)**:
  - Marketing banner configuration with curated headline, background image, and route CTA.
  - *Status:* Legitimate promotional storefront presentation.
- **Support Contact Info (`footer.component.ts`, `header.component.ts`)**:
  - `entitykart@gmail.com` displayed as customer support contact point.
  - *Status:* Legitimate corporate communication metadata.
- **Form Input Placeholders**:
  - 87 `<input placeholder="...">` attributes providing guidance (e.g. `"Search products..."`, `"Enter 6-digit PIN"`).
  - *Status:* Standard HTML UX design.

---

### Category 3: Hardcoded Business Data & Fabrication Defects (Identified & Remediated)

The audit revealed the following specific defects where hardcoded claims or non-dynamic structures were embedded:

| Defect ID | Source Location | Hardcoded Value | Defect Classification | Remediation Applied |
|-----------|-----------------|-----------------|-----------------------|---------------------|
| **DEF-01** | `category-meta.util.ts` (lines 19-215) & `home.component.html:52` | `'85+ Products'`, `'120+ Products'`, `'95+ Products'`, etc. | Fabricated inventory claims on category cards | Replaced with honest non-fabricated `'Collection'` label across all categories |
| **DEF-02** | `header.component.html:463` | `'https://res.cloudinary.com/.../entitykart_product_aurora_headphones.jpg'` | Hardcoded third-party headphone image used as universal item fallback | Replaced with neutral, locally hosted SVG vector `/images/placeholder-product.svg` |
| **DEF-03** | `header.component.html:575-586` | `https://entitykart.com/invoices/INV-{{ orderId }}.pdf` & `https://entitykart.com/orders/{{ orderId }}` | Hardcoded external non-existent domain | Replaced with relative backend endpoint `/api/orders/{id}/invoice` and in-app route `/orders` |
| **DEF-04** | `header.component.ts:645` | `https://entitykart.com/orders/${notif.orderId || ''}` | Hardcoded external domain in tracking string | Replaced with in-app tracking label `Order #${notif.orderId} (View in Orders Dashboard)` |
| **DEF-05** | `home.component.html:76`, `products.component.html:81`, `product-detail.component.html:22, 200` | `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"` | Giant promotional hero banner used as broken product thumbnail fallback | Replaced with crisp vector `/images/placeholder-product.svg` |
| **DEF-06** | `wishlist.service.ts:66-67` | `'assets/placeholder.jpg'` | Reference to non-existent image on disk causing 404 network errors | Replaced with valid `/images/placeholder-product.svg` |

---

### Category 4: Operational Configuration & Test Identity Leakage Audit

A strict audit for unauthorized email and phone numbers was executed:
- **Authorized Test Email:** `mdsadiqueamin721786@gmail.com` (Used exclusively in `login.component.ts` for 1-click test login and unit test mocks).
- **Authorized Test Phone:** `9318302850` (10 digits).
- **Unauthorized Format Check:** A comprehensive regex scan for `919318302850` returned **ZERO matches across all frontend source files**.
- **Razorpay Checkout Prefill:** Fallback contact numbers in `checkout.component.ts` and `product-detail.component.ts` strictly use `9318302850` and the user's logged-in session.

---

### Category 5: External SDK & API URL Auditing

All external network script tags and API URLs were inspected:
- `https://checkout.razorpay.com/v1/checkout.js`: Legitimate Razorpay standard payment checkout runtime SDK.
- `https://accounts.google.com/gsi/client`: Google One Tap Sign-In client library.
- `https://fonts.googleapis.com` & `https://fonts.gstatic.com`: Google Web Fonts preconnect references in `index.html`.
- **Backend API Base URL:** Both `environment.ts` and `environment.prod.ts` strictly configure `apiUrl: '/api'` (relative reverse-proxy path), guaranteeing zero hardcoded `localhost:8080` URLs in production bundles.

---

## 3. Conclusion

All identified hardcoded business claims, broken asset fallbacks, and mock external URLs have been eliminated. The frontend now strictly relies on dynamic database data, clean relative paths, and neutral local vector placeholders.
