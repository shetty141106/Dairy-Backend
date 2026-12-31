# Dairy Management System — Completed Work

## Mobile applications — foundation added (31 December 2026)

- User reported the admin panel complete; this is not a claim of independent verification.
- Added separate Expo Router/TypeScript scaffolds in `customer-app/` and `delivery-app/`.
- Added tab navigation, static dashboard/module placeholders, TanStack Query provider, Axios client, SecureStore token lookup/clear and environment examples.
- No live mobile feature integration, login, refresh, real OTP, payments, maps, notifications, delivery proof or device testing has been completed in this scaffold.
- Dependency installation, lockfiles, TypeScript checks and device builds remain unverified.


**Repository:** `shetty141106/Dairy-Backend`  
**Status snapshot:** 31 December 2026 — updated after PR #11 merge  

## Authoritative repository status — 31 December 2026

**Current baseline:** PRs #1–#11 are merged into `master`. PR #11 (Modules 7–10 hardening) was merged as commit `b2f9854ae7bd64320bf251efe600f5c8146c1279`.

- Modules 1–10 have substantial backend implementations in the merged baseline. This does not mean every production integration or acceptance criterion is finished.
- The user reported that `.\mvnw.cmd test` passed locally on `feature/modules-7-10-hardening` before the merge. Re-run the test suite on the updated `master` to verify the exact merged baseline.
- GitHub Actions CI was still waiting for an `ubuntu-latest` runner at the time of merge. CI has **not** been verified as passed.
- Do not describe the backend as production-ready until the remaining work in `02_remaining_modules.md` is implemented and verified.
- The next activity is backend stabilization on `master`, migration/integration verification, then frontend implementation.

**Default branch:** `master`

This document records the implementation progress known at the time it was written. A pull request being open does **not** mean its work is merged into `master`.

## 1. Project foundation

- Spring Boot backend organized as a modular monolith.
- Maven Wrapper is included; on Windows PowerShell run tests with:
  ```powershell
  .\mvnw.cmd test
  ```
- Main technology choices: Java 17, Spring Boot 3.3.5, PostgreSQL, Flyway, Spring Security, JWT, MapStruct and REST APIs.
- GitHub contribution workflow: design → explicit approval → feature branch → implementation → tests → pull request → review/merge.
- Do not merge a pull request until it has been reviewed and explicitly approved.

## 2. Module 1 — Role and Branch Authorization

**PR #1 — merged**

Implemented the authorization foundation for the business roles and branch-scoped access.

- Owner/admin access across the business, subject to configured permissions.
- Branch Manager access constrained to the manager's assigned branch.
- Branch enforcement for branch-scoped resources.
- Delivery ownership/access considerations included in the authorization model.

## 3. Module 2.1 — Staff Management

**PR #2 — merged**

Admin staff-management APIs were added under `/api/v1/admin/staff`.

Known capabilities:
- Create, list, search, filter and paginate staff.
- Retrieve and update a staff member.
- Deactivate staff and change branch assignment.
- Update staff roles.
- New staff accounts use `UserType.STAFF`, start in an inactive state, and do not receive a password at creation.
- The default staff role is `STAFF`.

## 4. Module 2.2 — Delivery Partner Management

**PR #3 — merged**

Admin delivery-partner APIs were added under `/api/v1/admin/delivery-partners`.

Known capabilities:
- Create, list, search, filter and paginate delivery partners.
- Retrieve and update a delivery partner.
- Update status, transfer branch assignment and manage delivery areas.
- New delivery accounts use `UserType.DELIVERY`, start inactive, and do not receive a password at creation.
- The `DELIVERY_PARTNER` role is used.
- Allocation eligibility checks include an active user, `UserType.DELIVERY`, the `DELIVERY_PARTNER` role and an active delivery-partner profile.

## 5. Module 2.3 — Staff and Delivery Partner Account Activation

**PR #4 — merged**  
**Branch:** `feature/module-2.3-account-activation`

The account-activation implementation covers:
- OTP-based activation for staff and delivery partner accounts.
- Delivery partners become ACTIVE/ACTIVATED immediately after successful activation OTP verification; no password is created or required for delivery-app access.
- Admin-triggered OTP resend.
- OTP expiry, attempt limits and rate limits.
- Hashed OTP handling and activation-state migration.

**Integration limitation:** the recorded implementation uses a mock SMS sender and logs the OTP for development. A real SMS provider must be integrated and secrets must not be logged before production use.

Before merging, run the test suite and review the migration, activation lifecycle, authorization and OTP handling.

## 6. Module 2.4 — Customer OTP Authentication Security

**PR #5 — merged**  
**Branch:** `feature/module-2.4-auth-security`  
**Recorded base branch:** `feature/module-2.3-account-activation`

The proposed security changes:
- Restrict customer OTP login to active customer accounts.
- Prevent staff, delivery-partner and supplier accounts from obtaining customer JWTs through the customer OTP flow.
- Consume OTP only after account eligibility checks.
- Persist failed OTP attempt counters using `@Transactional(noRollbackFor = BusinessException.class)`.

The PR description calls for tests covering customer login success, non-customer rejection, inactive-customer rejection and persistence of failed-attempt counters. Do not mark those tests as passed until the test run has been checked.

## 7. Module 3 — Supplier and Procurement

**PR #7 — merged into master**  
**Branch:** `feature/module-3-supplier-procurement`

Implemented:
- Supplier profiles and administration APIs.
- Purchase drafts with multiple items and server-side totals/tax.
- Purchase receipt integrated with inventory batches and ledger transactions.
- Draft purchase cancellation.
- Supplier payments and purchase payment allocation.
- Branch access checks and initial supplier service tests.

## 8. Module 4 — Inventory Management Completion

**Current branch:** `feature/module-4-inventory-completion`  
**Status:** Implementation pushed to feature branch; tests and review pending; not merged.

Implemented in this branch:
- Inter-branch stock transfer creation, dispatch, receipt and cancellation.
- Transfer stock reservation at creation; source stock is dispatched before destination stock is increased.
- FEFO batch allocation for expiry-tracked products and destination batch recreation on receipt.
- Delivery completion reconciliation to clear dispatched quantities and close dispatched reservations.
- Returned-stock inspection, separating sellable and damaged quantities.
- Sellable returns replenish available stock; damaged returns create wastage ledger entries.
- Batch-aware FEFO deduction for stock adjustments and branch/variant validation for explicit wastage batches.
- Pessimistic stock-balance locking, transfer row locking, idempotent lifecycle state checks and branch authorization checks.
- Flyway migration `V13__inventory_completion.sql`.

**Important:** This branch has not yet been tested locally or merged. Run ` .\\mvnw.cmd test` from the repository root and resolve any failures before review. Do not merge until the diff and migration are reviewed and you explicitly approve.

## 9. Pull request status snapshot

| PR | Scope | Status |
|---|---|---|
| #1 | Role and branch authorization | Merged |
| #2 | Staff management | Merged |
| #3 | Delivery partner management | Merged |
| #4 | Account activation | Merged |
| #5 | Customer OTP authentication security | Merged |
| #6 | Project documentation | Merged |
| #7 | Supplier and procurement | Merged |
| #8 | Inventory completion | Open Draft; tests/review pending |

- [PR #4 — Account Activation](https://github.com/shetty141106/Dairy-Backend/pull/4)
- [PR #5 — Customer OTP Authentication Security](https://github.com/shetty141106/Dairy-Backend/pull/5)
- [PR #7 — Supplier and Procurement](https://github.com/shetty141106/Dairy-Backend/pull/7)
- [PR #8 — Inventory Management Completion](https://github.com/shetty141106/Dairy-Backend/pull/8) — open Draft

## 10. Current completion assessment

The merged work establishes role/branch authorization, staff administration, delivery-partner administration, account activation, customer OTP security and supplier/procurement. Module 4 is being developed on its feature branch and is not merged.

Module 2 and Module 3 are merged. Do not describe Module 4 as complete until tests pass, review is complete and its PR is explicitly approved and merged.

Update this document whenever a PR is merged or a feature is completed. 

## 11. Latest verified repository status — 31 December 2026

- PR #8 (Inventory completion) is merged into master.
- Module 5 branch: `feature/module-5-delivery-proof-reconciliation`.
- Delivery reliability changes currently pushed to this branch:
  - Failed delivery OTP attempts are retained when an invalid/expired OTP raises a business exception (`noRollbackFor`).
  - A stop cannot be marked failed unless it is currently OUT_FOR_DELIVERY.
  - A delivery run can close only from IN_PROGRESS and only after every stop is DELIVERED or FAILED.
  - Negative cash-deposit values are rejected.
- These Module 5 changes are not yet locally tested or merged.
- Existing OTP generation still uses a development mock SMS log; production SMS and proof media storage remain outstanding.


## Module 5 progress update — 31 December 2026

The active delivery feature branch now also includes:
- Delivery completion reconciles each dispatched order-item reservation out of dispatched stock.
- Failed delivery returns each dispatched item through the inventory return workflow; expiry-tracked stock is classified as sellable only when its source batch has a valid non-expired expiry date, otherwise it is treated as damaged.
- Photo/signature proof metadata can be submitted by the assigned partner through the proof endpoint, and the configured proof type is required before completing the stop.
- Expected cash is calculated from COD orders only, rather than every order total.

These changes are pushed but not locally tested or merged. This is still an in-progress module, not a claim that all delivery requirements are complete.


## Module 5 further progress — 31 December 2026

Additional delivery capabilities pushed to the active feature branch:
- Delivery-partner attendance check-in, check-out and today's attendance endpoints, with one attendance record per partner per business date and branch snapshot.
- COD cash collection endpoint records a partner-collected cash payment in the customer ledger with an idempotency key per delivery stop.
- Run closure requires cash collection records for delivered COD stops and recalculates expected cash from delivered COD orders; deposited-versus-expected variance is returned in the run response.
- Inventory reservation rows are pessimistically locked during delivery completion and return reconciliation.

Still not tested locally or merged. Production SMS and actual object storage uploads, partial deliveries, and integration tests remain open.


## Module 6 — Customer & Order Management (PR #10 merged into master)
- Created feature branch `feature/module-6-customer-order-management` from the latest `master`.
- Added customer account eligibility checks before customer-placed orders.
- Added serviceability checks requiring an active delivery slot and active delivery area belonging to the customer's branch, with the address pincode included in that area's configured pincodes.
- Added a no-op return for repeated order-status updates so duplicate status requests do not create duplicate history rows.
- Added unit tests covering rejection of INACTIVE and BLOCKED customers attempting to place orders.
- PR #10 was subsequently merged into `master`. Follow-up backlog remains for customer-order idempotency, broader serviceability/rollback/authorization tests, and pagination/filtering.


## Modules 7–10 coordinated hardening — 31 December 2026

Started branch `feature/modules-7-10-hardening` from the active Module 6 branch after repository inspection. Existing subscription, delivery-run, billing/ledger and dashboard services were found; these are being extended rather than recreated. Added the first missing reporting API surface: `GET /api/v1/admin/reports/summary` and `GET /api/v1/admin/reports/alerts`, protected to OWNER/ADMIN/BRANCH_MANAGER and scoped through BranchAccessService. This branch is in progress; no tests have been run for this change and nothing is merged.


### Further progress — Modules 7–10 hardening
- Added `DashboardController` endpoints for summary and operational alerts. Both are restricted to OWNER/ADMIN/BRANCH_MANAGER and resolve branch scope through BranchAccessService; alert expiry range is validated.
- Strengthened subscription creation with future/valid date checks, active same-branch delivery slot validation, active serviceable delivery-area and pincode checks, and unique weekdays in the valid 1–7 range.
- Added pause-range and skip-date validation. Existing duplicate skip behavior remains idempotent.
- These changes are pushed on `feature/modules-7-10-hardening`; tests have not yet been run and the branch is not merged.


## Current implementation update — 31 December 2026

- **Module 6:** PR #10 is merged into `master`; it is no longer an open/in-progress PR. Customer account eligibility, active same-branch slot and delivery-area checks, pincode serviceability and duplicate same-status history protection are part of the merged baseline.
- **Modules 7–10:** PR #11 remains open as a draft on `feature/modules-7-10-hardening`, now based directly on `master`. It is not merged and no full test run is claimed for this branch.
- Subscription creation validates start/end dates, active same-branch delivery slot, active serviceable delivery area, pincode coverage and weekday configuration. Pause/skip date validation is in place.
- Billing hardening now locks payment rows during refunds, enforces cumulative successful-refund limits, rejects idempotency-key reuse with a different payment payload, and prevents duplicate non-void invoices for the same customer and billing period. A Flyway migration adds the invoice-period and delivery-run uniqueness guards.
- Dashboard summary and alert queries now use date-, branch-, status- and shortage-scoped repository queries instead of scanning all orders/subscriptions/stops for those calculations.

These changes are implementation progress only. They still require compilation, automated tests and PostgreSQL migration/integration verification.


### Additional hardening progress
- Added effective-dated subscription item changes through `POST /api/v1/customer/subscriptions/{id}/items`. Existing item versions are closed the day before the new effective date; historical order generation can continue using the prior version.
- Delivery run generation now takes a PostgreSQL transaction-scoped advisory lock for the branch/date/slot key, with the Flyway unique index as a final duplicate-run guard.
- Added GitHub Actions Maven CI using Java 17 and a PostgreSQL 16 service for pull requests targeting `master`. The workflow has been added but its first run has not yet been verified.


### Customer order idempotency
- Customer order creation now requires the `Idempotency-Key` request header.
- The backend stores a unique key and SHA-256 request fingerprint with the order. Repeating the same request returns the existing order; reusing the key for a different customer or payload returns a conflict.
- Database uniqueness protects concurrent duplicate submissions; database constraint violations are mapped to HTTP 409 so a client can retry and retrieve the committed order.
- Flyway V16 adds the idempotency columns and unique index. Existing internal admin/subscription order creation remains compatible and does not require a customer idempotency key.


### Compilation feedback fix
The first local Maven compile reported two missing Spring Data repository methods. Fixed by aligning the invoice duplicate-check call with `existsByCustomerUserIdAndPeriodFromAndPeriodToAndStatusNot(...)` and adding `countByStatus(...)` to `SubscriptionRepository`. Awaiting a fresh local test run.


## Authentication HTTP response hardening — 31 December 2026

- Configured a JSON `AuthenticationEntryPoint` so requests without a valid authenticated principal return HTTP 401 with the standard `ApiError` response and `UNAUTHORIZED` code.
- Configured a JSON `AccessDeniedHandler` so authenticated requests lacking the required role/authority return HTTP 403 with the standard `ApiError` response and `FORBIDDEN` code.
- Added Spring Boot/MockMvc integration tests for unauthenticated access to `/api/v1/auth/me` and a CUSTOMER attempting an admin report endpoint.
- Direct commit to `master`; tests have not yet been executed against this commit. Verify locally and through GitHub Actions before considering this check complete.


## DairyOS web frontend foundation — 31 December 2026

- Created `frontend/` inside this backend repository on branch `feature/dairyos-frontend-foundation`.
- Added a React 18 + Vite + TypeScript application foundation with Tailwind CSS v4, Framer Motion, GSAP, Three.js / React Three Fiber, Drei, TanStack Query, Axios, React Router, Recharts and Lucide.
- Added the immersive dark emerald login experience with a Three.js animated scene, responsive layout, reduced-motion CSS fallback and accessible form controls.
- Added API client wiring for `VITE_API_BASE_URL` (defaults to `http://localhost:8081`), login via `POST /api/v1/auth/login`, current-user lookup via `GET /api/v1/auth/me`, logout and refresh-token rotation.
- Added a role-aware session display and initial responsive admin workspace shell. The dashboard reads live summary and alert data from `/api/v1/admin/reports/summary` and `/api/v1/admin/reports/alerts`.
- Orders, subscriptions, inventory, customers, deliveries, branches and settings currently have navigation placeholders only; their screens and API workflows are not implemented yet.
- This is an initial scaffold, not a completed frontend. Dependencies have not been installed and no local TypeScript build, browser test or end-to-end API verification has been run. Verify the auth response shape and CORS settings locally before treating integration as complete.


## DairyOS Orders and Subscriptions frontend — 31 December 2026

- Replaced the Orders placeholder with a real API-backed order register using `GET /api/v1/admin/orders`, status filtering/search, order detail drawer (`GET /api/v1/admin/orders/{id}`), audit history (`GET /api/v1/admin/orders/{id}/history`), status updates (`PATCH /api/v1/admin/orders/{id}/status`) and cancellation (`POST /api/v1/admin/orders/{id}/cancel`).
- Order actions are exposed only when the signed-in user has `ORDER_WRITE` or an OWNER/ADMIN role; the backend remains authoritative for all role, permission and branch checks and for valid state transitions.
- Replaced the Subscriptions placeholder with an API-backed subscription register (`GET /api/v1/admin/subscriptions`), job-run history (`GET /api/v1/admin/subscriptions/job-runs`) and date-based order generation (`POST /api/v1/admin/subscriptions/generate-orders`). Job-run controls are shown only to OWNER/ADMIN roles, matching the controller.
- Added loading, empty, error, retry, responsive table, detail, audit and mutation feedback states. No placeholder or fabricated business records are used in these two modules.
- Frontend implementation has been committed to the feature branch; install/build and live API verification are still pending.


## DairyOS admin API integration foundation — 31 December 2026

- Added `frontend/src/lib/adminApi.ts` as the typed endpoint layer for the admin web workspace. It maps dashboard, orders, subscriptions, catalogue/categories/variants/pricing, customers/addresses, branches/settings/areas/slots/failure reasons, inventory stock/transactions/reservations/alerts/transfers/returns, delivery runs, staff, delivery partners/activation, suppliers, purchases/supplier payments, and billing/payments/refunds/ledger/invoices.
- Added a reusable live-data admin module workspace with backend-connected list/create workflows for products, inventory, customers, branches, operating settings, delivery runs, staff, delivery partners, suppliers, purchases and finance. Added detail fetches for supported resources, live loading/error/empty states, search and retry.
- Replaced the corresponding navigation placeholders with the new API-backed module routes and expanded navigation for staff, delivery partners, suppliers, purchases and finance.
- Added dynamic forms based on the request DTOs for the implemented create flows. Complex nested purchase/partner payloads use JSON input; no dummy records are injected.
- This is an integration foundation, not yet proof that every endpoint has a complete polished UI action. The remaining-work document tracks endpoint-level UI coverage, TypeScript build and live backend verification. Customer self-service and delivery-partner app endpoints remain outside the admin web application by design.


## DairyOS frontend visual and interaction refinement — 31 December 2026

- Added a lightweight emerald particle-ray canvas to the login experience behind the existing Three.js centerpiece. It scales particle density to viewport size, caps device-pixel ratio, and renders a static reduced-motion version.
- Replaced the decorative top-bar search with a navigation-page filter and Ctrl/Cmd+K focus shortcut; Escape clears the filter.
- Removed the nonfunctional notification control and misleading hardcoded “all services online” claim from the workspace shell.
- This is a visual/interaction refinement only. It does not complete remaining module workflows or prove API integration. Run the production build and browser checks locally before merging.


## DairyOS frontend audit and bug fixes — 31 December 2026

- Fixed the Frontend CI setup: removed npm caching configured against a missing `frontend/package-lock.json`, so dependency installation can start. Added a flat ESLint configuration and made lint part of Frontend CI.
- Fixed duplicate `canCreate` properties in the admin module configuration that caused TypeScript TS1117 build failures.
- Added role-based visibility and route guards for Categories and Suppliers, whose backend controllers are OWNER/ADMIN-only. Restricted Branch creation to OWNER/ADMIN in the UI.
- Corrected Orders action visibility to require the backend's `ORDER_WRITE` authority rather than assuming OWNER/ADMIN roles always grant it.
- Guarded the Subscriptions refresh action so Branch Managers do not call the OWNER/ADMIN-only job-run endpoint.
- Hardened refresh-token rotation with a shared in-flight refresh request and a stale-401 check; current-user requests can refresh expired access tokens while login/refresh/logout/OTP endpoints do not recursively refresh.
- Clear React Query's cached user data on session expiry and clear the cache on sign-out, even if the logout network call fails.
- Fixed dashboard sales fallback so a failed summary does not display a fabricated ₹0; removed an inert date selector.
- Fixed delivery date defaults to use the browser's local date. Added numeric form validation, a WebGL fallback, reduced-motion handling for the 3D scene, and canvas resizing/pointer/click interaction for the particle background.
- Frontend CI run #45 passed ESLint and the TypeScript/Vite production build at frontend source commit `ac0d00a`. Later commits updated only project documentation; the frontend source in the passing run matches the current branch.

- Replaced static “LIVE” indicators with actual loading/error/success states in the dashboard, Orders, Subscriptions and generic admin modules; removed an unverified “256-bit secure session” claim from the login screen.


Frontend logout redirect-loop fix — 31 December 2026

- Fixed a logout/session-state bug in `App.tsx`: sign-out now clears the in-memory authenticated user as well as the token storage, React Query cache and route state.
- `AppShell` dispatches a centralized `dairyos:logout` event after attempting server logout; the app-level listener clears session state and navigates to `/login`.
- The same app-level session termination handler is used for refresh-token failure (`dairyos:unauthorized`).
- Committed on `feature/dairyos-frontend-foundation`. Local build, browser logout/login regression test and live API verification are still required; do not mark the fix verified until those pass.


## Delivery Partners frontend — 31 December 2026

A dedicated React Delivery Partners workspace has been added on `feature/dairyos-frontend-foundation`. It replaces the generic admin CRUD screen with a searchable, paginated partner roster, branch/status filters, account and operational status visibility, partner detail drawer, profile editing, branch transfer (OWNER/ADMIN only), delivery-area assignment, status updates and activation OTP resend. The create flow loads branches and branch-specific delivery areas from the backend and submits the documented create DTO. The UI uses live API data only; backend role, permission and branch checks remain authoritative. Build and end-to-end verification are still required after pulling the branch.


## Delivery-partner roster sorting fix — 31 December 2026

The admin Delivery Partners screen now requests sorting by `user.fullName` rather than `fullName`. A delivery partner's display name is stored on the associated `User` entity; `DeliveryPartner` has no `fullName` attribute. The previous root-entity sort generated invalid JPQL (`dp.fullName`) and caused the roster endpoint to fail after authentication had succeeded. The source change is committed; local API verification and a Maven/frontend build remain pending.


## Delivery-partner search null-parameter regression fix — 31 December 2026

The delivery-partner roster search now normalizes a missing or blank search term to an empty string and the JPQL predicate checks for an empty string instead of testing a nullable String parameter with `:search is null`. This keeps the parameter typed as text in PostgreSQL and prevents Hibernate/PostgreSQL from treating a null search bind as `bytea`, which caused `function lower(bytea) does not exist`. Search terms continue to match partner name, phone, email, vehicle number and license number. Run Maven tests and verify the authenticated list endpoint with no search term and with a non-empty search term before marking this regression verified.


## Frontend audit — delivery-partner branch transfer and coverage — 31 December 2026

Fixed a stale-branch state bug in the Delivery Partners drawer. After transferring a partner, the selected row previously retained the old branch ID and the delivery-area query could continue loading areas for the old branch. The transfer success handler now updates the selected partner's branch identity and clears its old area draft; the area query follows the refreshed detail branch. Partner roster status cards are also explicitly labeled as current-page counts so they are not mistaken for global totals. Frontend CI (lint and production build) and Maven CI both passed on commit `e77e7d5f18266a0afbc615cf276c0ed3ae5b9ca0`. Live browser verification of transfer and area reassignment remains pending.


## Frontend authorization guard — admin portal role boundary — 31 December 2026

The authenticated workspace route now verifies the signed-in user's role before rendering the DairyOS admin shell. Only OWNER, ADMIN and BRANCH_MANAGER roles can enter this portal; other authenticated account types receive an explicit access-restricted screen and can securely sign out. This prevents non-admin accounts from being shown admin navigation and pages that would otherwise fail against role-protected admin APIs. Browser verification with each account role remains pending.


## Staff-list PostgreSQL null-search binding fix — 31 December 2026

The staff admin list previously passed Java `null` for an absent/blank search term and used `:search is null` in JPQL. This has the same Hibernate/PostgreSQL null-parameter inference risk already corrected in the delivery-partner search: PostgreSQL may infer the null string parameter as `bytea` when used with `lower(concat(...))`, causing a database query failure. The staff service now normalizes an absent search term to an empty String, and the repository uses `:search = ''` as the no-search branch. Non-empty terms continue searching the linked user's name, phone and email. Run Maven tests and verify the authenticated staff list against PostgreSQL before marking this regression as verified.


## Staff search PostgreSQL parameter typing — follow-up fix

The first blank-string change did not eliminate PostgreSQL's `lower(bytea)` error because Hibernate still generated a concatenation expression around the bound search parameter. The staff search now lowercases the search text in Java and passes a complete `%term%` pattern as one non-null String parameter. JPQL compares each lowercased database field directly with `:searchPattern`; it no longer applies SQL `lower()` or concatenation to the bound parameter. Empty search uses an empty string and bypasses text matching. Rebuild/restart the backend after pulling this commit, then verify the staff list against PostgreSQL.


## Delivery-partner search PostgreSQL parameter typing — follow-up fix — 31 December 2026

The first blank-string workaround did not fully resolve PostgreSQL's `lower(bytea)` error: Hibernate still generated SQL concatenation and `lower()` around the bound search parameter. The delivery-partner list now normalizes the search term to lowercase in Java and passes one complete non-null `%term%` pattern. JPQL compares lowercased user/profile columns directly with `:searchPattern`, including email, vehicle number and license number. Empty search uses an empty string and bypasses text matching. Rebuild/restart the backend and verify the authenticated delivery-partner list against PostgreSQL; do not mark it verified until that request and the Maven suite pass.


## Delivery-partner pagination and sorting query fix — 31 December 2026

The delivery-partner list query no longer joins the many-to-many `areas` collection or uses `SELECT DISTINCT`. Area filtering is expressed as a correlated `EXISTS` subquery, preventing duplicate root rows while allowing PostgreSQL to sort the paginated results by the associated user's `fullName`. Run the Maven suite and verify list requests with and without an area filter against PostgreSQL before marking this regression verified.

## Delivery-partner mobile number input normalization — 31 December 2026

The Delivery Partners create form accepts a 10-digit Indian mobile number and common pasted variants with a `+91` country prefix or leading `0`. It strips formatting, normalizes the value to the backend's 10-digit representation, and validates that the normalized number begins with 6–9. The frontend submits only the normalized 10-digit value. Verify plain 10-digit, `+91`-prefixed and `0`-prefixed inputs against the backend, including rejection of invalid lengths and prefixes.

## Delivery partner area assignment collection fix — 31 December 2026

`DeliveryPartnerService.updateAreas` now mutates the managed Hibernate areas collection in place (`clear` then `addAll`) instead of replacing it with a potentially immutable `Set.of()` result. Empty area resolution returns a mutable set. This avoids Hibernate merge attempting to clear an immutable Java collection during repository save. Verify assigning one or more areas and clearing all assigned areas; confirm the join table and response are correct.

### Mobile integration — current increment
Customer and delivery Expo apps now include SecureStore token persistence, serialized refresh-token rotation, role-aware login, customer OTP, live catalog/orders/subscriptions/profile/address/invoice reads, and delivery attendance/run/stop reads and actions. Mobile UI uses shared premium green cards, loading and retry states. Local API URL must be configured with the LAN IP. SDK 58 dependency alignment, order/subscription creation forms, address editing, wallet transaction detail, proof/cash/failure forms, delivery history and device testing remain open. Do not claim production readiness until typecheck and real-device end-to-end tests pass.


## Customer mobile app catalogue and address-management increment — 31 December 2026

- Reworked the customer catalogue screen to call the verified `GET /api/v1/customer/catalog/products` contract, validate the returned list shape, display product details and variants/prices/availability, and show loading, empty, retry and API-error states.
- Implemented customer address list/create/update/default/delete flows against the verified `CustomerSelfController` routes: GET/POST/PUT `/api/v1/customer/addresses`, PATCH `/{id}/default`, DELETE `/{id}`.
- Address form fields follow the backend `AddressRequest` DTO: label, line1, optional line2/landmark, city, six-digit pincode, optional contact name/phone, and isDefault. Optional deliveryAreaId and coordinates are omitted unless a future location-selection flow supplies them.
- Added an Addresses tab to customer navigation.
- Changes committed to `feature/dairyos-mobile-apps`. TypeScript check, Expo bundle, and live-device/API acceptance tests have not yet been run; do not call this increment verified until those checks pass.


### Mobile API URL configuration correction

Both mobile `.env.example` files now include the `/api/v1` context path because the Axios client appends controller-relative paths such as `/customer/catalog/products` and `/customer/addresses`. For a physical Android device, replace the emulator host with the laptop's LAN IPv4 address while retaining port 8081 and `/api/v1`. The address screen is mounted directly under the pathless customer tabs group (there is no duplicate root-level address route).

## Delivery-partner mobile OTP login — implementation added (31 December 2026)

- Added dedicated `DELIVERY_LOGIN` OTP purpose and `/api/v1/auth/delivery/otp/request` + `/api/v1/auth/delivery/otp/verify` endpoints.
- Backend only issues delivery login OTPs to an existing ACTIVE `UserType.DELIVERY` account with the `DELIVERY_PARTNER` role; this flow cannot create accounts.
- OTPs are hashed, expire after five minutes, allow up to five verification attempts, and request throttling uses the existing three-per-ten-minute limit.
- Successful verification issues the standard MOBILE access/refresh token pair. Failed OTP attempts are persisted.
- Delivery Expo app now requests and verifies OTP rather than asking for a password.
- SMS remains the existing development mock (OTP logged by backend); real SMS provider integration and backend/mobile tests are still pending. Do not treat this as production-ready until verified.
- Added a delivery-app root entry route (`app/index.tsx`) so cold launches route to the login screen when no access token exists, or the tabs when a session exists.


## Delivery OTP public security routes — 31 December 2026

Confirmed and fixed the Spring Security authorization gap: `/api/v1/auth/delivery/otp/**` is now included in the existing public authentication matcher alongside customer OTP routes. This permits only the OTP request/verify HTTP routes to pass the URL authorization layer without an existing JWT; delivery account eligibility and OTP verification remain enforced by `AuthService`. All other routes continue to use the existing role rules and `.anyRequest().authenticated()`. Restart the backend and verify request + verify endpoints; run `./mvnw test` (or `mvnw.cmd test` on Windows).

## Delivery-partner activation resend authorization alignment — 31 December 2026

The backend intentionally restricts `POST /api/v1/admin/accounts/{id}/activation/resend` to OWNER and ADMIN via `@PreAuthorize`; BRANCH_MANAGER is not authorized for this account-level operation. The Delivery Partners UI now shows the Resend activation OTP action only to OWNER/ADMIN, matching the backend policy. This is a presentation guard only; backend authorization remains authoritative. Verify with OWNER/ADMIN (button visible and request succeeds) and BRANCH_MANAGER (button hidden; direct API request remains forbidden).


## Delivery partner self-service account activation — 31 December 2026

The delivery app has a first-time activation path separate from login. The public `POST /api/v1/auth/activation/request-otp` endpoint accepts the registered phone number and permits only pending/inactive DELIVERY accounts through the existing eligibility checks. A valid activation OTP immediately changes the delivery account to ACTIVE/ACTIVATED; the delivery partner does not set a password. The existing `POST /api/v1/auth/delivery/otp/request` and `/verify` remain login-only and require an active delivery partner. STAFF accounts retain the separate activation-token/password-setup flow. Activation OTP delivery remains a development mock printed in the backend console; real SMS integration and end-to-end tests are outstanding.


## Delivery partner activation — OTP-only completion — 31 December 2026

The delivery partner first-time activation journey is now passwordless. Staff activation is unchanged and continues to use the activation token and password-setup step. The partner enters the registered mobile number, requests an ACTIVATION-purpose OTP, and submits it to `POST /api/v1/auth/activation/verify-otp`. Successful verification directly changes the user to ACTIVE/ACTIVATED and consumes the OTP. The endpoint returns HTTP 204; no activation token or password setup is involved for delivery partners; STAFF activation retains its existing password setup. The app then returns the partner to normal delivery login, which uses the separate DELIVERY_LOGIN OTP purpose and issues the standard MOBILE access/refresh tokens only for an active DELIVERY user with the DELIVERY_PARTNER role. The account remains without a password hash; password-based login is not part of the delivery-partner mobile journey.

Verification is still required: run the Maven test suite, delivery-app TypeScript typecheck and Expo build, then test activation and subsequent OTP login against a pending delivery-partner account. The SMS sender remains a development mock that logs OTPs in the backend console.


## PostgreSQL delivery-login OTP constraint fix — 31 December 2026

Added Flyway migration `V17__allow_delivery_login_otp_purpose.sql`. The earlier `V12` migration narrowed the `otp_requests_purpose_check` constraint to LOGIN, RESET and ACTIVATION, while the Java `OtpPurpose` enum and delivery login service also use DELIVERY_LOGIN. V17 recreates the constraint with all four supported values: LOGIN, DELIVERY_LOGIN, RESET and ACTIVATION. This resolves SQLState 23514 when the backend inserts a delivery login OTP. The migration must be applied by Flyway on backend startup; verify the Flyway log and retry delivery OTP login. No existing OTP rows are changed.

## Delivery mobile OTP completion — 31 December 2026

- Updated the delivery run screen to expose the 4-digit customer OTP input for OTP-protected stops and submit it in the backend `CompleteStopRequest` when confirming delivery.
- The screen now shows start/complete actions according to the stop state and displays API errors to the delivery partner.
- This is a code change only. TypeScript validation, backend/API verification and physical-device testing are still pending; do not treat the delivery workflow as fully accepted.


## Customer ordering workflow implementation — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`:
- Added a secure persistent customer cart keyed by product variant, with add-to-cart and quantity increment/decrement/removal.
- Connected the product catalogue variant cards to the cart and added customer home/cart navigation.
- Added authenticated `GET /api/v1/customer/delivery-options`, deriving the branch from the signed-in customer and returning only that branch's active delivery areas and delivery slots. It does not accept a client-supplied branch ID.
- Customer address create/edit now requires selecting an active delivery area whose configured pincode list contains the entered pincode.
- Added checkout for a saved address, delivery date, active slot and cart variants. It submits the backend's `PlaceOrderRequest` shape with the required `Idempotency-Key` header; prices, tax, stock reservation, cutoff and final totals remain server-authoritative.
- Reworked order history to display item lines, totals, payment state and delivery status, and to cancel SCHEDULED orders with a refresh after success.

**Verification is pending:** run `npm install` and `npm run typecheck` in `customer-app`; run `.\\mvnw.cmd test`; start PostgreSQL/backend and verify delivery options, address area/pincode validation, cart persistence, successful order creation, duplicate retry idempotency, stock-shortage rejection, cutoff rejection, order history and cancellation on an Android device. This is not yet a production-ready customer app. Online payment initiation/webhooks, subscription creation and management forms, wallet transaction UI, richer profile editing, and complete device/E2E verification remain outstanding. The checkout intentionally does not pretend to collect online payments; it uses the customer's configured billing mode.


## Customer mobile profile editing — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`:
- Replaced the read-only customer profile card with a profile screen that loads the authenticated customer's details from `GET /api/v1/customer/me`.
- Added edit/save/discard interactions for full name and optional email using the existing `PUT /api/v1/customer/me` contract. Phone number remains read-only because the self-service update DTO does not allow changing it.
- Added client-side required-name and optional-email validation, save/loading states, API error display, refresh, address/wallet navigation and sign-out.

Verification remains pending: run customer-app TypeScript typecheck and Expo bundle; verify profile read/update, invalid email rejection, persistence after app restart, and read-only phone behavior with a CUSTOMER account on Android.


## Customer mobile billing overview — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`:
- Replaced the invoice-only placeholder with a customer billing screen backed by the existing `GET /api/v1/customer/wallet`, `GET /api/v1/customer/transactions` and `GET /api/v1/customer/invoices` endpoints.
- Displays account balance, outstanding dues and wallet credit using the backend's signed-balance semantics (positive means dues; negative means credit).
- Displays ledger activity and invoice metadata, totals, due dates and line items with loading, retry, empty and error states.
- This is a read-only customer billing view. It does not add wallet top-up, payment collection or an online payment gateway.

Verification pending: TypeScript typecheck, Expo bundle, and live CUSTOMER API/device checks for wallet summary, transactions, invoice detail rendering, empty states and API failures.


## Customer mobile subscription management — implementation added, verification pending

Implemented on `feature/dairyos-mobile-apps` in `customer-app/app/(tabs)/subscriptions.tsx`:
- Replaced the read-only subscription list with an API-backed creation and management workflow.
- Loads the signed-in customer's subscriptions, saved addresses, active delivery slots and catalogue together; offers only active/serviceable saved addresses and available variants from products marked subscribable.
- Creates subscriptions using the backend `CreateSubscriptionRequest` contract: address, slot, DAILY / ALTERNATE_DAYS / WEEKDAYS schedule, weekday selection, start/end dates and initial variant quantity.
- Adds pause with optional end date, resume, skip-date with optional reason, effective-dated item quantity/variant changes, and cancellation using the existing customer endpoints.
- Adds date/quantity validation, confirmation for cancellation, loading/retry/empty states and refresh after mutations. The backend remains authoritative for ownership, serviceability, cutoffs, item eligibility and schedule validation.
- No SMS gateway or online payment gateway was introduced.

Verification pending: run `npm run typecheck` and `npx expo export --platform android` in `customer-app`; test create, DAILY/ALTERNATE_DAYS/WEEKDAYS schedules, pause/resume, skip, effective-dated item changes, cancel, API validation failures and refresh on a physical Android device. Confirm date handling against Asia/Kolkata business time.


## Delivery partner mobile run execution and history — implementation added, verification pending

Implemented on feature/dairyos-mobile-apps:
- Added partner-owned past-run history through GET /api/v1/delivery/runs/history, scoped to the authenticated delivery partner and dates before the current Asia/Kolkata business date.
- Added a run detail screen loading the partner-owned run and pick list, showing ordered stops, address snapshots, order totals and cash expectations.
- Added run start, stop start, OTP-based delivery completion, failure recording with configured failure-reason ID and optional note, cash collection and PHOTO proof metadata recording using an existing HTTPS URL.
- Backend ownership, OTP and state-transition checks remain authoritative. The proof form records a URL; it does not upload a file or claim object-storage integration.

Verification pending: run backend tests and delivery-app typecheck/Android Expo export; verify history date scoping, partner ownership, state transitions, OTP validation, failure reason IDs, COD collection, proof metadata and stop outcomes on Android. No SMS or online payment gateway was added.


## Delivery partner operational completion increment — implemented, verification pending

- Added authenticated `GET /api/v1/delivery/failure-reasons`, returning only active configured failure reasons with photo/reschedule metadata. Delivery app now lets the partner select a configured reason instead of typing an arbitrary database ID.
- Extended stop response with payment mode so the app can expose COD cash collection after delivery (the backend requires the exact order total and a delivered COD stop).
- Corrected run lifecycle controls: a partner can start only a `LOADED` run. `PLANNED`/`ASSIGNED` runs clearly tell the partner to wait for admin assignment/dispatch. Stops can be managed only while the run is `IN_PROGRESS`.
- Improved partner home dashboard with attendance, today's run counts, resolved-stop progress, COD expectation and shortcuts to assignments/history.
- Run closing/reconciliation already exists in the admin backend (`POST /api/v1/admin/delivery-runs/{id}/close`): it requires all stops resolved and COD collections recorded before recording cash deposited and closing the run. It remains an admin operation, not a partner self-close action.
- Remaining delivery gaps: actual photo/signature file upload/storage (current proof API accepts an HTTPS storage URL), partial delivery/returns and end-to-end device/API testing. No SMS gateway or online payment gateway is in scope.

## Admin delivery operations and cash reconciliation — 31 December 2026

- Added a dedicated admin Delivery Runs screen instead of the generic register placeholder.
- The screen reads branch/date-scoped runs, opens run details and pick lists, generates runs, assigns a delivery partner, dispatches loaded runs and closes IN_PROGRESS runs with the actual cash deposited.
- Cash expected, deposited and variance are shown from the backend run response; backend state, permission, branch and COD-collection guards remain authoritative.
- Uses the existing `/api/v1/admin/delivery-runs` API. No new backend endpoint or payment gateway was introduced.
- Verification remains pending: install frontend dependencies, run `npm run build`, then test generation → assignment → dispatch → partner stop resolution → COD collection → admin close against PostgreSQL-backed API data.

## Admin inventory operations screen — 31 December 2026

- Replaced the generic Inventory route with a dedicated API-backed inventory workspace.
- Added stock balance, transaction ledger, active reservation, low-stock and seven-day expiry views with branch filters.
- Added permission-gated stock adjustment-in/out submission with required branch, variant, positive quantity and audit reason.
- Uses existing inventory APIs; stock changes remain server-validated and ledger-backed. Opening stock, wastage and inter-branch transfer lifecycle are still available through backend APIs but do not yet have dedicated controls in this screen.
- Verification pending: `npm run build` and live PostgreSQL-backed tests for branch scoping, all read views and stock adjustment permissions/validation.


## Customer and delivery app visual refresh — 31 December 2026

- Refreshed the shared mobile page, card, button, field and login presentation in both Expo apps with distinct premium dark glassmorphism themes (customer: deep botanical green/mint; delivery: midnight navy/electric mint).
- Added layered ambient background glows, translucent bordered surfaces, stronger typography, rounded controls, pressed states and improved spacing.
- Replaced both tab bars with compact icon-led translucent navigation and clearer active states.
- Redesigned the customer landing dashboard and delivery shift dashboard while preserving their existing routes, API calls, attendance actions and navigation.
- Extended the glass palette to the customer catalogue and order history, and to delivery runs, run detail/stop actions and delivery history. All existing API calls, forms, validations and business actions were retained. Cart, checkout, subscriptions, addresses, billing and some profile surfaces still need a full visual pass. Run `npm run typecheck` in each app and verify on Android before treating the refresh as verified. No screenshot/device test is recorded.


## Delivery profile and history update — 31 December 2026

Delivery profile visual polish: added account card, registered phone display, sign-out confirmation and loading feedback. Delivery history backend now includes today and earlier runs.


## Unified validation workflow

Added `.github/workflows/dairyos-validation.yml` on the mobile feature branch. It runs Java 21 Maven tests, admin frontend build, and separate customer/delivery TypeScript and Android Expo export jobs. The mobile export uses a placeholder API URL for bundling only; it does not verify live API behavior. Dependency installation uses npm install because lockfile availability has not been verified. Workflow results are pending; no pass is claimed.


## Delivery navigation and initial stock entry

Delivery run details now offer a maps navigation action using the stop address and reliable pull-to-refresh state. Admin inventory supports an initial-stock workflow using the existing ADJUSTMENT_IN API with an Opening stock audit reason. This is a ledger adjustment, not a dedicated opening-stock API. CI and device verification are pending.


## Customer cart address and delivery-slot selection fix — 31 December 2026

- Updated `customer-app/app/cart.tsx` so the local SecureStore cart is loaded and rendered independently of address and delivery-options API requests. A failure in either request no longer prevents cart items from appearing.
- Address and delivery-slot requests now settle independently and surface their own error details. Available results remain usable even if the other endpoint fails.
- Address and slot choices now use explicit radio-style selected indicators, numeric ID comparisons and accessibility radio state; slot times are rendered as `HH:mm` even when the API returns seconds.
- Checkout continues to require a saved address with a delivery area and an active slot; no branch or slot is fabricated on the client.
- **Verification pending:** run `npm run typecheck` in `customer-app`, restart the Expo app, and verify the authenticated `/customer/addresses` and `/customer/delivery-options` responses plus selecting an address and slot on device. If no slots are returned, configure an ACTIVE delivery slot for the customer's branch in Admin.


## Admin delivery-slot management and PostgreSQL test fixtures — 1 January 2027

- Added a dedicated Admin Delivery slots navigation item and /delivery-slots route, backed by the existing authenticated branch and delivery-slot APIs.
- The screen selects an authorized branch, lists active and inactive slots, creates and edits delivery windows, and deactivates active slots. It exposes start/end times, order cutoff time and cutoff days before; backend authorization and validation remain authoritative.
- Added scripts/seed_delivery_test_data.sql, a repeat-safe fixture script that creates two active test delivery areas (pincodes 400001 and 400002) and three active delivery slots (morning, midday and evening) for every ACTIVE branch. Existing branches and customers are not rewritten. Use one of the test pincodes when creating a customer address.
- Existing sample catalogue fixtures are in scripts/seed_sample_catalog.sql; this delivery fixture complements them. A customer account must already exist and belong to an active branch to complete the customer checkout test.
- Verification pending: run npm run build in frontend, apply the delivery fixture to dairy_db, then verify slot CRUD as OWNER/ADMIN/BRANCH_MANAGER and customer delivery-options/address/checkout with a customer attached to the same branch. No local build, API or Android test is claimed from this change.


## Repeat-safe development test-data bootstrap — 1 January 2027

- Added \`scripts/seed_full_test_data.sql\` on \`feature/dairyos-mobile-apps\`.
- The script runs the existing sample catalogue and delivery-area/slot fixtures, then tops up every ACTIVE product variant at every ACTIVE branch to at least 100 available units.
- Stock additions create expiry batches for expiry-tracked products, update \`stock_balances\`, and append matching \`OPENING\` rows to \`inventory_transactions\`. Only the missing quantity is added; reruns do not repeatedly add another 100 units.
- It does not create fake login accounts or fabricate orders, payments, subscriptions, delivery runs, invoices or attendance. Those records must be created through the corresponding app/API workflows so authentication, inventory reservation, ledger and lifecycle rules remain valid.
- Verification is pending until the user runs the script against the local \`dairy_db\` and checks the final stock summary. This is development-only seed data, not production data.


## Frontend visual-system audit and corrections — 1 January 2027

A source-level visual audit covered the React admin portal and the shared/navigation and representative screens of both Expo apps.

- Admin: retained the existing DM Sans body / Manrope heading pairing and dark forest-green brand. Increased the base and common navigation, page heading, table, form and metadata type scales; added a minimum readable size for dense page controls, more consistent content spacing, mobile filter/table behavior and visible keyboard focus treatment. Corrected two malformed hex color values in the stylesheet.
- Customer app: standardized the previously mixed light and dark cart, address and subscription screens to the established dark-green customer theme, matching the home, catalogue, order and tab-navigation surfaces.
- Customer and delivery apps: corrected Android status-bar icon contrast to light icons on their dark screen backgrounds.
- Delivery partner app: retained its distinct dark-navy field-operations theme; its shared components and tab navigation already use that palette consistently.
- Scope is presentation only; API routes, authentication, checkout rules, stock rules and delivery workflows were not intentionally changed.
- **Verification pending:** run the admin production build and lint, both Expo TypeScript checks, and inspect all routes on desktop, narrow mobile and a physical Android device. This was a source review, not a browser screenshot or device visual QA; no build or device pass is claimed.


## Delivery scheduling and readable admin details — 1 January 2027

- Reworked the Delivery Runs admin screen to load active branches, branch delivery slots, service areas and delivery partners from their admin APIs. Scheduling now uses selectors and a date picker instead of requiring staff to type numeric database IDs.
- Added readable branch/slot/area/partner labels, active + activated partner filtering for assignment, generation feedback, empty-state guidance and clearer run detail sections (pick list, stops, COD and actions).
- Replaced generic admin record-detail JSON dumps with labeled, human-readable field/value rows, including readable nested arrays/objects.
- The existing backend endpoints remain the source of truth for generation, assignment, dispatch and close. No backend service or endpoint contract was changed in this UI pass.
- **Verification pending:** admin build/lint and live API workflow testing are still required. In particular, verify backend-generated run status, eligible scheduled orders, assignment permissions and branch/area partner eligibility against a running PostgreSQL database. No successful run generation or partner assignment is claimed yet.

- Confirmed the backend creates new runs in `PLANNED` state and permits partner assignment from `PLANNED` or `ASSIGNED`; corrected the admin action visibility so a newly generated, unassigned run immediately offers partner assignment.

## Admin frontend TypeScript build cleanup — 1 January 2027

- Removed three unused imports (`useMemo`, `MapPin`, `Clock3`) from `frontend/src/pages/DeliveryRunsPage.tsx`, which TypeScript reported under `noUnusedLocals` during `npm run build`.
- Source fix committed; rerun `npm run build` from `frontend/` to verify the complete TypeScript and Vite production build. No successful build is claimed yet.


## Delivery authorization correction — 1 January 2027

- Added Flyway migration `V18__grant_delivery_manage_to_branch_manager.sql` to grant `DELIVERY_MANAGE` to the existing `BRANCH_MANAGER` role. This aligns the role-level access allowed by `DeliveryAdminController` with its method-level authority requirement for delivery-run generation and other delivery management actions.
- The migration is repeat-safe and does not grant delivery management to unrelated roles or bypass backend authorization.
- Verification pending: restart the backend so Flyway applies V18, sign out and sign in again to obtain a JWT with refreshed role permissions, then retry delivery-run generation. Confirm `/api/v1/auth/me` through an authenticated API request. No local migration or end-to-end test is claimed.


## Delivery-run generation diagnostics — 1 January 2027

- Updated `DeliveryAllocationService.generateRuns` to stop returning an empty list as if generation succeeded when no orders qualify. It now reports counts for branch/date matches, selected-slot matches, SCHEDULED orders, missing delivery-area assignments and orders already attached to a run.
- Run generation still requires at least one eligible order; it does not fabricate orders or silently assign an address to a delivery area. Customer/admin order creation and address serviceability remain the source of truth.
- Verification pending: pull the commit, restart the backend, generate a run for a branch/date/slot containing a valid SCHEDULED order, and confirm the response creates runs. No local DB/API test is claimed.

## Delivery partner assigned-run visibility (2027-01-01)
- Added authenticated `GET /api/v1/delivery/runs/assigned`, scoped to the logged-in delivery partner and returning their `ASSIGNED`, `LOADED`, and `IN_PROGRESS` runs across delivery dates.
- Delivery app Home and Runs screens now use this active-assignment endpoint instead of only querying today's date. This prevents a valid assignment from being hidden by a date/time-zone mismatch.
- Existing `/runs/today` and `/runs/history` endpoints remain available. The app still requires the partner to sign in with the account that Admin assigned.
- Verification: source changes committed; local Maven/Expo builds and live-device API verification remain pending.


## Delivery assigned-runs route conflict fix — 1 January 2027

- The Delivery Partner app previously called `GET /api/v1/delivery/runs/assigned`. The running Spring MVC instance resolved the single-segment `assigned` suffix as the `{id}` path variable on `/runs/{id}`, then failed converting the string `assigned` to `Long`.
- Changed the authenticated assigned-runs endpoint to `GET /api/v1/delivery/runs/assigned/list`, which cannot collide with the one-segment numeric run-detail route.
- Updated both Delivery App Home and Runs screens to call the new endpoint. The endpoint continues to scope results to the authenticated delivery partner and returns ASSIGNED, LOADED and IN_PROGRESS runs.
- Verification pending: pull the branch, restart Spring Boot and Expo with cache cleared, sign in as the assigned partner, and verify the endpoint returns 200 with the expected runs. No local build or device test is claimed.


## Delivery workspace redesign and Branch Manager dispatch correction — 1 January 2027

- Refined the Deliveries workspace styling with clearer operations hierarchy, improved table/drawer readability, responsive branch/date/slot filters and a dedicated dispatch-ready panel.
- Corrected the lifecycle action visibility: **Load & dispatch run** now appears for `ASSIGNED` runs, matching `DeliveryAllocationService.dispatchRun`, which requires `ASSIGNED` and transitions the run to `LOADED`. `LOADED` runs display a confirmation instead of incorrectly showing a second dispatch action.
- Assignment remains available for unassigned `PLANNED`/`ASSIGNED` runs; COD close/reconciliation remains available for `IN_PROGRESS` runs. Branch Manager role normalization is explicit, while backend permission and branch-scope checks remain authoritative.
- Verification pending: apply Flyway V18 if needed, sign out/in as Branch Manager, run `npm run build` in `frontend`, then test assign → dispatch → Delivery App visibility with a real run. No local build or live API/device verification is claimed.

- Added a four-card daily operations overview for total runs, awaiting dispatch, dispatched runs and runs currently in progress; counts are derived from the selected branch/date API response.


## Delivery operations order register and history — 1 January 2027

- Extended the Branch Manager/Owner/Admin Deliveries workspace with a branch-scoped order fulfilment register sourced from the existing admin order APIs.
- Added order status summaries and filters for scheduled, assigned, out-for-delivery, delivered, failed and returned orders, with search by order number/customer ID.
- Added an order detail drawer showing saved item name, quantity, charged unit price, line total, tax percentage, delivered quantity, subtotal, tax, delivery fee, discount and final total. These are historical order price snapshots, not the current catalogue price.
- Added the order status audit timeline using the existing order history endpoint. Delivery run scheduling, assignment, dispatch and COD reconciliation remain in the existing workflow.
- Verification pending: pull branch, run frontend typecheck/build, and test with a branch manager against real order records. No live API/build test is claimed.


## Delivery Partner order-level history and price details — 1 January 2027

- Extended the authenticated delivery stop response with payment status, saved order subtotal/tax/delivery fee/discount and item snapshots (product name, quantity, charged unit price, tax percentage, line total and delivered quantity). Data is returned only through the partner's own run/stop scope; the mobile app does not call the admin order API.
- Delivery Run Details now shows each stop's order items and full charged-price breakdown, including payment status and final total.
- Delivery History now lists individual delivered/failed orders with run/date, order amount, payment mode, delivered timestamp or failure note, and a shortcut to the order breakdown.
- Verification pending: run Maven tests and Delivery App TypeScript check, then verify assigned-partner authorization and order price snapshots against live PostgreSQL records. No build/device/API test is claimed.


## Customer order history and full bill breakdown — 1 January 2027

- Enhanced Customer App → Orders with an expandable full order bill: item name, quantity, saved charged unit price, tax percentage, line total, delivered quantity, subtotal, tax, delivery fee, discount, final total, payment mode and payment status.
- Existing authenticated `GET /api/v1/customer/orders` remains the source; it returns only the logged-in customer's orders and the immutable order-item price snapshots. Existing customer cancellation behavior is retained.
- Verification pending: run `npm run typecheck` in `customer-app`, then compare an order's displayed breakdown with its saved backend order response on a device. No build/API/device test is claimed.


## Customer Orders TypeScript compile fix — 1 January 2027

- Removed the duplicate `link` key from `StyleSheet.create` in `customer-app/app/(tabs)/orders.tsx`. The existing link style (mint text, bold weight and vertical padding) is retained; the redundant second definition was removed.
- The reported `TS1117` duplicate-property error is addressed in source. Re-run `npm run typecheck` from `customer-app`; no successful local typecheck or device verification is claimed until that command completes.


## Customer app glass-and-sprinkle visual refresh — 1 January 2027

- Refreshed the shared customer page shell to a warm ivory canvas with forest-green typography, translucent white glass cards, soft ambient green/honey glow and small decorative sprinkle accents.
- Updated the customer home hero and feature cards with a richer forest-green focal panel, warm honey CTA, layered orb detail and brighter glass surfaces.
- Updated catalogue and order-history surfaces to the new light glass palette while retaining their existing product, pricing, order, billing and cancellation logic.
- Updated cart, subscriptions and address palettes and the customer tab bar to match the same visual direction. Profile and billing inherit the shared Page/Card components.
- Effects use React Native translucent surfaces, borders, elevation and decorative views; no new dependency or API contract is introduced. This is glass-inspired styling, not a platform blur filter.
- Verification pending: run `npm run typecheck` in `customer-app`, then inspect every route on a physical Android device for text contrast, safe-area/tab overlap, scroll behavior and visual consistency. No successful build or device acceptance is claimed.


## Customer Orders screen layout repair — 1 January 2027

- Reworked `customer-app/app/(tabs)/orders.tsx` presentation while retaining the authenticated `/customer/orders` request, pull-to-refresh, expandable item/bill breakdown and scheduled-order cancellation action.
- Delivery address snapshots are serialized JSON from the backend; the screen now parses known address fields into readable address lines and falls back to the original text if the snapshot is not JSON.
- Rebuilt order cards with responsive metadata/status sections, clearer totals/payment state, explicit accessible pressable controls, and a larger bottom content inset so the floating tab bar does not cover the last order/actions.
- Added safe numeric currency formatting and explicit loading, retry/error and empty states. No backend DTO, endpoint, authorization or order-state behavior was changed.
- Verification pending: run `npm run typecheck` in `customer-app` and inspect the Orders tab with multiple orders, long addresses, expanded bills and the final card above the tab bar on Android. No local build or device verification is claimed.

## Customer app — Home and Shop redesign

- Rebuilt the customer Home screen with a branded hero, live catalogue categories, featured available products, cart quantity indicator, subscription shortcut and order shortcuts.
- Rebuilt Shop as a searchable, category-filterable two-column catalogue using the existing `/customer/catalog/products` and `/customer/catalog/categories` APIs.
- Added product photography from `imageUrls`, pack-size variant selection, availability-aware add-to-cart, price sorting and cart count. Existing SecureStore cart and checkout flow remain in use.
- Updated the customer app status bar to dark icons for the light visual theme.
- No backend API/schema or pricing logic changed. Product images fall back to a neutral dairy visual when no image URL is configured.
- Verification still required locally: `npm run typecheck`, Expo launch, Android device layout/interaction checks, category/search/cart regression and real catalogue image validation. No build/device test is claimed from this commit.
