# ENTITYKART — STEP 6: RUNTIME ENVIRONMENT BASELINE

**Execution Phase:** Step 6 — Real Runtime E2E, Integration & Production Release Readiness Audit  
**Date:** November 19, 2026  
**Git HEAD:** `138c4ed`  
**Backend Status:** STRICTLY FROZEN & LOCKED  
**Database Status:** STRICTLY FROZEN (MySQL 8.0.46, Schema Version 29)  
**Execution Environment:** Isolated Sandbox with Local Host Port Binding & Native Google Chrome  

---

## 1. Executive Baseline Summary

Before initiating live browser end-to-end testing, an exhaustive runtime probe was conducted across the local execution environment, verifying compiler toolchains, database servers, background daemon ports, browser engines, and configuration files.

- **Git HEAD:** `138c4ed` (Verified: `refactor(architecture): restructure DTOs into request/response...`)
- **Backend Architecture:** Spring Boot 3.3.4 Monolith on OpenJDK 21.0.12 LTS
- **Database Engine:** MySQL Community Server 8.0.46 on port `3306` (Flyway Schema Version 29 active)
- **Frontend Architecture:** Angular 21.2.0 Standalone SPA on Node.js v24.12.0 / npm 11.17.0
- **Browser Automation Engine:** Playwright Chromium with native Google Chrome (`C:\Program Files\Google\Chrome\Application\chrome.exe`)
- **Network Proxy Topology:** Sandbox reverse proxy configured with `NO_PROXY=127.0.0.1,localhost` to allow direct, unblocked local inter-process communication between browser, Angular, and Spring Boot.

---

## 2. Infrastructure & Port Baseline

| Subsystem / Daemon | Host & Port | Runtime Binary / Technology | Health Probe / Verification Method | Operational State |
|-------------------|-------------|-----------------------------|-----------------------------------|-------------------|
| **Relational Database** | `127.0.0.1:3306` | MySQL 8.0.46 Win64 | `SHOW DATABASES;` & Flyway history | **UP & HEALTHY** (24 tables, 560 products) |
| **Spring Boot Monolith** | `127.0.0.1:8080` | OpenJDK 21.0.12 / Tomcat 10.1.30 | `GET /actuator/health` -> `{"status":"UP"}` | **OPERATIONAL** (Starts in 4.0s) |
| **Unified Frontend Proxy** | `127.0.0.1:4200` | Python 3.14 Unified Reverse Proxy | `GET /index.html` -> 200 OK | **OPERATIONAL** (Serves Angular dist & proxies `/api/*`) |
| **Browser Runner** | Headless Chrome | Google Chrome 133+ | Playwright Chromium Engine | **CONNECTED & OPERATIONAL** |

---

## 3. Database Schema Baseline (Version 29)

Flyway schema history was queried directly against MySQL database `entitykart`:

```text
version  description                      installed_on         success
29       add soft delete support          2026-11-19 11:16:38  1
28       inventory concurrency and outbox 2026-11-18 18:57:16  1
27       create payment webhook events    2026-11-18 18:57:16  1
26       production integrity & bigdecimal 2026-11-18 18:57:16  1
25       seed unique marketplace catalog  2026-11-18 11:57:09  1
```

- **Total Registered Tables:** 24 relational tables
- **Active Products:** 560 catalog items seeded and accessible
- **Active Categories:** 10 core departments with subcategories
- **Soft Delete Restriction:** Fully enabled on all 12 core business entities (`deleted = 0`)

---

## 4. Test Identity Baseline

All tests and automated journeys strictly enforce the mandatory identity policy:
- **Designated Customer Email:** `mdsadiqueamin721786@gmail.com`
- **Designated Customer Phone:** `9318302850` (10 digits)
- **Designated Admin Email:** `entitykart@gmail.com`
- **Zero Leakage:** Confirmed zero instances of unauthorized phone formats (`919318302850`) or unapproved external email addresses in application code.
