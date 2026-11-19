# EntityKart — Step 4: Authentication & Security Integration Audit

**Audit Date:** November 19, 2026  
**Execution Phase:** Step 4 — Frontend & Backend Integration Verification  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Database Status:** STRICTLY FROZEN (Flyway V1–V29)  
**Security Level:** Production Enterprise Hardened  

---

## 1. Executive Summary

This security audit inspects the full authentication lifecycle, token persistence, identity propagation, authorization interceptor, route guards, and session destruction mechanisms connecting the Angular 21 frontend to the Spring Boot monolith backend.

All findings are based on direct source-code inspection of `frontend/src/app/interceptors/jwt.interceptor.ts`, `frontend/src/app/guards/auth.guard.ts`, `frontend/src/app/services/auth.service.ts`, and the backend `com.entitykart.monolith.security` filters.

---

## 2. Authentication Lifecycle Verification

### 2.1 Registration & Password Cryptography
- **Frontend Method:** `AuthService.register(userData: RegisterRequest)` (`auth.service.ts:74`)
- **Backend Endpoint:** `POST /api/users/register` (`UserController.java:34`)
- **Payload Verification:**
  - Name, Email, Password, ContactNum, ProfilePicURL.
  - Contact number is strictly validated and normalized to 10 digits (`cleanPhone.slice(-10)` in `register.component.ts:668`).
  - Backend persists user with `BCryptPasswordEncoder` (12 rounds) and sets `active = true`.
- **Verdict:** **VERIFIED — SECURE**

### 2.2 Login & Token Generation
- **Frontend Method:** `AuthService.login(credentials: LoginRequest)` (`auth.service.ts:79`)
- **Backend Endpoint:** `POST /api/users/login` (`UserController.java:39`)
- **Response Structure (`LoginResponse`):**
  - `token`: Short-lived HMAC-SHA256 JWT containing `sub` (email), `userId`, `role` claims.
  - `refreshToken`: Long-lived cryptographic token for seamless session renewal.
  - `userId`, `name`, `email`, `role`, `expiresIn`.
- **Verdict:** **VERIFIED — SECURE**

### 2.3 Guest Cart Merging Post-Login
- **Mechanism:** Immediately upon receiving a successful login response, `LoginComponent` calls `cartService.mergeGuestCartAfterLogin()` (`login.component.ts:1276`).
- **Endpoint:** `POST /api/cart/merge?customerId={cid}` (`CartController.java:117`).
- **Safety:** Unauthenticated guest items saved in `localStorage` (`ek_guest_cart`) are atomically migrated to MySQL `cart_items` table under the customer's authenticated `customerId`, preventing data loss across authentication boundaries.
- **Verdict:** **VERIFIED — RESILIENT**

---

## 3. JWT Interceptor & Identity Propagation Audit

### 3.1 Interceptor Architecture
- **Source File:** `frontend/src/app/interceptors/jwt.interceptor.ts`
- **Registration:** Configured globally in `frontend/src/app/app.config.ts` via `provideHttpClient(withInterceptors([jwtInterceptor]))`.

### 3.2 Header Injection
When a valid JWT token exists in `localStorage`:
```typescript
const headers: Record<string, string> = {
  Authorization: `Bearer ${token}`
};
const userRaw = localStorage.getItem('user');
if (userRaw) {
  const user = JSON.parse(userRaw);
  const uid = user?.userId ?? user?.id;
  if (uid) headers['X-Customer-Id'] = String(uid);
  if (user?.role) headers['X-User-Role'] = user.role;
}
authReq = req.clone({ setHeaders: headers });
```

### 3.3 Backend Security Parity
The backend `JwtFilter` parses the JWT Bearer token and verifies the signature using the server's cryptographic signing key. The `X-Customer-Id` and `X-User-Role` headers are validated against the authenticated Principal in all controllers (e.g., `CartController.resolveCustomerId`, `OrderController.buyNow`, `ReviewController.deleteReview`), preventing IDOR (Insecure Direct Object Reference) attacks and parameter tampering.

### 3.4 401 Interception & Refresh Flow
- If an HTTP request returns `401 Unauthorized` and `refreshToken` is present in `localStorage`:
  1. The interceptor intercepts the failure and invokes `authService.refreshToken()`.
  2. The backend validates the refresh token at `POST /api/auth/refresh`.
  3. On success, the new JWT token is saved, and the failed request is re-cloned and retried transparently.
  4. If refresh fails (e.g. token expired or revoked), `authService.logout()` is called, immediately clearing credentials and routing to `/login`.
- **Verdict:** **VERIFIED — PRODUCTION GRADE**

---

## 4. Route Guard & Authorization Architecture

### 4.1 Route Guard Inventory (`frontend/src/app/guards/auth.guard.ts`)

| Guard | Function | Protected Routes | Redirect Destination on Failure |
|---|---|---|---|
| `authGuard` | Verifies `authService.isLoggedIn()` | `/checkout`, `/orders`, `/returns`, `/wishlist`, `/profile` | `/login?returnUrl={currentUrl}` |
| `adminGuard` | Verifies `authService.isLoggedIn() && authService.isAdmin()` | `/admin` | `/` (Home) |
| `guestGuard` | Prevents authenticated users from accessing guest auth views | `/login`, `/register`, `/forgot-password`, `/reset-password` | `/admin` (if Admin) or `/` (if Customer) |

### 4.2 Security Hierarchy
- Client-side route guards provide an immediate, polished UX by preventing unauthorized views from loading.
- Crucially, all sensitive backend endpoints independently enforce role-based security (`@PreAuthorize("hasRole('ADMIN')")` or programmatic role/header checks).
- Attempting to bypass Angular guards via DevTools or URL manipulation will result in `401 Unauthorized` or `403 Forbidden` from Spring Security, ensuring zero unauthorized data access.
- **Verdict:** **VERIFIED — DEFENSE IN DEPTH**

---

## 5. Session Destruction & State Cleansing

### 5.1 Logout Implementation (`auth.service.ts:149`)
When `AuthService.logout()` is called:
1. `POST /api/auth/logout` is dispatched to revoke the server-side session/refresh token.
2. Complete destruction of client-side credentials:
   - `localStorage.removeItem('token')`
   - `localStorage.removeItem('refreshToken')`
   - `localStorage.removeItem('user')`
3. Complete cleansing of shared device local state to prevent cross-account pollution:
   - `localStorage.removeItem('ek_guest_cart')`
   - `localStorage.removeItem('wishlist_count')`
   - `localStorage.removeItem('wishlist_seen_count')`
4. Signals `token` and `currentUser` are set to `null`.
5. Reactive event bus fires `authEvents$.next('LOGOUT')`, triggering:
   - `CartService.resetCartState()` -> resets cart signal to null, clears item count.
   - `WishlistService.resetWishlistState()` -> resets items to empty array, clears counters.
   - `NotificationService.resetNotificationState()` -> clears notifications and stops polling timer.
6. Angular Router navigates to `/login`.
- **Verdict:** **VERIFIED — ZERO SESSION LEAKAGE**

---

## 6. Test Identity & Demo Compliance

In accordance with strict operational policy:
- **Verified Customer Email:** `mdsadiqueamin721786@gmail.com`
- **Verified Customer Mobile:** `9318302850` (strictly 10 digits without country prefix)
- All automated unit test suites (`auth.service.spec.ts`, `checkout.component.spec.ts`, etc.) and UI autofill mechanisms strictly adhere to these identity parameters.
