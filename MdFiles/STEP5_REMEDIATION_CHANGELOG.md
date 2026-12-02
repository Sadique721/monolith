# ENTITYKART — STEP 5: REMEDIATION CHANGELOG

**Execution Phase:** Step 5 — Dynamic Data, Hardcoded Value & Fallback Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED (0 backend files modified)  
**Database Status:** STRICTLY FROZEN (0 migrations created)  

---

## 1. Summary of Source Modifications

During Step 5, targeted frontend remediations were applied to eliminate hardcoded fallbacks, fabricated counts, mock external URLs, and broken asset references. All modifications were restricted to the Angular frontend application.

- **Total Backend Files Modified:** **0**
- **Total Database Migrations Created:** **0**
- **Total Frontend Files Modified:** **7 files**
- **Total New Frontend Asset Files:** **1 file** (`frontend/public/images/placeholder-product.svg`)

---

## 2. File-by-File Modification Log

### 1. `frontend/public/images/placeholder-product.svg` (NEW FILE)
- **Action:** Created new neutral, lightweight SVG vector placeholder.
- **Content:**
  ```svg
  <svg xmlns="http://www.w3.org/2000/svg" width="300" height="300" viewBox="0 0 24 24" fill="none" stroke="#94a3b8" stroke-width="1.5">
    <rect x="3" y="3" width="18" height="18" rx="4" fill="#f1f5f9"/>
    <path d="m21 15-5-5L5 21" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="8.5" cy="8.5" r="1.5" fill="#cbd5e1"/>
  </svg>
  ```
- **Rationale:** Provides a crisp, high-DPI, locally hosted neutral placeholder for broken or missing product images across all screen sizes.

---

### 2. `frontend/src/app/components/header/header.component.html`
- **Lines 462-465:**
  - *Before:*
    ```html
    <img [src]="item.imageUrl || 'https://res.cloudinary.com/dcnoffp8x/image/upload/v1789141969/entitykart_product_aurora_headphones.jpg'" 
         alt="{{ item.productName }}" class="item-thumb" />
    ```
  - *After:*
    ```html
    <img [src]="item.imageUrl || '/images/placeholder-product.svg'" 
         alt="{{ item.productName }}" class="item-thumb" />
    ```
  - *Rationale:* Eliminates hardcoded external headphone image fallback.
- **Lines 574-589:**
  - *Before:*
    ```html
    <a href="https://entitykart.com/invoices/INV-{{ selectedNotifForModal.orderId }}.pdf" target="_blank" class="live-link" (click)="$event.stopPropagation()">
      https://entitykart.com/invoices/INV-{{ selectedNotifForModal.orderId }}.pdf
    </a>
    ...
    <a (click)="handleNotifAction('/orders')" class="live-link clickable">
      https://entitykart.com/orders/{{ selectedNotifForModal.orderId }}
    </a>
    ```
  - *After:*
    ```html
    <a [href]="'/api/orders/' + selectedNotifForModal.orderId + '/invoice'" target="_blank" class="live-link" (click)="$event.stopPropagation()">
      Download Invoice #INV-{{ selectedNotifForModal.orderId }}
    </a>
    ...
    <a (click)="handleNotifAction('/orders')" class="live-link clickable">
      Track Order #{{ selectedNotifForModal.orderId }} in Orders
    </a>
    ```
  - *Rationale:* Replaced external non-existent domain URLs with the actual Spring Boot PDF invoice streaming endpoint and Angular in-app order tracking route.

---

### 3. `frontend/src/app/components/header/header.component.ts`
- **Line 645:**
  - *Before:*
    ```typescript
    `Track Order Live: https://entitykart.com/orders/${notif.orderId || ''}`,
    ```
  - *After:*
    ```typescript
    `Track Order Live: Order #${notif.orderId || ''} (View in Orders Dashboard)`,
    ```
  - *Rationale:* Removed external mock URL in order notification bullet point.

---

### 4. `frontend/src/app/utils/category-meta.util.ts`
- **Lines 19, 30, 41, 52, 63, 74, 85, 96, 107, 118, 129, 140, 155, 215:**
  - *Before:* Hardcoded strings such as `'85+ Products'`, `'120+ Products'`, `'95+ Products'`, etc.
  - *After:* Replaced with `'Collection'` across all categories.
  - *Rationale:* Eradicates fabricated product count claims from the UI while preserving category card layout and design tokens.

---

### 5. `frontend/src/app/components/home/home.component.html`
- **Line 76:**
  - *Before:* `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"`
  - *After:* `(error)="$any($event.target).src='/images/placeholder-product.svg'"`
  - *Rationale:* Prevents hero banners from loading as fallback product card images.

---

### 6. `frontend/src/app/components/products/products.component.html`
- **Line 81:**
  - *Before:* `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"`
  - *After:* `(error)="$any($event.target).src='/images/placeholder-product.svg'"`
  - *Rationale:* Replaced banner fallback with neutral SVG placeholder.

---

### 7. `frontend/src/app/components/product-detail/product-detail.component.html`
- **Lines 22 & 200:**
  - *Before:* `(error)="$any($event.target).src='/images/banner_hero_electronics.jpg'"`
  - *After:* `(error)="$any($event.target).src='/images/placeholder-product.svg'"`
  - *Rationale:* Replaced hero banner fallback in both main PDP image container and "Buy Now" quick checkout preview.

---

### 8. `frontend/src/app/services/wishlist.service.ts`
- **Lines 66-67:**
  - *Before:*
    ```typescript
    productImageURL: item.productImageURL || item.productImage || 'assets/placeholder.jpg',
    productImage: item.productImage || item.productImageURL || 'assets/placeholder.jpg'
    ```
  - *After:*
    ```typescript
    productImageURL: item.productImageURL || item.productImage || '/images/placeholder-product.svg',
    productImage: item.productImage || item.productImageURL || '/images/placeholder-product.svg'
    ```
  - *Rationale:* Fixes 404 network errors caused by referencing a non-existent `'assets/placeholder.jpg'` file.
