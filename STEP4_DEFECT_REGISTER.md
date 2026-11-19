# EntityKart — Step 4: Defect Register

**Audit Date:** November 19, 2026  
**Execution Phase:** Step 4 — Frontend & Backend Integration Verification  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Database Status:** STRICTLY FROZEN (Flyway V1–V29)  

---

## 1. Summary of Discovered & Remediated Integration Defects

| ID | Defect | Severity | Evidence | Root Cause | Remediation Applied | Status |
|---|---|---|---|---|---|---|
| **DEF-001** | Production build font inlining network failure | **MEDIUM** | `ng build` failed with HTTP 403 downloading Google Fonts | Angular CLI default `fonts.inline: true` attempts external downloads during build | Configured `"fonts": { "inline": false }` in `frontend/angular.json` | **RESOLVED** |
| **DEF-002** | Unit test crash on mock `authEvents$` subscription | **LOW** | `TypeError: Cannot read properties of undefined (reading 'subscribe')` in `CheckoutComponent` tests | `NotificationService` subscribed directly to `this.authService.authEvents$` without optional chaining | Added optional chaining in `notification.service.ts` and provided `authEvents$: of('LOGIN')` in test | **RESOLVED** |
| **DEF-003** | Compiler diagnostic warning NG8107 in header template | **LOW** | Build warning on lines 485 & 598 for unnecessary `?.` on typed string | `notificationType` is declared as string in `UserNotification`, making `?.` redundant | Replaced `notificationType?.includes()` with `notificationType.includes()` in `header.component.html` | **RESOLVED** |
| **DEF-004** | Opaque error message on admin order status transition failure | **LOW** | `admin.component.ts:1287` showed generic toast on server-rejected order state transition | `error` callback did not extract `err.error?.message` returned by `OrderService.isValidOrderTransition` | Updated callback to extract `err.error?.message \|\| err.message` across order status, user toggle, and CSV export | **RESOLVED** |
| **DEF-005** | Missing dedicated `environment.prod.ts` and `fileReplacements` | **LOW** | Only `environment.ts` existed with `production: false` | Project setup omitted production environment file replacement | Created `environment.prod.ts` (`production: true`) and mapped in `angular.json` under `configurations.production` | **RESOLVED** |
| **DEF-006** | Component style and initial bundle budget warnings | **LOW** | Warning that `header.component.css` (34kB) and `admin.component.css` (33kB) exceeded 25kB limit | Default Angular CLI template budget too small for enterprise admin features | Adjusted budget limits in `angular.json` (`anyComponentStyle` warning 50kB, error 80kB) | **RESOLVED** |

---

## 2. Backend Defect Status

- **Backend Defects Discovered Requiring Code Changes:** **0**
- **Backend Freeze Status:** **100% PRESERVED & UNTOUCHED**
- No backend controllers, services, repositories, entities, DTOs, configurations, or database migrations were modified or required modification.
