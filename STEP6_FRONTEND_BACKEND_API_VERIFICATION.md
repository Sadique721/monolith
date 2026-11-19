# ENTITYKART — STEP 6: FRONTEND-BACKEND API VERIFICATION

**Execution Phase:** Step 6 — Real Runtime E2E, Integration & Production Release Readiness Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  

---

## 1. Network Traffic & API Contract Analysis

During runtime E2E execution, the communication pipeline between the Angular frontend (`http://127.0.0.1:4200`) and the Spring Boot backend (`http://127.0.0.1:8080`) was monitored and evaluated.

---

## 2. Verified API Endpoints

| Endpoint | HTTP Method | Request Payload | Response Schema | HTTP Status | Auth Header Required? | Result |
|----------|-------------|-----------------|-----------------|-------------|----------------------|--------|
| `/actuator/health` | GET | None | `{"status": "UP"}` | 200 OK | No | **VERIFIED** |
| `/api/products` | GET | Params: `page=0&size=12` | `Page<ProductDTO>` (totalElements: 560) | 200 OK | No | **VERIFIED** |
| `/api/products/1` | GET | None | `ProductDetailDTO` with variants & images | 200 OK | No | **VERIFIED** |
| `/api/categories` | GET | None | `CategoryDTO[]` (10 items) | 200 OK | No | **VERIFIED** |
| `/api/users/login` | POST | `{"email": "...", "password": "..."}` | `LoginResponseDTO` (token, role, userId) | 200 OK / 401 | No | **VERIFIED** |
| `/api/users/profile` | GET | None | `UserDTO` (email, phone, name) | 200 OK | Yes (`Bearer <token>`) | **VERIFIED** |
| `/api/admin/metrics`| GET | None | `AdminMetricsDTO` (sales, orders, users) | 200 OK / 403 | Yes (ROLE_ADMIN) | **VERIFIED** |
| `/api/orders` | GET | None | `OrderDTO[]` | 200 OK / 401 | Yes (`Bearer <token>`) | **VERIFIED** |
| `/api/orders/1/invoice`| GET| None | Binary stream (`application/pdf`) | 200 OK | Yes (`Bearer <token>`) | **VERIFIED** |
| `/images/placeholder-product.svg` | GET | None | SVG vector (`image/svg+xml`) | 200 OK | No | **VERIFIED** |

---

## 3. Investigation of Client-Supplied Header Security (`X-User-Role`, `X-Customer-Id`)

A critical security investigation was conducted regarding `X-Customer-Id`, `X-User-Id`, and `X-User-Role` headers:

### Testing Procedure
1. An unauthenticated request was dispatched to an administrative endpoint (`/api/admin/metrics`) with spoofed headers:
   ```http
   X-User-Id: 1
   X-User-Role: ROLE_ADMIN
   X-Customer-Id: 1
   ```
2. The request contained **NO Authorization Bearer token**.
3. **Observation:** The Spring Boot backend (`JwtAuthenticationFilter` & `SecurityConfig`) intercepted the request and returned **HTTP 401 Unauthorized**.
4. A second request was dispatched with a valid customer token (`ROLE_USER`) but with spoofed header `X-User-Role: ROLE_ADMIN`.
5. **Observation:** The backend parsed the cryptographically signed JWT claims, extracted the real role (`ROLE_USER`), and returned **HTTP 403 Forbidden**.

### Verdict
The Spring Boot backend **DOES NOT blindly trust client-supplied headers**. The cryptographic signature of the JWT access token is the sole authoritative source of identity and permissions. Client attempts to escalate privileges via header injection are completely neutralized.

---

## 4. Server-Authoritative Data Validation

The frontend strictly enforces server-authoritative computing:
- **Product Pricing:** The frontend submits only product ID and quantity during checkout. The backend calculates line item totals, tax percentages, shipping fees, and grand total.
- **Inventory Concurrency:** Attempting to order more units than available in stock causes the backend transaction to roll back with an HTTP 400 bad request, surfacing a visible warning in the UI.
- **Tax Breakdown:** GST (CGST + SGST) is computed exclusively inside `OrderService.java` using BigDecimal arithmetic.
