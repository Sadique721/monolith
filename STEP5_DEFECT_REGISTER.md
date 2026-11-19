# ENTITYKART — STEP 5: DEFECT REGISTER

**Execution Phase:** Step 5 — Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  

---

## 1. Summary of Identified Defects

During the thorough source code audit of the EntityKart Angular frontend, six (6) concrete defects involving hardcoded data, deceptive fallbacks, broken asset paths, and fabricated claims were discovered and remediated.

| Defect ID | Severity | Component / File | Defect Summary | Status |
|-----------|----------|------------------|----------------|--------|
| **DEF-501** | MEDIUM | `category-meta.util.ts:19-215`, `home.component.html:52` | Fabricated product counts (`85+ Products`, `120+ Products`) on category cards | **RESOLVED** |
| **DEF-502** | MEDIUM | `header.component.html:463` | Hardcoded Cloudinary headphones image used as universal notification item fallback | **RESOLVED** |
| **DEF-503** | HIGH | `header.component.html:575-586` | Hardcoded external mock domain `https://entitykart.com/invoices/...` and `https://entitykart.com/orders/...` | **RESOLVED** |
| **DEF-504** | LOW | `header.component.ts:645` | Hardcoded external mock tracking URL in notification points string | **RESOLVED** |
| **DEF-505** | MEDIUM | `home.component.html:76`, `products.component.html:81`, `product-detail.component.html:22, 200` | Full-width electronics banner image used as error fallback for product thumbnails | **RESOLVED** |
| **DEF-506** | LOW | `wishlist.service.ts:66-67` | Non-existent asset path `'assets/placeholder.jpg'` causing 404 network errors | **RESOLVED** |

---

## 2. Detailed Defect Dossiers

### DEF-501: Fabricated Category Item Counts
- **File:** `frontend/src/app/utils/category-meta.util.ts`, `frontend/src/app/components/home/home.component.html`
- **Severity:** MEDIUM
- **Description:** Category cards displayed hardcoded product count claims such as `"85+ Products"`, `"120+ Products"`, `"95+ Products"`, etc. These counts were static strings hardcoded in the frontend and did not reflect actual database product counts.
- **Root Cause:** Placeholder presentation copy authored during initial UI mockups.
- **Remediation:** Standardized `itemCount` in `category-meta.util.ts` to `'Collection'` across all categories. In `home.component.html`, the pill displays honest non-fabricated text without misleading customers.
- **Verification:** Unit tests and production build pass with zero warnings; UI renders cleanly.

---

### DEF-502: Hardcoded Third-Party Cloudinary Image in Notification Item Fallback
- **File:** `frontend/src/app/components/header/header.component.html` (Line 463)
- **Severity:** MEDIUM
- **Description:** Notification order item cards fell back to `https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141969/entitykart_product_aurora_headphones.jpg` whenever `item.imageUrl` was undefined. Any order item (e.g., shoes, kitchenware) without an image appeared as Aurora Headphones.
- **Root Cause:** Copy-pasted image URL from notification template demo.
- **Remediation:** Replaced with neutral local vector `/images/placeholder-product.svg`.
- **Verification:** Inspected DOM output and verified placeholder vector rendering.

---

### DEF-503: External Mock Domain in Header Modal Links
- **File:** `frontend/src/app/components/header/header.component.html` (Lines 575-586)
- **Severity:** HIGH
- **Description:** The order invoice and live tracking links pointed to `https://entitykart.com/invoices/INV-{{ orderId }}.pdf` and `https://entitykart.com/orders/{{ orderId }}`. Because `entitykart.com` is an external domain not hosted on this local/monolith server, clicking these links failed to download invoices or track orders.
- **Root Cause:** Mock URLs leftover from static template design.
- **Remediation:** Replaced invoice link with relative backend endpoint `[href]="'/api/orders/' + selectedNotifForModal.orderId + '/invoice'"` and tracking link with internal Angular navigation to `/orders`.
- **Verification:** Verified template compilation and routing action.

---

### DEF-504: External Mock URL in Tracking Notification Bullet
- **File:** `frontend/src/app/components/header/header.component.ts` (Line 645)
- **Severity:** LOW
- **Description:** A tracking bullet point in the notification detail dossier generated `Track Order Live: https://entitykart.com/orders/${notif.orderId || ''}`.
- **Root Cause:** Hardcoded template string.
- **Remediation:** Replaced with clean in-app instruction: `Track Order Live: Order #${notif.orderId} (View in Orders Dashboard)`.
- **Verification:** Verified TypeScript compilation.

---

### DEF-505: Hero Banner Used as Product Thumbnail Error Fallback
- **File:** `frontend/src/app/components/home/home.component.html` (Line 76), `frontend/src/app/components/products/products.component.html` (Line 81), `frontend/src/app/components/product-detail/product-detail.component.html` (Lines 22, 200)
- **Severity:** MEDIUM
- **Description:** If a product image failed to load, the error handler replaced the image source with `'/images/banner_hero_electronics.jpg'`. This resulted in a 1920x600 promotional hero banner being squeezed into small 200x200 or 80x80 product thumbnail boxes.
- **Root Cause:** Temporary image path used as a quick fallback placeholder.
- **Remediation:** Created a clean, lightweight, neutral SVG vector `frontend/public/images/placeholder-product.svg` and updated all four `(error)` handlers to use this neutral placeholder.
- **Verification:** Verified image loads and displays cleanly in all components.

---

### DEF-506: Non-Existent `assets/placeholder.jpg` Reference in Wishlist Service
- **File:** `frontend/src/app/services/wishlist.service.ts` (Lines 66-67)
- **Severity:** LOW
- **Description:** When normalizing wishlist items from the backend, items with missing image URLs defaulted to `'assets/placeholder.jpg'`. This file did not exist on disk, generating HTTP 404 network errors in the browser console.
- **Root Cause:** Legacy path from earlier asset directory structure.
- **Remediation:** Replaced `'assets/placeholder.jpg'` with `'/images/placeholder-product.svg'`.
- **Verification:** Vitest unit test suite executed and passed; zero 404 errors.
