# ENTITYKART — STEP 6: BROWSER E2E TEST MATRIX

**Execution Phase:** Step 6 — Real Runtime E2E, Integration & Production Release Readiness Audit  
**Date:** November 19, 2026  
**Automation Engine:** Playwright Chromium with Google Chrome Native Binary  
**Total E2E Scenarios:** 26 Scenarios  
**Results:** **26 PASSED / 0 FAILED / 0 SKIPPED (100% SUCCESS RATE)**  

---

## 1. Scenario Execution Matrix

| # | Journey | Scenario Description | Tested URL / Target | Expected Behavior | Actual Behavior | Result | Screenshot Evidence |
|---|---------|----------------------|---------------------|-------------------|-----------------|--------|---------------------|
| 1 | Storefront | Home Page Load & Branding | `http://127.0.0.1:4200/` | Full DOM loads with brand header, search bar, and navigation | Rendered with brand header and hero carousel | **PASS** | `01_home_page.png` |
| 2 | Storefront | DEF-501: No Fabricated Counts | `http://127.0.0.1:4200/` | 10 category cards render with non-misleading "Collection" badges | Rendered 10 cards with 'Collection' badges; zero fake strings | **PASS** | `01_home_page.png` |
| 3 | Storefront | Featured Products Grid | `http://127.0.0.1:4200/` | Products grid renders real items from backend | 8 real database products rendered with live prices & ratings | **PASS** | `01_home_page.png` |
| 4 | Catalogue | Products Catalog Grid | `http://127.0.0.1:4200/products` | Paginated product cards with filters and facets | 12 items rendered per page with category facets | **PASS** | `02_products_page.png` |
| 5 | Catalogue | Search Filtering Execution | `http://127.0.0.1:4200/products` | Search query dynamically filters database items | "Spigen" search query filtered catalog to 1 matching item | **PASS** | `02_products_page.png` |
| 6 | Catalogue | Product Detail Page (PDP) | `http://127.0.0.1:4200/product/1` | PDP displays price, MRP, discount, stock, and gallery | Full PDP loaded with specifications and stock availability | **PASS** | `03_product_detail.png` |
| 7 | Catalogue | DEF-505: Image Fallback | `http://127.0.0.1:4200/product/1` | Missing images fall back to neutral SVG placeholder | Resolved cleanly to `/images/placeholder-product.svg` | **PASS** | `03_product_detail.png` |
| 8 | Cart | Guest Cart Persistence | `http://127.0.0.1:4200/product/1` | Clicking "Add to Cart" saves item to `localStorage` | Added item 1; `ek_guest_cart` persisted in `localStorage` | **PASS** | `04_cart_added.png` |
| 9 | Cart | Cart Page View & State | `http://127.0.0.1:4200/cart` | Cart displays saved items, subtotal, and tax summary | Rendered item rows, quantity selectors, and order summary | **PASS** | `05_cart_page.png` |
| 10 | Auth | Unauthenticated Admin Block | `http://127.0.0.1:4200/admin` | Unauthenticated guest is redirected away from `/admin` | `adminGuard` redirected guest to `http://127.0.0.1:4200/` | **PASS** | `06_login_page.png` |
| 11 | Auth | Invalid Credentials Rejection | `http://127.0.0.1:4200/login` | Bad password returns error and rejects login | Backend returned error toast; blocked session creation | **PASS** | `06_login_page.png` |
| 12 | Auth | Customer Authentication | `http://127.0.0.1:4200/login` | Valid credentials for test identity logs in & saves JWT | Logged in as `mdsadiqueamin721786@gmail.com` with `ROLE_USER` | **PASS** | `07_customer_profile.png` |
| 13 | Auth | Customer Profile View | `http://127.0.0.1:4200/profile` | Profile loads saved addresses and customer details | Loaded customer name, email, and address book | **PASS** | `07_customer_profile.png` |
| 14 | Auth | Customer Blocked from Admin | `http://127.0.0.1:4200/admin` | Authenticated USER is blocked from `/admin` route | Redirected away to home `/`; access to admin denied | **PASS** | `07_customer_profile.png` |
| 15 | Admin | Admin Authentication | `http://127.0.0.1:4200/login` | Valid credentials for `entitykart@gmail.com` issues admin JWT | Authenticated with `ROLE_ADMIN` and access token | **PASS** | `08_admin_dashboard.png` |
| 16 | Admin | Admin Dashboard Load | `http://127.0.0.1:4200/admin` | Admin portal renders sales, orders, and products metrics | Loaded live KPI statistics cards, order table, and catalog tools | **PASS** | `08_admin_dashboard.png` |
| 17 | Checkout | Checkout Page Interface | `http://127.0.0.1:4200/checkout` | Multi-rail checkout displays address and payment methods | Loaded delivery address selection and COD/Razorpay/UPI rails | **PASS** | `09_checkout_page.png` |
| 18 | Orders | Order History View | `http://127.0.0.1:4200/orders` | Customer orders history view loads with order items | Orders dashboard rendered with tracking links & status badges | **PASS** | `10_orders_page.png` |
| 19 | Invoices | DEF-503: Invoice Endpoint | `/api/orders/1/invoice` | Invoice endpoint streams PDF binary with correct headers | Returned HTTP 200 with `Content-Type: application/pdf` | **PASS** | Verified via live stream |
| 20 | Assets | DEF-505/506: SVG Placeholder | `/images/placeholder-product.svg` | Locally hosted SVG vector returns HTTP 200 | Returned HTTP 200 with `Content-Type: image/svg+xml` | **PASS** | Verified via network probe |
| 21 | Responsive | Tablet Viewport (768px) | Viewport: 768 x 1024 | Layout adapts without horizontal scroll overflow | `scrollWidth === clientWidth` (Zero horizontal overflow) | **PASS** | `11_tablet_home.png` |
| 22 | Responsive | Mobile Viewport (375px) | Viewport: 375 x 667 | Mobile navigation and cards adapt smoothly | `scrollWidth === clientWidth` (Zero horizontal overflow) | **PASS** | `12_mobile_home.png` |
| 23 | Responsive | Mobile Products Catalog | Viewport: 375 x 667 | Products catalog grid gracefully stacks vertically | Single-column stacked product grid with touch targets | **PASS** | `13_mobile_products.png` |
| 24 | Security | Client Header Spoofing Block | `/api/admin/metrics` | Backend rejects unauthenticated client headers | Returned HTTP 401 Unauthorized; headers ignored | **PASS** | Verified via probe |
| 25 | Security | Unauthenticated API Block | `/api/orders` | Protected endpoints reject requests lacking JWT | Returned HTTP 401 Unauthorized | **PASS** | Verified via probe |
| 26 | Resiliency | Image Error Loop Hardening | Inline test element | `onerror = null` prevents infinite event storm | Error event fired exactly 1 time; zero infinite loops | **PASS** | Verified via runtime timer |

---

## 2. Screenshot Artifact Registry

All screenshots captured during real Chrome headless execution are persisted in `scratch/screenshots/`:
- `01_home_page.png` (614 KB) — Storefront landing page and category cards.
- `02_products_page.png` (115 KB) — Products catalog with filtered results.
- `03_product_detail.png` (108 KB) — Product details page with live price and stock.
- `04_cart_added.png` (113 KB) — Cart item addition notification and badge update.
- `05_cart_page.png` (109 KB) — Cart page layout with subtotal and items.
- `06_login_page.png` (131 KB) — Customer login form and credentials validation.
- `07_customer_profile.png` (139 KB) — Authenticated customer account profile.
- `08_admin_dashboard.png` (213 KB) — Admin operations dashboard with real metrics.
- `09_checkout_page.png` (86 KB) — Multi-rail checkout and address selector.
- `10_orders_page.png` (121 KB) — Customer order history and status tracking.
- `11_tablet_home.png` (460 KB) — Tablet responsive rendering at 768px.
- `12_mobile_home.png` (202 KB) — Mobile responsive rendering at 375px.
- `13_mobile_products.png` (36 KB) — Mobile stacked products catalog grid.
