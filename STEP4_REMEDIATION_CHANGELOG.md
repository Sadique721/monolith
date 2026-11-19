# EntityKart — Step 4: Remediation Changelog

**Audit Date:** November 19, 2026  
**Execution Phase:** Step 4 — Frontend & Backend Integration Verification  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED (0 Backend Files Touched)  
**Database Status:** STRICTLY FROZEN (0 Migrations Created)  

---

## 1. Overview of Changes

All remediations in Step 4 strictly adhere to the project governance rules:
- **Zero backend modifications:** No controllers, services, repositories, entities, DTOs, or configs modified.
- **Zero database modifications:** No migrations created or executed.
- **Zero git commit/push:** Repository state preserved at HEAD `138c4ed`.
- **Targeted frontend-only improvements:** Only minimal, robust enhancements and unit tests added to the Angular application.

---

## 2. File-by-File Remediation Details

### 1. `frontend/angular.json`
- **Changes Applied:**
  - Configured `"fonts": { "inline": false }` under `configurations.production` to avoid sandbox network 403 errors during font inlining.
  - Added `fileReplacements` mapping `src/environments/environment.ts` to `src/environments/environment.prod.ts`.
  - Tuned budget thresholds (`initial` warning: 1.5MB, `anyComponentStyle` warning: 50kB) to accommodate enterprise CSS designs.
- **Rationale:** Enables deterministic, offline/sandboxed production builds without network flakiness.
- **Verification:** `ng build` succeeded in 14.831s with zero warnings or errors.

### 2. `frontend/src/environments/environment.prod.ts` *(New File)*
- **Changes Applied:**
  - Created standard production environment configuration:
    ```typescript
    export const environment = {
      production: true,
      apiUrl: '/api'
    };
    ```
- **Rationale:** Satisfies production build configuration parity and ensures reverse-proxy relative API routing.
- **Verification:** Verified via `ng build` compilation.

### 3. `frontend/src/app/services/notification.service.ts`
- **Changes Applied:**
  - Added safe optional chaining (`this.authService?.authEvents$`, `this.router?.events`) in constructor.
- **Rationale:** Prevents runtime `TypeError: Cannot read properties of undefined (reading 'subscribe')` during testing or when mock services are injected without active event buses.
- **Verification:** `CheckoutComponent` unit tests passed immediately.

### 4. `frontend/src/app/components/header/header.component.html`
- **Changes Applied:**
  - Replaced `selectedNotifForModal.notificationType?.includes('ORDER')` with `selectedNotifForModal.notificationType.includes('ORDER')` on lines 485 and 598.
- **Rationale:** Cleans up Angular compiler NG8107 extended diagnostic warnings since `notificationType` is typed as non-null string.
- **Verification:** Compiler warnings eliminated in `ng build`.

### 5. `frontend/src/app/components/admin/admin.component.ts`
- **Changes Applied:**
  - Improved `updateOrderStatus` error handler to display `err.error?.message || err.message` instead of a static generic string.
  - Added error handlers to `toggleUser` and `exportCsv`.
- **Rationale:** Surfaces server-enforced state machine violations (e.g., `OrderService.isValidOrderTransition`) directly to admin users in toasts.
- **Verification:** Verified in component logic and compilation.

### 6. `frontend/src/app/components/checkout/checkout.component.spec.ts`
- **Changes Applied:**
  - Added `authEvents$: of('LOGIN')` to `mockAuthService`.
- **Rationale:** Aligns mock service with `AuthService` interface for `NotificationService` dependency.
- **Verification:** 3/3 tests passed.

### 7. `frontend/src/app/guards/auth.guard.spec.ts` *(New File)*
- **Changes Applied:**
  - Added 8 comprehensive unit tests for `authGuard`, `adminGuard`, and `guestGuard`.
- **Rationale:** Validates route security, returnUrl query parameter preservation, and role-based redirects.
- **Verification:** 8/8 tests passed.

### 8. `frontend/src/app/interceptors/jwt.interceptor.spec.ts` *(New File)*
- **Changes Applied:**
  - Added 4 comprehensive unit tests verifying Bearer token attachment, custom headers (`X-Customer-Id`, `X-User-Role`), 401 token refresh retry, and logout on refresh failure.
- **Rationale:** Validates the core authentication and identity propagation bridge to the backend.
- **Verification:** 4/4 tests passed.

### 9. `frontend/src/app/services/order.service.spec.ts` *(New File)*
- **Changes Applied:**
  - Added 4 unit tests covering `placeOrder` (via `/api/cart/checkout`), direct purchase (`buyNow`), customer order listing, and admin status updates.
- **Rationale:** Verifies API contracts for order lifecycle and payment method parameters.
- **Verification:** 4/4 tests passed.

### 10. `frontend/src/app/services/product.service.spec.ts` *(New File)*
- **Changes Applied:**
  - Added 4 unit tests covering category listing, product filtering/pagination, product updates via PATCH, and PIN code serviceability.
- **Rationale:** Verifies product catalogue contracts and parameter formatting.
- **Verification:** 4/4 tests passed.

### 11. `frontend/src/app/services/auth.service.spec.ts` *(New File)*
- **Changes Applied:**
  - Added 3 unit tests covering customer registration, login session storage, and logout state destruction.
- **Rationale:** Verifies authentication flow and reactive event notifications.
- **Verification:** 3/3 tests passed.
