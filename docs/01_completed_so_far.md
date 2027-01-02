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

## Latest consolidated status — 31 December 2026

This section supersedes older status notes in this document where they describe PR #13 as open or the frontend as only a scaffold.

### Repository and PR status
- PRs #1–#13 are merged into `master`; PR #13 (DairyOS React admin frontend foundation and workflows) merged as `ef3414d3da9dd03f88e818c9cf7d90b4162c0cb7`.
- The admin frontend is under `frontend/`. The PR being merged does not mean the product is fully verified or production-ready.
- The current frontend has a password-based admin login (email/phone + password), session/current-user lookup, refresh-token rotation and logout integration.
- Admin screens have API-backed workflows for dashboard, orders, subscriptions and the listed management areas; some complex mutations still need dedicated UI and live verification. See `02_remaining_modules.md`.

### OTP status — important distinction
- Backend customer OTP request and verification endpoints exist: `POST /api/v1/auth/customer/otp/request` and `POST /api/v1/auth/customer/otp/verify`.
- Staff/delivery-partner account activation has an OTP foundation and resend capability.
- The configured SMS sender is a development mock that logs OTPs to the backend console. This is not real SMS delivery and must not be used in production.
- The current admin login screen is password-based; it does not present an OTP challenge. The customer OTP backend endpoints are not yet integrated into a complete customer-facing frontend journey; that is a separate application flow from the admin portal.
- Do not claim end-to-end OTP authentication is complete until the intended customer/activation frontend flow is integrated and tested, and a real SMS provider is configured for production.

### Verification boundary
- Previous frontend CI run #45 passed lint and production build for the source at that time. Re-run/confirm CI on the current merged `master` before release.
- Local browser/API tests are still required for authentication, refresh/logout, roles, all admin mutations and the recent delivery-partner fixes.
- Re-run `.\\mvnw.cmd test` on current `master`, verify Flyway migrations against PostgreSQL, and run integration/concurrency tests. Do not infer current test success from earlier commits.



## Customer mobile authentication and connectivity fix — 2 January 2027

Changes committed on `fix/customer-mobile-network-session` (verification pending):
- Customer API client now normalizes the configured base URL, attaches the stored access token, and logs request/response diagnostics in development without printing token values.
- A single shared refresh request handles concurrent 401 responses. A successful refresh rotates and securely persists both tokens before retrying the original request.
- Refresh-token credentials are cleared only when the refresh endpoint explicitly rejects them (401/403). Temporary network failures no longer erase a valid refresh token.
- App startup restores the saved session before route decisions; an expired access token can be renewed using the saved refresh token.
- Android app config enables cleartext HTTP for local development builds. Production must use HTTPS.
- Device testing, Expo native rebuild behavior, typecheck and end-to-end login/refresh/catalogue verification remain pending. Expo Go may not apply app-specific native cleartext settings; use a rebuilt development client or HTTPS if Android still blocks HTTP.


## Customer cancellation and delivery-run consistency fix — 2 January 2027

- Customer/admin order cancellation now also marks an existing `SCHEDULED` or `ASSIGNED` delivery stop as `CANCELLED`, clears any pending OTP hash/expiry, and retains the stop as an audit record rather than deleting it.
- Added the terminal `CANCELLED` delivery-stop state. Run closure treats cancelled stops as terminal, so a cancelled customer order does not leave a run permanently uncloseable.
- Admin Orders data now refetches on page mount and browser-window focus, preventing a stale React Query cache from continuing to display `SCHEDULED` after the customer cancels.
- Existing runs/stops remain historical; cancelled orders are not eligible for new run generation because order generation already selects only `SCHEDULED` orders and an order remains uniquely associated with its existing stop.
- Verification pending: pull the branch, restart Spring Boot and the admin frontend, cancel a scheduled order that is already in a planned run, confirm Admin shows `CANCELLED`, and confirm the stop is marked `CANCELLED` and the run can close after its other stops are terminal. Run `.\\mvnw.cmd test` and `npm run build` before treating this as fully verified.


### Delivery partner COD collection and home status fix — 2 January 2027
- COD cash collection now uses the existing per-stop idempotency key for safe retries after network interruptions, and marks the order payment status `PAID` after the payment is successfully recorded.
- The delivery app pre-fills the COD collection amount with the exact order total while allowing the partner to edit it.
- Delivery home now loads all runs for the current business date (including closed runs) and displays each stop's delivery and payment status, so completed deliveries remain visible after the run is closed.


## Automatic delivery-run completion and COD reconciliation — 2 January 2027

- When the delivery partner completes or marks a stop failed, the backend checks every stop in that run. Once every stop is terminal (DELIVERED, FAILED or CANCELLED), the run automatically changes from IN_PROGRESS to COMPLETED and records its completion timestamp.
- The admin/branch-manager Deliveries page now shows cash reconciliation only for COMPLETED runs. While a run is IN_PROGRESS, it explains that reconciliation becomes available after all stops are terminal.
- Closing a run now requires COMPLETED, records the actual COD cash deposited, verifies that every delivered COD stop has a recorded cash collection, calculates the variance and then changes the run to CLOSED.
- Verification pending: run .\mvnw.cmd test from the repository root and npm run build from frontend/; then test a multi-stop run including delivered, failed and cancelled stops, COD collection, automatic completion and final cash reconciliation. No local build or live workflow test is claimed.
