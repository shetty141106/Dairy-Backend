# Dairy Management System — Full Project Workflow

## Mobile implementation status — 31 December 2026

The user reports the React admin panel complete. The customer and delivery apps are separate Expo Router projects on `feature/dairyos-mobile-apps`. Their current screens are static placeholders, not production workflows.

Customer sequence: OTP registration/login → serviceable address → catalogue/cart → backend-priced idempotent order → tracking/history → recurring subscriptions and wallet/payment.

Delivery sequence: authorized partner login → assigned runs/stops → map navigation → proof/OTP or failure outcome → cash reconciliation/history.

Both clients must use backend ownership/role checks, secure token storage, and server-confirmed order/payment states. Real OTP, payment webhooks, push, maps and proof storage must be verified before release. No mobile build or end-to-end test is recorded.


**Status:** Functional architecture and business workflow reference  
**Status snapshot:** 31 December 2026 — updated after PR #11 merge

## Current implementation and release status — 31 December 2026

**Merged baseline:** PRs #1–#11 are merged into `master`. PR #11, titled “feat: harden subscriptions, delivery, billing and reporting modules”, merged as `b2f9854ae7bd64320bf251efe600f5c8146c1279`.

The backend has substantial implementations for authorization, staff and delivery-partner management, OTP activation/authentication, procurement, inventory, customer orders, subscriptions, delivery runs/proof/reconciliation, billing and dashboard reporting. Consult `01_completed_so_far.md` for the implementation record and `02_remaining_modules.md` for outstanding work.

### Verification status
- The user reported a successful local Maven test run on the Modules 7–10 feature branch before PR #11 was merged.
- Run `.\mvnw.cmd test` again on the latest `master` to verify the merged commit.
- GitHub Actions for PR #11 was waiting for an `ubuntu-latest` runner when the PR was merged. Do not record CI as passed until a completed successful run is observed.
- Flyway V15/V16 and PostgreSQL integration/concurrency behavior still require verification against a representative database.

### Recommended next sequence
1. Stabilize and test the merged backend on `master`.
2. Verify Flyway migrations, authorization boundaries, idempotency and concurrency-sensitive workflows with PostgreSQL.
3. Close the backend gaps listed in `02_remaining_modules.md`.
4. Build and integrate the React admin, customer and delivery-partner applications.
5. Complete security, observability, deployment and end-to-end acceptance testing before production release.

The workflows below describe the intended end-to-end product behavior. They are a product reference; they do not imply that every external integration, frontend or production operation is already delivered.
 

## 1. System overview

The product is designed as a modular monolith:

- **Backend:** Spring Boot REST API. It owns business rules, authorization, validation and transaction boundaries.
- **Database:** PostgreSQL, with Flyway managing schema changes.
- **Admin web panel:** React application for the Owner/Admin and Branch Manager.
- **Customer application:** customer-facing ordering and subscription experience.
- **Delivery-partner application:** assigned runs, stops and delivery confirmation.
- **External services:** SMS/OTP, payment gateway, push notifications and file/image storage behind replaceable integration components.

The frontend must not be the source of truth for prices, permissions, stock, order state or balances. The backend validates and persists those decisions.

## 2. Users and access boundaries

| User | Main responsibilities | Data boundary |
|---|---|---|
| Owner | Configure the business, branches, users, catalogue, operations and finance; view business-wide reports | Business-wide |
| Admin/Staff | Perform the operations granted by assigned permissions | Permission and branch scope |
| Branch Manager | Manage the assigned branch's operations | Assigned branch only |
| Delivery Partner | View assigned deliveries, update delivery outcomes and record collections | Assigned runs/stops only |
| Customer | Manage own profile, addresses, orders, subscriptions and payments | Own account and records |
| Supplier (optional) | Supplier-facing functions if a supplier portal is later approved | Own supplier records |

Every protected request must validate authentication, role/permission and data ownership or branch scope. Do not trust a branch ID, customer ID or partner ID merely because it was sent by the frontend; derive or validate access from the authenticated principal.

## 3. Initial business setup

1. Owner creates the business profile and configures business-wide settings.
2. Owner creates branches and configures branch details.
3. Configure delivery areas, delivery slots, cut-off rules and operating days.
4. Create roles/permissions and invite staff and delivery partners.
5. Staff and delivery-partner accounts are created inactive.
6. Staff complete OTP-based activation and password setup; delivery partners complete activation by OTP alone and then use OTP for sign-in.
7. Owner/admin creates product categories, products, variants, units, prices and tax settings.
8. Record opening stock or receive an initial purchase so the branch has inventory.

A branch should not accept orders for products/slots it cannot serve.

## 4. Customer onboarding and one-time order

1. Customer enters a phone number and requests an OTP.
2. Backend sends the OTP through the configured provider.
3. Customer submits the OTP; backend validates expiry, attempts and account eligibility.
4. Customer completes registration/profile setup if this is a new-customer flow.
5. Customer adds or selects a delivery address.
6. Backend determines or validates the serving branch, delivery area and available slot.
7. Customer browses active products and variants.
8. Customer selects quantities and submits an order.
9. Backend revalidates product availability, price, cut-off, delivery eligibility and stock.
10. Backend creates the order and reserves required stock in a database transaction.
11. If stock is insufficient, apply the defined shortage policy and notify the appropriate user; never silently oversell.
12. Customer can view the order and its status history.

The order should retain the agreed item/price details as a snapshot so later catalogue price changes do not rewrite historical orders.

## 5. Inventory and procurement lifecycle

### Receiving stock

1. Staff creates a purchase order for a supplier.
2. Authorized staff records goods received against the purchase order.
3. Backend creates or updates the relevant stock batches with branch, product, quantity and expiry information.
4. Backend records stock receipt transactions and updates the branch's stock balance.

### Stock movement principles

Maintain a traceable, append-only stock transaction history. Do not silently overwrite historical stock movements.

Typical movements:

- Goods receipt/opening stock: increases on-hand stock.
- Order reservation: moves quantity from available to reserved.
- Order cancellation before dispatch: releases reserved quantity back to available.
- Picking/loading/dispatch: moves reserved quantity into the dispatched/in-delivery state according to the chosen stock model.
- Successful delivery: finalizes the sale/consumption movement.
- Failed delivery/return: reconcile returned quantity back into sellable stock only after inspection; damaged/expired goods go to wastage.
- Adjustment/wastage/transfer: requires an authorized action and a reason.

Use database transactions and concurrency controls for reservation and stock updates. Use FEFO when selecting batches with expiry dates.

### Inter-branch stock transfer

1. An authorized user creates a transfer from a source branch to a different destination branch.
2. The backend locks the source branch/variant stock balance and checks available quantity.
3. For expiry-tracked products, quantity is allocated from source batches in FEFO order.
4. Creating the transfer moves quantity from available to reserved; it does not increase destination stock.
5. Dispatch moves reserved quantity to dispatched and writes a `TRANSFER_OUT` ledger entry.
6. Destination branch confirms receipt. The backend decreases source dispatched quantity, increases destination available quantity, recreates destination batches with the original batch/expiry information, and writes `TRANSFER_IN`.
7. A transfer can be cancelled only before dispatch; cancellation releases reserved quantities and restores source batch balances.
8. Both source and destination branch scope are checked on every lifecycle action.

### Delivery completion and returns

1. Delivery dispatch moves order-item reservations into the dispatched state.
2. On successful delivery, backend reconciles dispatched quantities and marks reservations delivered. This is a state reconciliation, not a second stock-out transaction.
3. On a failed delivery/return, staff records the returned quantity and inspection outcome.
4. Sellable and damaged quantities must add up exactly to the returned quantity.
5. Sellable quantity returns to available stock (and creates a traceable batch for expiry-tracked products); damaged quantity is recorded as wastage.
6. A return is recorded once per order item. Repeated delivery/return operations must not apply stock changes twice.

### Inventory safeguards

- Stock balances are locked during stock-changing operations.
- Batch allocations must reconcile with the stock balance; FEFO is used for expiry-tracked write-offs and transfers.
- Explicit batch IDs must belong to the requested branch and product variant.
- Transfer status transitions are constrained to CREATED → IN_TRANSIT → RECEIVED, with cancellation allowed only from CREATED.
- Database constraints protect positive quantities, valid statuses, branch separation and one return per order item.

## 6. Subscription lifecycle

1. Customer selects products, quantities and a recurring schedule.
2. Backend stores the subscription, items, schedule and effective dates.
3. Customer can pause, resume, skip a date, modify items or cancel subject to cut-off rules.
4. A scheduled job finds subscriptions due for a delivery date.
5. The job checks active status, pause/skip settings, effective dates and cut-off rules.
6. Backend creates the delivery order for that subscription/date and reserves stock.
7. The job records its execution result and handles retryable failures.
8. Idempotency prevents a retry from creating a duplicate order for the same subscription/date.
9. The generated order follows the normal picking, delivery and finance workflows.

## 7. Delivery lifecycle

1. Branch operations view orders due for a delivery slot.
2. Backend groups eligible orders into delivery runs by branch/area/slot and applicable capacity constraints.
3. An authorized user assigns a delivery partner and stop sequence.
4. Backend generates pick lists for the run.
5. Staff picks and checks products, then records loading/dispatch.
6. Delivery partner signs in and views only assigned runs/stops.
7. At each stop, partner confirms delivery using the configured proof method (for example OTP, photo or signature).
8. If delivery fails, partner selects a valid failure reason and records notes/proof as required.
9. Backend updates order/stop state and records any reschedule, return or collection.
10. At run completion, partner/staff reconcile delivered, failed and returned quantities and cash/collections.
11. The run is closed after required reconciliation.

Order state transitions must be validated by the backend; the client must not be able to jump directly to arbitrary statuses.

## 8. Finance and payment lifecycle

1. A delivered order creates the appropriate customer charge according to the configured billing policy.
2. Customer pays through an enabled payment gateway or an authorized manual collection process.
3. Gateway webhooks are signature-verified and processed idempotently.
4. Backend records payments, refunds, reversals and adjustments as traceable ledger entries.
5. Wallet/advance balances and prepaid/postpaid rules are applied only if enabled by the business.
6. Supplier payments update supplier balances through auditable entries.
7. Reconciliation compares orders, collections, gateway settlements and ledger balances.
8. Invoices/receipts and overdue-balance reports are generated as required.

Never treat a frontend success screen as proof of payment. Verify payment status from the trusted backend/provider response.

## 9. Notifications and scheduled jobs

Possible notification events include:
- Staff/delivery-partner activation OTP.
- Order placed, accepted, cancelled or delayed.
- Subscription paused/resumed or delivery skipped.
- Delivery assigned, out for delivery, delivered or failed.
- Payment success/failure and overdue balance.
- Low stock, expiry, shortage and operational alerts.

Use a real SMS/push provider for production. Development mock senders are not production integrations. Never log passwords, raw OTPs, access tokens, refresh tokens or payment secrets.

Scheduled jobs should be observable, retry-safe and idempotent. Record execution outcomes so an operator can identify missed or failed runs.

## 10. Dashboards and reporting

- Owner sees business-wide sales, orders, inventory, delivery, customer and finance summaries.
- Branch Manager sees only the assigned branch.
- Staff sees only the screens and actions allowed by permissions.
- Delivery Partner sees assigned runs and stops, not general customer or business data.
- Customer sees only their own account, orders, subscriptions and payment information.

Reports should use the same authorization and branch-scope rules as normal APIs.

## 11. Frontend-to-backend interaction rules

- On login, frontend obtains the authenticated user's profile, roles, permissions and permitted branch context from the backend (for example, an `/auth/me` endpoint if implemented).
- Navigation visibility is a usability feature, not a security boundary. Backend authorization is mandatory.
- Use server-side pagination, filtering and sorting for large datasets.
- Display validation and business-rule errors returned by the API.
- Use confirmation steps for destructive or financially sensitive operations.
- Send idempotency keys for retryable create/payment actions where the API supports them.
- Refresh displayed state from the backend after a successful mutation.

## 12. Production-quality engineering rules

- Database schema changes are versioned with Flyway.
- Use DTOs at API boundaries and MapStruct where appropriate.
- Use `BigDecimal` for monetary values.
- Store timestamps consistently and define business timezone behaviour for cut-offs and scheduled deliveries.
- Enforce branch and ownership scope in backend services/repositories.
- Record audit information for sensitive changes.
- Protect stock, payment and scheduled-job flows against concurrency and duplicate requests.
- Keep secrets in environment/secret management, not source control.
- Add tests for both allowed and denied access, especially cross-branch and cross-customer attempts.
- Monitor health, errors, scheduled jobs and external integration failures.

## 13. The core business loop

**Customer demand → stock validation/reservation → order preparation → delivery → delivery/stock reconciliation → customer charge/payment → reporting.**

Subscriptions feed recurring orders into the same order and delivery pipeline. Procurement replenishes inventory. Finance reconciles the business activity into customer/supplier balances and reports.

This workflow is the product-level reference. Exact API paths, state names and feature availability must match the implemented backend and should be updated as each module is completed.

## 14. Delivery proof and run reconciliation safeguards — Module 5

The delivery partner may mark a stop failed only after starting that stop (OUT_FOR_DELIVERY). Successful OTP validation must happen before the order is marked delivered, its delivered quantities are recorded, or the customer ledger is charged.

Invalid/expired OTP attempts must be persisted even when the API returns a validation error; transaction rollback must not erase the attempt counter. The configured maximum-attempt limit and expiry must remain enforced.

A run may be closed only while IN_PROGRESS and after every stop is in a terminal delivery state (DELIVERED or FAILED). Cash deposited must be non-negative. Cash expected must be based on orders that are actually collectable in cash, and closing must reconcile expected, deposited and variance rather than silently accepting an arbitrary amount.

The current implementation branch adds the first state/transaction safeguards. Proof-row persistence, real SMS/media storage, cash collection breakdown, inventory-return integration, attendance and database concurrency tests remain pending; do not describe them as implemented until verified.


## 15. Delivery workflow implementation progress

The delivery service now reconciles dispatched stock on successful delivery and records failed-delivery stock returns through the inventory operations service. Expiry-tracked failed returns use source batch expiry information to classify sellable versus damaged stock. PHOTO/SIGNATURE proof metadata can be submitted by the assigned delivery partner and is required before completing a stop configured for that proof type. Expected cash is currently derived from COD orders only.

The proof endpoint currently accepts an HTTPS storage URL; actual multipart upload/object storage and production SMS delivery are not configured. Partial item-level delivery, per-stop collection capture/ledger reconciliation, attendance, and PostgreSQL concurrency/integration coverage remain open work. Do not treat Module 5 as complete until these are implemented, tested and reviewed.


## 16. Attendance and cash collection workflow — Module 5 progress

Delivery partners can mark attendance check-in/check-out for the current Asia/Kolkata business date. The database enforces one attendance row per partner per date and stores the branch and optional GPS coordinates.

For a delivered COD order, the assigned partner can record the exact COD total as cash collected. The payment is recorded in the customer ledger with a stable delivery-stop idempotency key. Before run closure, every delivered COD stop must have a collection record. The run's expected cash is recalculated from delivered COD orders; the response includes deposited-minus-expected variance for reconciliation.

This implementation still needs production SMS integration, actual photo/signature upload storage (the current proof API accepts an HTTPS storage URL), partial-delivery support, handling for cash shortages/overages and refunds, plus local and PostgreSQL integration/concurrency tests.


## 17. Module 6 — Customer & order serviceability safeguards

Before a customer can place a one-time order, the backend must verify that the customer account is ACTIVE, the selected address belongs to that customer, the selected delivery slot is ACTIVE and belongs to the customer's serving branch, and the address is assigned to an ACTIVE delivery area belonging to the same branch. The address pincode must be included in that delivery area's configured pincode list. The order cutoff is then checked before prices and stock are processed. Admin-created orders must obey the same serviceability rules in addition to staff branch authorization.

Repeated requests to change an order to its current status should be idempotent and must not create duplicate status-history entries. Customer order creation still requires an idempotency key and concurrency-safe duplicate request handling before this module is complete.

## 18. Module 6 implementation status

PR #10 has been merged into `master` with customer eligibility, delivery slot/area/pincode serviceability checks and duplicate same-status history protection. Follow-up backlog remains for full serviceability and valid-order tests, order-creation idempotency, transaction/concurrency behavior, and customer-order pagination/authorization coverage. The latest Module 7–10 branch still requires its own CI and PostgreSQL verification.


## 19. Modules 7–10 — existing capabilities and hardening plan

The repository already contains subscription management and scheduled order generation, delivery run allocation/assignment/dispatch/stop workflows, customer billing ledger/payments/refunds/invoices, and dashboard summary/alert calculations. These capabilities should be extended rather than reimplemented.

A coordinated branch `feature/modules-7-10-hardening` was created from the active Module 6 branch. The first added API surface is a protected report controller exposing summary and alert endpoints. Both endpoints resolve the effective branch scope using BranchAccessService so branch managers cannot query another branch. Alert expiry window is constrained to 1–90 days.

Completion criteria remain: scheduler concurrency/idempotency and effective-date tests; delivery route/capacity/concurrency and partial-delivery support; payment gateway and signed webhook processing with refund/invoice reconciliation; report query efficiency, exports and authorization; plus complete Maven/PostgreSQL integration tests. This is an implementation branch, not a completion or merge declaration.


### Latest hardening changes
The report API now exposes protected summary and alert endpoints with branch-manager scoping and a bounded expiry window. Subscription creation validates date ranges, weekday configuration, active slot/area, branch consistency and pincode coverage. Pause and skip operations validate their date ranges; repeated skip requests remain safe. These changes are pushed but still require local Maven and PostgreSQL integration tests.


## 20. Latest backend hardening update — 31 December 2026

Module 6 PR #10 has been merged into `master`. The active Modules 7–10 draft PR (#11) now targets `master` directly.

Subscription creation now checks date ranges, schedule weekday values, active same-branch delivery slot, active delivery area and pincode coverage. Pause and skip operations validate date ranges; duplicate skip requests remain safe. The scheduled-order unique index on `(subscription_id, delivery_date)` remains the database-level duplicate-order safeguard.

Billing now locks the payment row before refunding, totals successful refunds before accepting another refund, and rejects cumulative refunds above the original payment amount. Reusing a payment idempotency key with different request details is rejected. Invoice generation validates its period and prevents a second non-void invoice for the same customer and exact period. Flyway V15 adds a partial unique index for active invoice periods and a unique branch/area/slot/date delivery-run index.

Dashboard summary and alert calculations use scoped repository queries for date-specific orders, shortage orders, failed stops and active subscription counts. These are query-efficiency improvements, not a complete reporting suite.

The following are still integration-dependent or incomplete: production payment gateway and signed webhook flow, real media storage for delivery proof, item-level partial delivery, explicit delivery route optimization/capacity rules, subscription item effective-date management, cross-instance scheduler lock/retry handling, expanded reports/exports and full automated/PostgreSQL tests. Do not claim Modules 7–10 complete until these are implemented and verified.


## 21. Subscription item changes, delivery run locking and CI

A customer may now submit an effective-dated item change using `POST /api/v1/customer/subscriptions/{id}/items`. The service validates subscription ownership/status, subscribable product eligibility and the effective date. It closes the previous item version on the day before the new version starts, preserving the prior quantity for earlier delivery dates. Future overlapping versions are rejected.

Delivery run generation obtains a PostgreSQL transaction-scoped advisory lock keyed by branch, delivery date and slot. Flyway V15 also adds a unique index for branch/area/slot/date to protect against duplicate runs. Existing databases must be checked for duplicate keys before applying this migration.

A GitHub Actions workflow now runs the Maven test suite on Java 17 against PostgreSQL 16 for pull requests into master. Its first run must be checked before claiming CI success.


## 22. Customer order retry safety

The customer order endpoint requires an `Idempotency-Key` header. The backend stores the key and a SHA-256 fingerprint of the submitted request with the order. A repeated request with the same key and same authenticated customer/payload returns the original order rather than reserving stock or creating another order. Reusing the key for another customer or different payload is rejected as a conflict. A database unique index is the final guard for concurrent submissions, and uniqueness conflicts are returned as HTTP 409; clients can retry the same request to retrieve the created order. Admin and subscription-generated orders remain on their existing internal creation path.


## 23. Compile feedback fix
The first local Maven run exposed two repository method mismatches. The invoice generation service now calls the declared `existsByCustomerUserIdAndPeriodFromAndPeriodToAndStatusNot` method, and the subscription repository now declares `countByStatus(SubscriptionStatus)`. This is a source-level fix only; a successful rebuild/test run is still required.


## Authentication and authorization HTTP semantics — 31 December 2026

The Spring Security filter chain uses explicit handlers for authentication and authorization failures:
- Missing, invalid or expired authentication must result in HTTP 401 with a standard JSON `ApiError` carrying code `UNAUTHORIZED`.
- An authenticated principal that lacks the role/authority required by an endpoint must result in HTTP 403 with a standard JSON `ApiError` carrying code `FORBIDDEN`.
- These handlers do not replace the existing JWT validation, role checks or branch-scope checks; they make the HTTP response semantics and error payload consistent.
- MockMvc integration tests cover the unauthenticated `/api/v1/auth/me` request and a CUSTOMER role attempting an admin report endpoint. Run the full Maven suite and CI on the commit before treating this verification as passed.


## DairyOS frontend architecture and visual direction — 31 December 2026

The admin web application lives in `frontend/` inside the `Dairy-Backend` repository. The approved design direction is dark luxury: charcoal/forest-green surfaces, emerald lighting, layered glass treatments, immersive but purposeful 3D, polished motion, responsive layouts and reduced-motion support. Premium animation must not obstruct fast operational work or replace accessible controls.

Initial stack: React + Vite + TypeScript, Tailwind CSS v4, Framer Motion, GSAP, Three.js with React Three Fiber/Drei, TanStack Query, Axios, React Router, Recharts and Lucide. API base URL is configured by `VITE_API_BASE_URL` and defaults to `http://localhost:8081` for local development.

Authentication integration follows the existing backend contract: `POST /api/v1/auth/login` with `identifier`, `password`, `clientType: WEB`, and `deviceInfo`; `GET /api/v1/auth/me`; `POST /api/v1/auth/refresh` with `refreshToken` and `clientType: WEB`; and `POST /api/v1/auth/logout` with `refreshToken`. Do not assume frontend role checks replace backend authorization. The backend must continue enforcing permissions and branch scope.

The initial dashboard uses `GET /api/v1/admin/reports/summary` and `GET /api/v1/admin/reports/alerts`. The initial navigation contains placeholders for operational modules; implement each against the real controller DTOs and API contracts before calling it complete. The current scaffold has not yet been installed, built or end-to-end tested.


## DairyOS Orders and Subscriptions web workflows — 31 December 2026

### Orders admin web screen
- Load the authorized order register from `GET /api/v1/admin/orders`; optional branch filtering can be added using the controller's `branchId` query parameter.
- Search/filter the returned orders and open an order detail view using `GET /api/v1/admin/orders/{id}`.
- Load status audit events from `GET /api/v1/admin/orders/{id}/history`.
- Users with `ORDER_WRITE` can request a status transition using `PATCH /api/v1/admin/orders/{id}/status` with `{ status, reason }`, or cancel using `POST /api/v1/admin/orders/{id}/cancel` with `{ reason }`.
- The backend state machine validates transitions (SCHEDULED → ASSIGNED/CANCELLED; ASSIGNED → OUT_FOR_DELIVERY/CANCELLED; OUT_FOR_DELIVERY → DELIVERED/FAILED; FAILED → SCHEDULED; DELIVERED → RETURNED). Frontend action visibility is a usability aid only; backend authorization, branch scoping and transition validation remain mandatory.

### Subscriptions admin web screen
- Load plans from `GET /api/v1/admin/subscriptions`; optional branch filtering is supported through `branchId`.
- OWNER/ADMIN can inspect generator runs through `GET /api/v1/admin/subscriptions/job-runs` and trigger a run through `POST /api/v1/admin/subscriptions/generate-orders` with `{ targetDate }`.
- The generator owns schedule, pause/skip, effective-date, cut-off and idempotency behavior. The admin web screen must not try to recreate that business logic.
- The current admin subscription controller intentionally exposes list and generator operations only. Customer pause/resume/skip/change/cancel operations remain customer-app flows unless dedicated admin endpoints are added in the backend.


## DairyOS admin frontend API map — 31 December 2026

The admin web app uses `frontend/src/lib/adminApi.ts` as the endpoint map and `frontend/src/pages/AdminModulePage.tsx` for reusable live list/create/detail workflows. API base URL remains controlled by `VITE_API_BASE_URL`. All requests pass through the shared Axios client so JWT attachment and refresh-token rotation are centralized.

| Web area | Backend API surface |
|---|---|
| Overview | `GET /api/v1/admin/reports/summary`, `/reports/alerts` |
| Orders | `/api/v1/admin/orders` list/create/detail/status/cancel/history |
| Subscriptions | `/api/v1/admin/subscriptions`, `/job-runs`, `/generate-orders` |
| Products | `/api/v1/admin/categories`, `/products`, product variants, availability, price and price history |
| Customers | `/api/v1/admin/customers` and nested customer address endpoints |
| Inventory | `/api/v1/admin/inventory/stock`, transactions, reservations, alerts, opening stock, adjustments, wastage, transfers, delivery completion and returns |
| Branches and settings | `/api/v1/admin/branches`, `/settings/operations`, `/delivery-areas`, `/delivery-slots`, `/delivery-failure-reasons` |
| Deliveries | `/api/v1/admin/delivery-runs` generate/list/detail/pick-list/assign/dispatch/close |
| Staff | `/api/v1/admin/staff` create/list/detail/update/status/branch/roles |
| Delivery partners | `/api/v1/admin/delivery-partners` create/list/detail/update/status/branch/areas and `/api/v1/admin/accounts/{id}/activation/resend` |
| Suppliers and purchases | `/api/v1/admin/suppliers`, `/api/v1/admin/purchases`, supplier payments |
| Finance | `/api/v1/admin/payments`, manual payments/refunds, ledger adjustments, customer ledger/wallet, invoices and invoice generation |

The API client maps the controller operations, but endpoint mapping alone is not considered finished UX. The remaining-work list records which complex mutations still need dedicated screens/forms and which verification steps are outstanding. The customer endpoints under `/api/v1/customer/**` and delivery-partner endpoints under `/api/v1/delivery/**` are separate app journeys and are intentionally not placed in admin navigation.


## Admin frontend visual and interaction behavior — 31 December 2026

The admin login uses an emerald particle-ray background layered behind the existing Three.js centerpiece. The effect is decorative, scales particle density to viewport size, caps device-pixel ratio, and provides a reduced-motion static state. Operational screens should prioritize legibility and responsiveness over continuous 3D effects.

The workspace top-bar search filters navigation destinations and supports Ctrl/Cmd+K to focus and Escape to clear. Do not display fake notification counts or claim service health unless backed by a real health endpoint. Authentication, permissions, and branch scoping remain enforced by the backend.


## Frontend audit fixes and verification boundaries — 31 December 2026

Frontend CI now installs dependencies without attempting to cache a missing lockfile, runs ESLint, and then runs the TypeScript/Vite production build. The earlier duplicate admin-module `canCreate` object keys were removed.

The admin workspace hides and guards Categories and Suppliers for non-OWNER/ADMIN users because their backend controllers are role-restricted. Orders state mutations are displayed only with the `ORDER_WRITE` authority; subscription job-run refresh is OWNER/ADMIN-only. Backend authorization remains the final security boundary.

The Axios client serializes refresh-token rotation through a shared promise. Requests remember the access token they used; if a delayed 401 arrives after another request has already rotated that token, the request retries with the newer access token instead of reusing the revoked refresh token. The `/auth/me` endpoint is refreshable; login, refresh, logout, and customer OTP endpoints are excluded from automatic refresh.

Session expiry and sign-out clear React Query's cache to prevent one user's cached records from remaining visible after the session ends. The login visual layer respects reduced motion and includes a CSS fallback when WebGL is unavailable. The particle canvas resizes on viewport changes and handles pointer movement/click ripples without intercepting form interaction.

Frontend CI run #45 passed ESLint and the production build for the latest frontend source. CI build success does not replace live integration testing: verify API payloads, CORS, permissions, token rotation, and mutation workflows against the running backend with each supported role.

Status indicators in data-driven screens must reflect the actual query state; do not show green/live status while an API request is failing. Avoid unverified cryptographic-strength claims in login copy.


Frontend authentication/logout regression — 31 December 2026

When the user signs out, the frontend must attempt `POST /api/v1/auth/logout`, clear access and refresh tokens even if the network request fails, clear React Query's cached user data, clear the in-memory React `user` state, and navigate to `/login`. The app-level session termination event (`dairyos:logout`) centralizes the React-state reset and navigation. Refresh-token failure uses the same path through `dairyos:unauthorized`. Never leave a non-null in-memory user after clearing tokens: `/login` redirects authenticated users to `/`, while the protected route redirects tokenless users back to `/login`, which can otherwise create a redirect loop and blank screen.

Verification sequence: pull the feature branch, run frontend lint/build, log in, open a protected page, sign out, confirm the login page renders, log in again, reload and confirm `/auth/me` restores the session, then verify the admin delivery-partner list. Treat a 401 as missing/invalid authentication and a 403 as authenticated-but-not-authorized. The current fix is committed but still requires local/browser and live API verification.


## Admin frontend delivery-partner workspace — 31 December 2026

The Delivery Partners route now uses a dedicated management screen rather than the generic module table. It presents partner metrics, searchable/paginated records, branch and status filters, account/operational status, profile details, profile edits, delivery-area assignments, OWNER/ADMIN branch transfers, partner status transitions and activation OTP resend. Partner creation loads branch and delivery-area options from the existing admin APIs. The backend remains authoritative for authorization and branch scope. Local build and full API-flow verification remain outstanding.


## Delivery-partner list sorting contract — 31 December 2026

The delivery-partner list is paginated from the `DeliveryPartner` root entity, while the displayed `fullName` belongs to its associated `User`. Therefore the frontend sort key must use the nested JPA property path `user.fullName` (for example, `sort=user.fullName,asc`); `sort=fullName,asc` incorrectly targets a nonexistent `DeliveryPartner.fullName` property. When adding sortable columns backed by related entities, use the actual nested entity property path and verify the generated query with an authenticated API request.


## Delivery-partner search PostgreSQL null-binding fix — 31 December 2026

The delivery-partner admin search previously passed Java `null` for an absent/blank search term and used `:search is null` in JPQL. With the current Hibernate/PostgreSQL parameter binding this could bind the null as `bytea`, causing PostgreSQL's `lower(bytea)` function error. The service now passes an empty String for an absent term, and the repository query uses `:search = ''` as its no-search branch. Non-empty terms still search the associated user's name and phone plus the partner's email, vehicle number and license number. Verification remains pending until Maven tests and authenticated API checks pass.


## Frontend audit — partner branch/area state consistency — 31 December 2026

When a delivery partner is transferred to another branch, the frontend must update its selected branch identity and reload the delivery-area options for the destination branch. The partner's existing area assignments are cleared by the backend during transfer, so the frontend also clears its local area draft. The Delivery Partners drawer now follows the branch ID returned by the refreshed detail record rather than continuing to use a stale branch ID from the previously selected table row. Frontend CI lint/build and Maven CI passed on commit `e77e7d5f18266a0afbc615cf276c0ed3ae5b9ca0`. Validate the full Branch A → Branch B → area assignment flow against a running backend before marking it verified.


## Admin portal role boundary — 31 December 2026

The frontend root protected route now checks the authenticated user's normalized role list and permits only OWNER, ADMIN and BRANCH_MANAGER into the DairyOS admin workspace. Other authenticated account types see a restricted-access screen with a sign-out action rather than a dashboard that would generate predictable 403 responses from admin endpoints. Backend authorization remains the security boundary; this frontend guard improves portal routing and user experience and does not replace server-side checks.


## Staff list query regression fix — 31 December 2026

For `GET /api/v1/admin/staff`, a missing `search` query parameter is normalized to `""` in `StaffService`. `StaffProfileRepository.search` uses `:search = ''` to bypass text matching when the term is empty. This avoids the PostgreSQL/Hibernate null-string binding problem seen in the delivery-partner search. Validate with the full Maven suite and an authenticated PostgreSQL-backed request; do not treat the change as verified until both pass.


## Staff search PostgreSQL parameter typing — follow-up fix

The first blank-string change did not eliminate PostgreSQL's `lower(bytea)` error because Hibernate still generated a concatenation expression around the bound search parameter. The staff search now lowercases the search text in Java and passes a complete `%term%` pattern as one non-null String parameter. JPQL compares each lowercased database field directly with `:searchPattern`; it no longer applies SQL `lower()` or concatenation to the bound parameter. Empty search uses an empty string and bypasses text matching. Rebuild/restart the backend after pulling this commit, then verify the staff list against PostgreSQL.


## Delivery-partner search PostgreSQL parameter typing fix — 31 December 2026

The delivery-partner search query must not wrap a nullable or bound search parameter in SQL `lower()` or `concat()`. The service lowercases the optional term and builds the complete wildcard pattern in Java; the repository receives `:searchPattern` and uses it directly in each `LIKE` predicate. An empty pattern bypasses text matching. This mirrors the hardened Staff search and prevents Hibernate/PostgreSQL from inferring the search parameter as `bytea` in the generated expression. Verify with an authenticated PostgreSQL-backed API request and the full Maven suite before declaring the issue closed.


### Delivery-partner list query regression

For the paginated admin delivery-partner list, do not join the many-to-many `areas` collection in the outer query and then rely on `SELECT DISTINCT`: PostgreSQL rejects sorting by the joined user's name unless the sort expression is selected. Use a correlated `EXISTS` subquery for area filtering and keep the outer query free of collection joins. Verify `user.fullName` sorting and pagination with PostgreSQL, with and without area filtering.

## Delivery-partner mobile number input normalization — 31 December 2026

The Delivery Partners create form accepts a 10-digit Indian mobile number and common pasted variants with a `+91` country prefix or leading `0`. It strips formatting, normalizes the value to the backend's 10-digit representation, and validates that the normalized number begins with 6–9. The frontend submits only the normalized 10-digit value. Verify plain 10-digit, `+91`-prefixed and `0`-prefixed inputs against the backend, including rejection of invalid lengths and prefixes.

## Delivery partner area assignment collection fix — 31 December 2026

`DeliveryPartnerService.updateAreas` now mutates the managed Hibernate areas collection in place (`clear` then `addAll`) instead of replacing it with a potentially immutable `Set.of()` result. Empty area resolution returns a mutable set. This avoids Hibernate merge attempting to clear an immutable Java collection during repository save. Verify assigning one or more areas and clearing all assigned areas; confirm the join table and response are correct.

### Mobile integration — current increment
Customer and delivery Expo apps now include SecureStore token persistence, serialized refresh-token rotation, role-aware login, customer OTP, live catalog/orders/subscriptions/profile/address/invoice reads, and delivery attendance/run/stop reads and actions. Mobile UI uses shared premium green cards, loading and retry states. Local API URL must be configured with the LAN IP. SDK 58 dependency alignment, order/subscription creation forms, address editing, wallet transaction detail, proof/cash/failure forms, delivery history and device testing remain open. Do not claim production readiness until typecheck and real-device end-to-end tests pass.


## Customer mobile app catalogue and address-management workflow — 31 December 2026

The customer app now renders the verified customer catalogue endpoint as product cards with category/type, descriptions, pack variants, selling price, MRP and availability. The API contract returns a JSON list; the screen explicitly validates this shape and has loading, empty, error and retry states. The address-management screen now implements GET/POST/PUT/PATCH/DELETE using the backend AddressRequest fields, and is available from a dedicated Addresses tab. Address writes are scoped by the authenticated customer in the backend; the app does not submit customer IDs. Optional delivery-area ID and GPS coordinates are intentionally not invented and are left unset until an address/area selection capability is integrated.

Implementation is committed on `feature/dairyos-mobile-apps`. Run TypeScript typecheck, Expo bundle, and live API tests for list/create/update/default/delete before marking it complete. An empty catalogue response should be resolved by configuring active products in admin, not by hardcoding sample products in the app.


### Mobile API URL configuration correction

Both mobile `.env.example` files now include the `/api/v1` context path because the Axios client appends controller-relative paths such as `/customer/catalog/products` and `/customer/addresses`. For a physical Android device, replace the emulator host with the laptop's LAN IPv4 address while retaining port 8081 and `/api/v1`. The address screen is mounted directly under the pathless customer tabs group (there is no duplicate root-level address route).

## Delivery partner authentication update — 31 December 2026

Delivery partners sign in to the mobile app with their registered phone number and OTP. The backend exposes dedicated `/api/v1/auth/delivery/otp/request` and `/api/v1/auth/delivery/otp/verify` endpoints, separate from customer OTP login. Only an existing ACTIVE DELIVERY user with the DELIVERY_PARTNER role may authenticate; public delivery-partner registration is not part of this flow. Successful verification returns the normal MOBILE token pair. The current SMS sender is a development mock, so production SMS integration and end-to-end verification remain required.
The delivery app has an explicit root entry route: unauthenticated launches go to `/login`, while an existing local access token routes to the authenticated tab group. This client-side routing must still be validated alongside backend authorization on device.


## Delivery OTP public security routes — 31 December 2026

Confirmed and fixed the Spring Security authorization gap: `/api/v1/auth/delivery/otp/**` is now included in the existing public authentication matcher alongside customer OTP routes. This permits only the OTP request/verify HTTP routes to pass the URL authorization layer without an existing JWT; delivery account eligibility and OTP verification remain enforced by `AuthService`. All other routes continue to use the existing role rules and `.anyRequest().authenticated()`. Restart the backend and verify request + verify endpoints; run `./mvnw test` (or `mvnw.cmd test` on Windows).

## Delivery-partner activation resend authorization alignment — 31 December 2026

The backend intentionally restricts `POST /api/v1/admin/accounts/{id}/activation/resend` to OWNER and ADMIN via `@PreAuthorize`; BRANCH_MANAGER is not authorized for this account-level operation. The Delivery Partners UI now shows the Resend activation OTP action only to OWNER/ADMIN, matching the backend policy. This is a presentation guard only; backend authorization remains authoritative. Verify with OWNER/ADMIN (button visible and request succeeds) and BRANCH_MANAGER (button hidden; direct API request remains forbidden).


## Delivery partner first-time activation flow — 31 December 2026

1. Admin creates a delivery partner; account is PENDING/INACTIVE and has no password.
2. Partner opens Delivery app and chooses **Activate account (first-time setup)**.
3. Partner enters the registered 10-digit phone number. The app calls `POST /api/v1/auth/activation/request-otp` with `{ phone }`.
4. Backend finds the account by phone, verifies it is `UserType.DELIVERY` and passes the existing activation eligibility checks, then creates an ACTIVATION-purpose OTP with expiry, attempt and request limits.
5. Partner enters the OTP; app calls `POST /api/v1/auth/activation/verify-otp` with `{ phone, otp }`. Successful verification directly marks the account ACTIVE/ACTIVATED and consumes the activation OTP; the endpoint returns HTTP 204.
6. Partner returns to normal login and uses the registered phone number with the separate delivery login OTP endpoints. Those endpoints remain restricted to ACTIVE delivery partners and issue the normal MOBILE token pair.

Security: activation endpoints are public at the HTTP layer because the user has no session yet; service-level phone lookup, DELIVERY type, pending/inactive/no-password state, OTP hashing, expiry, attempt limits and request limits protect the operation. The delivery partner remains passwordless; activation OTP and delivery login OTP use separate purposes. The mock SMS sender logs the OTP locally; production SMS integration and full API/device tests remain outstanding.


## Delivery partner OTP-only activation and login — 31 December 2026

- Admin creates a DELIVERY_PARTNER account in PENDING/INACTIVE state.
- Partner enters the registered phone number in the Delivery app and requests an activation OTP.
- Backend sends/logs an ACTIVATION-purpose OTP with expiry, failed-attempt and request-rate limits.
- Successful activation OTP verification immediately changes the account to ACTIVE/ACTIVATED. No password or activation token is used for the delivery-partner path. The existing activation-token/password-setting path remains available for STAFF accounts.
- Partner signs in with a separate DELIVERY_LOGIN OTP. Only ACTIVE delivery users with the DELIVERY_PARTNER role can request/verify this login OTP.
- Successful login issues the standard MOBILE access and refresh tokens.

The app and backend must continue to distinguish activation OTP from login OTP. Keep the SMS mock clearly marked as development-only until a real provider is integrated.


## Delivery-login OTP purpose and PostgreSQL constraint — 31 December 2026

The delivery app's OTP login stores OTP requests with purpose `DELIVERY_LOGIN`. The PostgreSQL constraint on `otp_requests.purpose` must permit every value in the Java `OtpPurpose` enum. Flyway V17 updates the check constraint to allow LOGIN, DELIVERY_LOGIN, RESET and ACTIVATION. On deployment, ensure Flyway runs before testing delivery login; do not solve this by changing the delivery login purpose to generic LOGIN, because the separate purpose keeps activation/customer/delivery OTP flows isolated.

## Delivery-partner mobile OTP confirmation — 31 December 2026

For OTP-protected delivery stops, the partner starts the stop, the backend generates and sends a customer delivery OTP, and the partner enters that 4-digit OTP in the delivery app. The app submits it as `CompleteStopRequest.otp` to `POST /api/v1/delivery/stops/{id}/complete`. The backend validates the OTP and only then completes inventory/order/ledger reconciliation. The app change now supplies the required OTP field; live integration and device tests remain required. The development SMS sender still logs mock OTPs and must be replaced before production.


## Customer ordering workflow implementation — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`:
- Added a secure persistent customer cart keyed by product variant, with add-to-cart and quantity increment/decrement/removal.
- Connected the product catalogue variant cards to the cart and added customer home/cart navigation.
- Added authenticated `GET /api/v1/customer/delivery-options`, deriving the branch from the signed-in customer and returning only that branch's active delivery areas and delivery slots. It does not accept a client-supplied branch ID.
- Customer address create/edit now requires selecting an active delivery area whose configured pincode list contains the entered pincode.
- Added checkout for a saved address, delivery date, active slot and cart variants. It submits the backend's `PlaceOrderRequest` shape with the required `Idempotency-Key` header; prices, tax, stock reservation, cutoff and final totals remain server-authoritative.
- Reworked order history to display item lines, totals, payment state and delivery status, and to cancel SCHEDULED orders with a refresh after success.

**Verification is pending:** run `npm install` and `npm run typecheck` in `customer-app`; run `.\\mvnw.cmd test`; start PostgreSQL/backend and verify delivery options, address area/pincode validation, cart persistence, successful order creation, duplicate retry idempotency, stock-shortage rejection, cutoff rejection, order history and cancellation on an Android device. This is not yet a production-ready customer app. Online payment initiation/webhooks, subscription creation and management forms, wallet transaction UI, richer profile editing, and complete device/E2E verification remain outstanding. The checkout intentionally does not pretend to collect online payments; it uses the customer's configured billing mode.


## Customer profile workflow

1. The signed-in customer opens Profile; the app calls `GET /api/v1/customer/me` using the stored access token.
2. The customer can edit full name and optional email. Phone number is displayed read-only because the backend self-profile update request does not permit phone changes.
3. The app validates the required name and email format, then sends `PUT /api/v1/customer/me` with `{ fullName, email }`.
4. On success, the response replaces the displayed profile; on failure, the app displays the API error and retains the edit form. Discard restores the last loaded/saved values.
5. The profile screen links to address management and wallet/invoices and provides sign-out.

Implementation is committed on `feature/dairyos-mobile-apps`; TypeScript, Expo bundle and real-device/API verification are still required. This workflow does not include SMS or online payment gateway integration.


## Customer billing and ledger viewing workflow

1. Customer opens Profile → Wallet & invoices.
2. The app concurrently requests `GET /api/v1/customer/wallet`, `GET /api/v1/customer/transactions` and `GET /api/v1/customer/invoices` using the authenticated session.
3. Wallet balance follows backend ledger semantics: positive balance is outstanding dues; negative balance represents wallet credit. The screen separately displays outstanding dues and wallet credit.
4. Ledger entries show entry type, description, signed amount and timestamp. Invoices show invoice number, status, billing period, total, due date and available line items.
5. The view is read-only. Payments and wallet top-ups remain recorded through existing authorized business workflows; no online payment gateway is part of this implementation.

Implementation committed on `feature/dairyos-mobile-apps`; TypeScript, Expo bundle, live API and Android device verification remain pending.


## Customer subscription management workflow

1. Customer opens the Subscriptions tab. The app concurrently loads `GET /api/v1/customer/subscriptions`, `GET /api/v1/customer/addresses`, `GET /api/v1/customer/delivery-options` and `GET /api/v1/customer/catalog/products`.
2. Create subscription filters saved addresses to those with a selected delivery area, and product variants to available variants belonging to products marked `isSubscribable`. The customer chooses a delivery slot, schedule type (DAILY, ALTERNATE_DAYS or WEEKDAYS), optional weekdays, start date, optional end date, variant and quantity.
3. The app sends `POST /api/v1/customer/subscriptions` using the backend `CreateSubscriptionRequest` shape. The server verifies customer ownership, branch/slot match, serviceability, pincode, date rules, weekday validity and product subscribability.
4. For an ACTIVE subscription, the customer can pause through `POST /{id}/pause` with `pausedFrom` and optional `pausedUntil`, skip a date through `POST /{id}/skips`, or change a variant quantity effective from a future/today date through `POST /{id}/items`.
5. For a PAUSED subscription, the customer can resume through `POST /{id}/resume`. ACTIVE or PAUSED subscriptions can be cancelled through `POST /{id}/cancel`. After each successful mutation the app reloads the subscription list.
6. The screen does not invent pricing or promise stock; backend validation and scheduled order generation remain authoritative. No online payment gateway or SMS integration is used by this workflow.

Implementation committed on `feature/dairyos-mobile-apps`; run TypeScript check, Android Expo export and live API/device acceptance tests before marking verified.


## Delivery partner run execution and history workflow

1. The partner opens a run and the app loads GET /api/v1/delivery/runs/{id} and GET /api/v1/delivery/runs/{id}/pick-list. Both endpoints enforce that the authenticated partner owns the run.
2. The partner starts a PLANNED/ASSIGNED run through POST /api/v1/delivery/runs/{id}/start, then starts each stop through POST /api/v1/delivery/stops/{id}/start.
3. For a successful handoff, the partner enters the customer OTP and submits POST /api/v1/delivery/stops/{id}/complete. The server validates OTP and state transition.
4. For a failed handoff, the partner submits a configured failureReasonId and optional note through POST /api/v1/delivery/stops/{id}/fail.
5. For COD, the partner records the received amount through POST /api/v1/delivery/stops/{id}/collect-cash; backend ledger and ownership checks remain authoritative.
6. Where an HTTPS proof URL already exists, the app can record PHOTO proof metadata through POST /api/v1/delivery/stops/{id}/proof. This is not a file upload; object-storage integration remains outstanding.
7. History calls GET /api/v1/delivery/runs/history, which returns only runs assigned to the authenticated partner with delivery dates before today's Asia/Kolkata business date.

Implementation committed on feature/dairyos-mobile-apps; backend tests, mobile typecheck, Android export and live device/API acceptance remain pending. No SMS or online payment gateway is included.


## Delivery partner final operating flow (updated)

1. Partner checks in from the shift dashboard and views today's assigned runs.
2. Admin assigns a branch-matched active partner and dispatches/loads the run. The app intentionally does not let a partner start a PLANNED or ASSIGNED run; only `LOADED` can transition to `IN_PROGRESS`.
3. Partner starts each stop. The server creates the delivery OTP for OTP-proof stops; the development OTP remains visible in backend logs. Partner confirms delivery with that OTP.
4. If delivery fails, partner selects an active configured failure reason from `GET /api/v1/delivery/failure-reasons` and submits an optional note. The backend handles inventory return and order status.
5. For delivered COD stops, the app records the exact order total through the cash-collection endpoint. Non-COD stops do not show COD collection.
6. Partner views previous runs and outcomes in History. Authorized branch admin closes an IN_PROGRESS run through `POST /api/v1/admin/delivery-runs/{id}/close`; backend requires every stop resolved and every delivered COD order collected before saving deposited cash and variance.
7. Photo/signature proof currently requires an HTTPS file URL and matching configured proof type. Actual capture/upload/storage is not yet implemented. Partial delivery/returns are also outstanding.

Implementation committed on `feature/dairyos-mobile-apps`; backend tests, mobile typecheck, Android export and real-device/API acceptance are pending. SMS gateway and online payment gateway remain intentionally out of scope.

## Admin delivery operations and cash reconciliation workflow

1. An authorized admin opens Delivery Runs, enters a branch ID and delivery date, and loads the branch/date-scoped runs through `GET /api/v1/admin/delivery-runs`.
2. If needed, the admin generates runs for a branch, date and slot through `POST /api/v1/admin/delivery-runs/generate`.
3. The admin opens a run to inspect `GET /{id}` and its `GET /{id}/pick-list`, then assigns an eligible partner through `PUT /{id}/assign`.
4. After assignment, the admin dispatches the loaded run through `POST /{id}/dispatch`.
5. After the partner resolves all stops and records each required COD collection, the admin enters the physical cash deposit and closes the run through `POST /{id}/close` with `{ cashDeposited }`.
6. The UI displays backend-calculated expected cash, deposited cash and variance. The backend rejects unresolved stops, missing COD collection, invalid lifecycle state, insufficient permissions or branch mismatch.

The screen is committed on `feature/dairyos-mobile-apps`. Frontend build and live PostgreSQL-backed workflow verification are pending. It does not implement photo bytes upload, partial delivery quantities, SMS or online payment gateway flows.

## Admin inventory operations workflow

1. Admin opens Inventory and selects a branch (or leaves it blank to view the authorized business scope where supported).
2. Stock balances show available, reserved and dispatched quantities, SKU/product and low-stock threshold.
3. Transactions view loads the branch ledger and can be filtered by variant ID; reservations view shows active order-item reservations.
4. Low-stock and seven-day expiry tabs surface operational alerts.
5. A user with `STOCK_ADJUST` can record an inbound or outbound adjustment using branch ID, variant ID, positive quantity and mandatory reason. The backend enforces branch access and records the stock movement.

The UI is committed on `feature/dairyos-mobile-apps`; frontend build and API acceptance are pending. Opening stock, wastage and transfer lifecycle still need dedicated UI workflows.


## Mobile visual design system update — 31 December 2026

The customer and delivery Expo apps now share a glass-inspired visual language but retain distinct identities. Customer uses a deep botanical-green and mint palette; Delivery uses midnight navy with electric-mint accents. Shared page shells use layered ambient glow, translucent surfaces, subtle borders, rounded inputs and buttons, high-contrast typography and pressed states. Both tab bars use compact icon-led active states. Customer home presents the fresh-dairy proposition and shortcuts to shopping, cart, subscriptions, orders and account; Delivery home presents shift attendance, live run metrics and assigned-run shortcuts. The refresh preserves the existing Expo Router paths, auth flow and API behavior. Customer catalogue/order history and delivery runs/run detail/history have also been given dark glass surfaces while preserving their existing API and workflow logic. Cart, checkout, subscriptions, addresses, billing and profile surfaces still need visual consistency work. TypeScript checks, Expo exports and Android visual/accessibility testing are required before calling the redesign verified.


## Delivery profile and history update — 31 December 2026

Delivery partner profile: load authenticated account, display name and registered phone, confirm sign-out, clear session and return to OTP login. Delivery history includes current and prior business dates; verify against live backend.


## Unified validation workflow

On pull requests and feature-branch pushes, GitHub Actions runs Maven tests, admin frontend build, and customer/delivery TypeScript checks plus Android Expo exports. The export API URL is a placeholder and is not a live backend connection. After CI passes, start PostgreSQL/backend, configure each mobile app with the laptop LAN API URL, and execute authenticated customer and delivery workflows on a device. Current package manifests declare Expo SDK 54; reconcile with the installed Expo Go version before device testing.


## Navigation and initial-stock workflow

Delivery partner selects Navigate to customer on a stop; the app opens a maps directions URL containing the stop address. Admin selects Initial stock in Inventory, enters branch, variant, positive quantity and mandatory audit reason; the existing adjustment endpoint records an ADJUSTMENT_IN with an Opening stock reason. This does not enforce one-time opening balances or replace a dedicated opening-stock operation.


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


## Full development test-data setup — 1 January 2027

From the repository root, run:

\`\`\`powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -d dairy_db -f "scripts\seed_full_test_data.sql"
\`\`\`

The script includes the sample catalogue and delivery fixtures, then raises available stock to at least 100 units for every active variant at every active branch. It creates expiry batches for expiry-tracked products and matching OPENING inventory transactions. It is repeat-safe and development-only.

For customer checkout, sign in with an existing real customer account assigned to an active branch, save an address with pincode \`400001\` or \`400002\`, select a delivery slot from that same branch, and order an available variant. The script deliberately does not create users/passwords/OTP sessions or synthetic orders, payments, subscriptions, delivery runs, invoices or attendance; use the application workflows to generate those records and preserve their business invariants.

After execution, inspect the final stock summary printed by the script. Do not consider the test data verified until the SQL completes successfully and the customer checkout is tested locally.


## Frontend visual system and UI acceptance — 1 January 2027

The three clients intentionally serve different users but follow clear visual rules:

- **Admin web portal:** dark forest-green operations workspace; DM Sans for body/UI text and Manrope for display headings. Dense operational tables and controls must remain readable, with clear hierarchy, responsive overflow/filter behavior and visible keyboard focus.
- **Customer app:** dark-green consumer experience, consistent across home, catalogue, cart, addresses, orders, subscriptions and profile. Use readable body copy, high-contrast form fields and selected states, and preserve safe-area/tab navigation.
- **Delivery partner app:** dark-navy field-operations experience with mint action accents. Prioritize large, clear status and action labels, readable stop information, safe-area spacing and one-handed touch targets.
- Keep each app's palette distinct where it communicates its role; do not force the admin, customer and delivery experiences into one identical color scheme.
- Status-bar icons must contrast with the dark app surfaces. Interactive states must remain perceivable without relying on color alone. Respect reduced-motion and system text scaling.
- A source-level visual pass increased admin typography/readability, aligned the customer cart/address/subscription surfaces to the customer theme, and corrected light status-bar icons on both mobile apps.
- Acceptance requires admin build/lint, both mobile typechecks, and route-by-route responsive/device inspection. Until those checks are run, these changes are not considered visually or functionally verified.


## Admin delivery scheduling flow — UI refinement 1 January 2027

1. Admin opens **Deliveries** and chooses an active branch, delivery date and active delivery slot from backend-loaded selectors.
2. Admin generates delivery runs for that branch/date/slot. The backend groups eligible scheduled orders according to its delivery-area rules; no eligible orders should be communicated as an empty state, not a successful-looking empty result.
3. Admin opens a generated run, reviews its stops and pick list, then selects an active and activated delivery partner belonging to the same branch.
4. Backend validates assignment and eligibility; after assignment, admin loads/dispatches the run according to the backend state machine.
5. Delivery partner executes stops; run closure reconciles COD after backend stop/collection checks.

The admin UI now loads branch/slot/partner choices from API data instead of requiring typed IDs and renders record details as labeled fields rather than raw JSON. Verify the real generated-run status, order eligibility, partner-area coverage and end-to-end delivery app handoff before considering this workflow complete. Backend remains authoritative for all state transitions.

- A newly generated run starts in `PLANNED`. Admin assigns a partner while the run is `PLANNED` (or changes the partner while `ASSIGNED`); backend then transitions the run to `ASSIGNED`. The admin UI exposes assignment for these valid states when no partner is currently assigned.

## Admin frontend build verification follow-up — 1 January 2027

After pulling the Delivery Runs unused-import cleanup, run `npm run build` from `frontend/` (`tsc -b && vite build`). The previous build reported TS6133 for unused `useMemo`, `MapPin` and `Clock3` imports in `DeliveryRunsPage.tsx`; these imports have been removed. The build remains unverified until this command completes successfully.


## Branch manager delivery-run authorization — 1 January 2027

1. Flyway V18 inserts the `DELIVERY_MANAGE` permission into `role_permissions` for the existing `BRANCH_MANAGER` role, matching the role already permitted by the admin delivery controller.
2. Restart the backend and allow Flyway to apply the migration.
3. Sign out and sign in again: JWT permissions are embedded at login, so an existing access token will not gain the new permission automatically.
4. Retry `POST /api/v1/admin/delivery-runs/generate`. The endpoint continues to enforce the admin role, delivery permission and branch-access checks.
5. Verify with an authenticated `/api/v1/auth/me` request and an end-to-end generation test. Migration/API verification is pending; do not assume the fix is active until these steps pass.


## Delivery-run generation troubleshooting and behavior — 1 January 2027

1. Admin selects an authorized branch, delivery date and a slot belonging to that branch.
2. Backend loads orders for the selected branch/date, narrows them to the selected slot and `SCHEDULED` status, excludes orders without a delivery-area assignment, and excludes orders already attached to a delivery stop.
3. Eligible orders are grouped by delivery area and persisted as `PLANNED` runs with scheduled stops.
4. If no order qualifies, the API now returns a validation error with counts for branch/date matches, slot matches, scheduled orders, missing delivery areas and orders already in runs. The Admin page displays that message instead of showing an ambiguous successful empty state.
5. To create eligible test data, use the customer app or Admin order workflow to place an order for the same branch/date/slot and an address assigned to an active delivery area. The development seed scripts create catalogue, stock, areas and slots; they intentionally do not create fake customer orders.
6. Verification remains pending until a real local scheduled order is generated into a run and the resulting stops are checked.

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


## Branch Manager delivery workspace and dispatch workflow — 1 January 2027

1. Branch Manager opens **Deliveries** from the left navigation. The page uses the authenticated branch scope.
2. Select the branch, date and active slot, then generate runs from eligible scheduled orders.
3. Open a `PLANNED` run and assign an active, activated partner from the same branch. Backend assignment changes it to `ASSIGNED`.
4. Open the `ASSIGNED` run and choose **Load & dispatch run**. The existing dispatch endpoint performs inventory dispatch checks and changes the run to `LOADED`.
5. The Delivery Partner app can then start the `LOADED` run. After execution, the Branch Manager can close an `IN_PROGRESS` run and record deposited COD for backend reconciliation.
6. If delivery actions are unavailable, verify Flyway V18 has applied and sign in again so the JWT includes `DELIVERY_MANAGE`. Backend permission and branch ownership checks remain authoritative.

The Deliveries screen received responsive styling refinements and a clearer dispatch-ready state. Build and real PostgreSQL/mobile workflow verification remain pending.

- The Deliveries workspace displays date-scoped operational counts for total, assigned, loaded and in-progress runs above the schedule table. Counts are derived from backend-returned runs and do not replace backend state validation.


## Delivery operations order register — 1 January 2027

The Branch Manager's **Deliveries** page now combines run operations with an order fulfilment register:

1. Select branch/date/slot and generate runs from eligible scheduled orders.
2. Assign an active branch partner, dispatch the run, and reconcile COD after all stops finish.
3. Use the order register to filter SCHEDULED, ASSIGNED, OUT_FOR_DELIVERY, DELIVERED, FAILED and RETURNED orders.
4. Open an order to inspect the saved item/quantity/unit-price/line-total snapshots, tax, delivery fee, discount and final total.
5. Review the order status audit timeline with backend-recorded reasons and timestamps.

The historical item prices are the amounts charged on that order. Product catalogue price-change history is a separate feature in Product management. Build and live API verification remain pending.


## Delivery Partner order-level history and price workflow — 1 January 2027

1. Partner opens **History** to see individual stops marked `DELIVERED` or `FAILED` across their past runs, with order number, run number, delivery date, order amount, payment mode and delivered timestamp/failure note.
2. Partner selects a history row to open its run details. The stop displays the saved order item snapshots (name, quantity, charged unit price, tax percentage and line total), subtotal, tax, delivery fee, discount, payment status and final order total.
3. The backend returns this summary only through the authenticated partner run endpoint after checking that the requested run belongs to the current partner. The mobile app does not use the broader Admin order endpoint.
4. Verification remains pending: Maven tests, Delivery App TypeScript check, and live API/device tests for delivered/failed records, price reconciliation and cross-partner access.


## Customer order history and billing workflow — 1 January 2027

1. Customer opens **Orders** to view their own order list, delivery date, current status, payment mode/status and total amount.
2. Customer expands **View full bill & order details** to inspect each saved item name, quantity, charged unit price, tax percentage, line total and delivered quantity.
3. The bill summary displays subtotal, tax, delivery fee, discount and final total. These are the historical values saved when the order was placed, not today's catalogue price.
4. Customer can cancel an order while its status is `SCHEDULED`, subject to the existing backend delivery-slot cutoff validation.
5. The screen uses the authenticated customer orders endpoint, which scopes results to the logged-in customer. Typecheck and live-device verification remain pending.


## Customer Orders TypeScript fix — 1 January 2027

The customer Orders screen had two `link` properties in its `StyleSheet.create` object, which caused TypeScript `TS1117`. The redundant definition has been removed and the original padded mint link style retained. Pull the latest branch and run `npm run typecheck` from `customer-app`; verify the order list, full bill expansion and scheduled-order cancellation on device. Source correction is committed, but local compile/device acceptance remains pending.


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

## Customer app — Home and Shop experience

1. Customer opens Home and sees the DairyOS identity, product discovery, category shortcuts and a live selection of available catalogue items.
2. Home loads active categories from `GET /api/v1/customer/catalog/categories` and products from `GET /api/v1/customer/catalog/products`; category selection deep-links to Shop.
3. Shop searches product names, filters by category, sorts by available variant price and presents product imagery and selectable pack sizes.
4. Adding a variant writes to the existing secure local cart; the cart count is refreshed when the screen regains focus. Checkout remains on the existing backend-priced order flow, which validates current price, stock and delivery eligibility.
5. Product/category imagery is sourced from the catalogue `imageUrls` / `imageUrl` fields. Missing images use a local UI fallback; no product price or catalogue entry is hardcoded.

The UI implementation does not itself verify catalogue completeness, image hosting, typecheck or device behavior. Those checks remain in `02_remaining_modules.md`.


## Customer app session bootstrap and API connectivity — 2 January 2027

The customer app uses the protected customer catalogue endpoints; catalogue authorization remains customer-role protected and is not made public by this change. At app startup, the client now checks the saved session and attempts to validate/restore it before choosing the login or tab route. When an access token expires, a 401 triggers one shared refresh-token rotation request and retries the original protected request. A temporary network error must not erase stored credentials; only an explicit 401/403 from refresh invalidates the local session.

The Android Expo config now permits cleartext HTTP for local development builds, and development logs report request URL, status, network error details and whether an access token exists (never the token itself). The local API base URL used for the current device test is `http://192.168.7.13:8081/api/v1`. This LAN URL is development-only; production must use HTTPS and a deployed API hostname.

**Verification is still required:** run the customer app TypeScript check, rebuild the Android development client to apply native cleartext settings, and test login, app restart, token refresh, protected catalogue loading and recovery from temporary connectivity loss. Expo Go may not apply the project's native Android cleartext setting.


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
