# Dairy Management System — Remaining Modules and Roadmap

**Status snapshot:** 31 December 2026 — updated after PR #11 merge

## Authoritative remaining-work status — 31 December 2026

**Merged baseline:** PRs #1–#11 are merged into `master`. Modules 1–10 have substantial backend implementations; the list below is the outstanding completion and production-readiness backlog, not a list of entirely unimplemented modules.

### Immediate priority — stabilize the merged backend
1. Pull the latest `master` and run `.\mvnw.cmd test` on that exact commit.
2. Verify GitHub Actions CI. The PR #11 run was waiting for a GitHub-hosted runner at merge time; no CI pass is claimed.
3. Apply Flyway migrations V15 and V16 against a representative PostgreSQL database; check existing data for conflicts with new unique indexes.
4. Add/run PostgreSQL integration and concurrency tests for order idempotency, delivery-run generation, stock reservation, refunds and invoice uniqueness.
5. Correct any regressions found on the merged baseline before starting new features.

### Backend feature gaps
- **Orders:** expand tests for serviceability, valid order creation, cancellation and inventory rollback, customer ownership, branch authorization, pagination and filtering. Exercise idempotency under concurrent requests.
- **Subscriptions:** test effective-dated item changes and ownership; add cross-instance scheduler locking, observable job history, retry/recovery policy and scheduler concurrency tests.
- **Delivery:** implement item-level partial delivery/returns, partner capacity rules and explicit stop sequencing/reordering; verify run-lock behavior. Add actual photo/signature object-storage upload (the current proof flow stores metadata/HTTPS URL).
- **Billing/payments:** select a payment provider, implement payment initiation and signed webhook verification, make webhook processing idempotent, and test refund/reconciliation/invoice flows. Provider credentials are required.
- **Reporting:** add sales, customer, inventory and delivery reports with date filters and exports; test calculations and branch scoping.
- **Notifications:** replace development OTP mock logging with a real SMS provider before production. Do not log OTPs or secrets.

### Frontend and release work
- Build the React admin web panel.
- Build the customer ordering/subscription application.
- Build the delivery-partner application.
- Integrate each frontend with the documented APIs and enforce authorization on the backend.
- Complete security review, environment/secret configuration, monitoring, backups, deployment and end-to-end acceptance testing.


This is the implementation roadmap for the complete dairy-management product. It separates already merged work from work that remains to be designed, implemented, tested and integrated. The detailed scope of optional features should be confirmed before implementation.

## 1. Current implementation status

- Modules 1 and 2 (authorization, staff, delivery partners and OTP security) are merged.
- Module 3 (supplier and procurement) is merged in PR #7.
- Module 4 (inventory completion) is under implementation on `feature/module-4-inventory-completion`; tests and review are pending.
- Continue with the feature branch workflow. Do not merge without test review and explicit approval.

## 2. Phase 1 — Complete the platform foundation

Some of this foundation is already implemented; finish only the gaps confirmed against the repository.

- Business profile and business settings.
- Branch creation, update, activation/deactivation and branch configuration.
- Delivery areas and delivery slots, including cut-off rules.
- Product catalogue: categories, products, variants, units, pricing history, tax and images.
- Customer administration and customer self-service profile/address management.
- Common API conventions: validation, consistent errors, pagination, OpenAPI/Swagger, audit fields and logs.
- Idempotency for operations that may be retried.
- Device/session and notification-token handling where required.
- Admin web frontend and customer-facing application integration.

## 3. Phase 2 — Core operations

### 2A. Inventory management

- Branch-level stock balances.
- Append-only stock transaction/ledger records.
- Opening stock and authorized stock adjustments.
- Wastage and reason tracking.
- Stock reservation and release for orders.
- Batch tracking, expiry dates and FEFO (first-expiry, first-out) picking where applicable.
- Inter-branch stock transfers and returns.
- Low-stock, expiry and shortage alerts.
- Transactional/concurrency protection so simultaneous orders cannot oversell stock.

### 2B. Suppliers and procurement

- Supplier profiles and contact details.
- Purchase orders and purchase-order items.
- Goods receipt and stock-batch creation.
- Supplier balances/ledger and supplier payments.
- Purchase cancellation/correction rules and document attachments.
- Link every received quantity to the relevant branch, product and batch.

### 2C. One-time orders

- Customer and authorized staff order creation.
- Order items, quantities, prices and delivery details captured as a snapshot.
- Order status state machine and status history.
- Branch, delivery area, delivery slot and cut-off validation.
- Stock reservation, cancellation and stock release.
- Shortage handling and customer/staff notifications.
- Idempotent order creation and safe retry behaviour.

## 4. Phase 3 — Subscription management

- Create subscriptions and subscription items.
- Daily, alternate-day and selected-weekday schedules.
- Pause, resume, skip, modify and cancel subscriptions.
- Effective dates and cut-off enforcement.
- Scheduled order generation for each delivery date.
- Stock reservation and shortage handling for generated orders.
- Job execution history, retries and failure visibility.
- Idempotency so a scheduler retry cannot create duplicate orders.

## 5. Phase 4 — Delivery management

- Delivery areas, slots and delivery failure reasons.
- Delivery planning by branch, area and slot.
- Delivery runs and ordered stops.
- Group orders by route/area and respect partner capacity.
- Assign delivery partners and define stop sequence.
- Generate pick lists and load/dispatch records.
- Delivery-partner APIs for assigned runs and stops.
- Proof of delivery, such as OTP, photo or signature according to business policy.
- Failed delivery reasons, rescheduling, returns and reconciliation.
- Cash collection and run closing/reconciliation.
- Delivery-partner mobile app.

## 6. Phase 5 — Finance and payments

- Append-only customer ledger.
- Charge customers for delivered orders according to the business's billing policy.
- Record gateway payments and verify webhook signatures.
- Manual payment/collection recording with audit history.
- Wallet/advance balance if required.
- Refunds, reversals and adjustments with traceable ledger entries.
- Prepaid and postpaid customer handling.
- Invoices/receipts and overdue balances.
- Supplier payment and supplier balance reconciliation.
- Idempotent payment/webhook processing and daily reconciliation reports.

## 7. Phase 6 — Insights, dashboards and reporting

- Owner dashboard across the business.
- Branch Manager dashboard restricted to the assigned branch.
- Sales, order and delivery-progress summaries.
- Inventory, expiry, shortage and wastage reports.
- Failed-delivery and overdue-payment alerts.
- Customer/subscription growth and retention reports.
- Exportable reports where required.
- Query/index performance review and operational monitoring.

## 8. Frontend applications

### Admin web panel (React)

- Owner/admin and Branch Manager experiences.
- Role/permission-aware navigation and actions.
- Branch, staff and delivery-partner management.
- Product, supplier, inventory, procurement and order operations.
- Subscription, delivery, finance and reporting screens.
- Search, filters, pagination, validation and confirmation dialogs.

### Customer application

- OTP authentication and profile/address management.
- Browse products and prices.
- Select branch/area/slot where applicable.
- Place and track orders.
- Manage subscriptions: pause, skip, resume and cancel.
- View payments, receipts and notifications.

### Delivery-partner application

- Account activation and secure login.
- View assigned runs and stops.
- View customer/delivery instructions needed for the stop.
- Confirm delivery and submit proof.
- Report failed deliveries and returns.
- Record collections and close/reconcile a run.

## 9. Optional enhancements — confirm before adding

These are possible later enhancements, not assumed MVP requirements:

- POS/counter sales.
- Reusable bottle/crate tracking and deposits.
- Advanced route optimization.
- Demand forecasting.
- Milk quality/testing records.
- Customer support tickets.
- Supplier self-service portal.
- Multi-dairy SaaS tenancy.

## 10. Recommended implementation order

1. Close and merge PR #4 and PR #5 safely.
2. Complete remaining platform foundation and catalogue/settings gaps.
3. Implement inventory ledger, batches and reservations.
4. Implement suppliers, purchase orders and goods receipt.
5. Implement one-time orders end-to-end.
6. Implement subscriptions and scheduled order generation.
7. Implement delivery planning, partner assignment and proof of delivery.
8. Implement customer ledger, payments, refunds and reconciliation.
9. Implement dashboards, alerts and reports.
10. Complete and polish the React admin panel, customer app and delivery-partner app against the finalized APIs.

## 11. Definition of done for every feature

- Approved design and clear acceptance criteria.
- Correct database migration through Flyway.
- DTO/entity mapping and validation where appropriate.
- Role, permission, branch and ownership checks.
- Consistent API errors and OpenAPI documentation.
- Audit trail for sensitive business actions.
- Idempotency and concurrency protection where operations can be retried or raced.
- Unit/integration tests, including negative authorization cases.
- Frontend integration and manual flow verification.
- CI/test suite passes; code reviewed; PR merged only after explicit approval.

## Updated implementation status — 31 December 2026

PR #8 (Inventory completion) has been merged into master. The next active branch is `feature/module-5-delivery-proof-reconciliation`.

### Module 5 — Delivery proof and reconciliation (in progress)

Pushed initial delivery reliability safeguards:
- Persist failed/expired OTP attempt counters despite business validation exceptions.
- Enforce OUT_FOR_DELIVERY before a partner can mark a stop failed.
- Prevent closing a run before all stops reach DELIVERED or FAILED.
- Allow run closure only from IN_PROGRESS and reject negative cash deposits.

Still remaining in this module:
- Persist and validate proof records (OTP/photo/signature) and configure a real SMS provider.
- Integrate delivery success/failure with inventory return reconciliation, including partial deliveries.
- Correctly calculate cash expected from cash-collectable orders and reconcile partner collections/shortages.
- Add delivery-run locking, duplicate request protection and PostgreSQL integration tests.
- Add delivery partner attendance if required by the product guide.

### Next priorities after Module 5

1. Complete and test delivery proof, stock/return and cash reconciliation.
2. Customer OTP onboarding and delivery serviceability verification.
3. Order idempotency, cut-off and shortage handling.
4. Subscription effective-date modifications and duplicate-safe scheduler.
5. Payment gateway initiation, signed webhooks and reconciliation.
6. Reports, exports, notifications and audit/idempotency safeguards.
7. Verify and integrate the separate frontend repositories.


## Module 5 implementation progress — 31 December 2026

Branch `feature/module-5-delivery-proof-reconciliation` now includes inventory reconciliation on delivered and failed stops, proof metadata submission for PHOTO/SIGNATURE stops, proof-required completion, persisted OTP attempt counters, stop/run state guards, and COD-only expected cash calculation.

Remaining before Module 5 can be called complete:
- Actual file upload/storage integration (the current proof endpoint accepts an HTTPS storage URL; it does not upload or store bytes).
- Production SMS provider integration for delivery OTP (currently development mock logging).
- Partial delivery quantities and per-item delivered/returned quantity reconciliation.
- Per-stop cash collection capture, deposit variance reporting and ledger integration.
- Delivery partner attendance/check-in/out if confirmed in scope.
- Concurrency/idempotency and PostgreSQL integration tests for run/stop/inventory lifecycle.
- Review and local test pass; PR #9 remains draft and must not be merged prematurely.


### Module 5 — further implementation added
- Delivery partner attendance: check-in, check-out and today's attendance endpoints; unique per partner/business date.
- COD collection: partner records the full COD amount after delivery; the customer ledger records the payment idempotently.
- Run closure checks that every delivered COD stop has a recorded collection, recalculates expected cash from delivered COD stops and exposes deposited-minus-expected variance.
- Inventory reservation row locks are used for delivery completion/return operations.

Remaining enhancements after merged PR #9: actual multipart/object storage upload, production SMS provider, partial delivery/item-level quantity handling, additional cash exception/shortage workflow, and automated tests including PostgreSQL integration/concurrency.


## Module 6 — Customer & Order Management follow-up backlog (PR #10 merged)
- Expand automated tests beyond the initial INACTIVE/BLOCKED customer rejection tests to cover inactive or cross-branch slots, inactive/cross-branch delivery areas, uncovered pincodes and valid serviceable orders.
- Add idempotency for customer order creation, including safe handling of concurrent retries and mismatched request payloads.
- Verify inventory reservation rollback and shortage policy under transaction failures.
- Add customer order pagination/filtering and confirm customer ownership/branch authorization across every endpoint.
- Review cancellation rules, duplicate status updates and order-history consistency.
- Run the Maven test suite (Windows: `.\mvnw.cmd test`) and PostgreSQL integration tests; resolve failures before marking complete.


## Modules 7–10 — coordinated hardening in progress

Branch: `feature/modules-7-10-hardening` (based directly on `master`; PR #10 is merged).

Repository inspection found existing implementations for subscriptions (create/pause/resume/skip/cancel and scheduled order generation), delivery runs (area grouping, assignment, pick lists, dispatch, proof and reconciliation), billing (ledger, manual payments, refunds and invoices), and dashboard calculations. Avoid duplicating these modules; complete their gaps and tests.

Implemented first: added branch-scoped admin report endpoints at `/api/v1/admin/reports/summary` and `/api/v1/admin/reports/alerts`.

Still required before these modules are complete:
- Module 6 follow-up: expanded serviceability/cancellation/rollback/authorization tests, pagination/filtering and PostgreSQL concurrency verification. Basic customer-order idempotency is implemented and still needs tests.
- Module 7: validate schedule date rules, pause/resume effective-date behavior, subscription item changes/effective dates, scheduler duplicate protection across instances, and job-run failure/retry tests.
- Module 8: route sequencing/optimization policy, assignment capacity/eligibility, concurrent run generation protection, partial-delivery quantities, proof file storage and delivery integration tests.
- Module 9: payment gateway initiation and signed webhook verification, duplicate webhook/idempotency handling, refund cumulative-limit and ledger consistency, invoice duplicate prevention and reconciliation tests.
- Module 10: verify report calculations, add missing report APIs/filters/exports as required, enforce branch scoping, and add repository-level queries/tests to avoid loading every row into memory.
- Run local Maven and PostgreSQL integration tests; do not mark any module complete until they pass and review is done.


### Latest implementation progress — Modules 7–10
- Report controller added: branch-scoped dashboard summary and alerts endpoints, with expiryDays constrained to 1–90.
- Subscription creation now validates start/end dates, active slot/area, same-branch serviceability, pincode coverage and weekday values; pause and skip dates are validated and duplicate skip requests remain idempotent.
- Remaining work and test requirements listed above are still open. These changes are not yet locally tested or merged.


## Current remaining-work update — 31 December 2026

PR #10 (Module 6) has been merged into `master`. PR #11 is the active draft for Modules 7–10 and is now based on `master`.

Completed in the latest Module 7–10 hardening batch: subscription eligibility/date/schedule checks; protected branch-scoped report summary/alerts; payment-row locking and cumulative refund validation; mismatched payment idempotency-key reuse rejection; duplicate non-void invoice period prevention; and database-side dashboard filtering/counting. Flyway V15 adds invoice-period and delivery-run uniqueness indexes.

Still required before Modules 7–10 can be called complete:
- Module 7: subscription item add/update/remove with effective dates; scheduled job locking across application instances; explicit failed-job retry/recovery policy and tests.
- Module 8: validate delivery-run uniqueness migration against existing data; partner capacity rules; explicit route/stop reordering; item-level partial delivery and returns; actual photo/signature object storage; integration tests.
- Module 9: provider-specific payment initiation and signed webhook verification (requires a selected gateway and credentials); webhook idempotency; refund/reconciliation tests; invoice/payment pagination and query tests.
- Module 10: additional sales/customer/inventory/delivery report endpoints, date filters and export; verify branch-scope and calculations; repository/query tests.
- Cross-cutting: run ` .\\mvnw.cmd test ` on the latest branch and run Flyway/PostgreSQL integration and concurrency tests. No latest-branch test result is claimed yet.


### Additional remaining-work update
- Effective-dated subscription item replacement is now exposed for customer subscriptions. Automated tests are still required for future dates, existing item versions, overlapping/future versions and subscription ownership.
- Delivery run generation now serializes concurrent requests for the same branch/date/slot using a PostgreSQL transaction-scoped advisory lock, backed by a unique index. Validate the migration against any existing database data and add concurrency tests.
- Added a GitHub Actions Maven test workflow (Java 17 + PostgreSQL 16). Confirm its first PR run and fix any compile, test or migration failures.


### Customer order idempotency update
Customer one-time order creation now requires the `Idempotency-Key` header. The backend stores a SHA-256 fingerprint of the request, returns the existing order for an identical retry, and rejects key reuse with a different customer/payload. A unique database index prevents duplicate records under concurrency; database constraint conflicts return HTTP 409. Flyway V16 adds the key and fingerprint columns/index.

Remaining Module 6 follow-up is now focused on expanded tests (serviceability, valid orders, cancellation/inventory rollback, authorization/ownership, pagination/filtering) and PostgreSQL concurrency verification; the basic idempotency implementation is present but must be tested.


The customer-order idempotency mismatch test has been added. The GitHub Actions workflow is configured for pull requests into master only, with concurrency control to keep the latest PR run. CI is still pending and must be checked.


### Latest compile fix
Resolved the two compile errors reported by the first local test run: the invoice service now calls the repository method with the `StatusNot` suffix, and the subscription repository now exposes `countByStatus`. Run Maven again to discover any subsequent compile/test issues.


## Authentication response handling — 31 December 2026

The merged security configuration now explicitly returns HTTP 401 for unauthenticated requests and HTTP 403 for authenticated users who lack the required role/authority. Both responses use the standard JSON `ApiError` structure. Added MockMvc integration coverage for these two cases. Run ` .\\mvnw.cmd test ` on the updated `master` and confirm GitHub Actions before marking the security verification complete.


## DairyOS frontend implementation backlog — 31 December 2026

The first frontend foundation has been scaffolded under `frontend/` on branch `feature/dairyos-frontend-foundation`. Remaining frontend work:
1. Install dependencies and run `npm run build`; fix TypeScript, lint and browser issues.
2. Verify login, `/api/v1/auth/me`, refresh-token rotation, logout, token storage policy and CORS against the running backend.
3. Implement role/permission-aware navigation and distinct OWNER, ADMIN and BRANCH_MANAGER experiences. The backend remains the authority for access and branch scoping.
4. Replace every placeholder route with real API-backed screens: branches/settings, staff, delivery partners, customers, catalogue, suppliers/procurement, inventory, orders, subscriptions, delivery operations, billing and reporting.
5. Add pagination, filtering, validation, confirmation flows, error/empty/loading states and accessible reduced-motion behavior.
6. Add API integration tests, responsive/browser checks and production build/deployment configuration.
7. Customer and delivery-partner mobile applications remain separate future frontend deliverables; this `frontend/` directory is the admin web application.

The scaffold's dashboard is wired to the existing summary and alert endpoints, but no visual placeholder or mocked data should be presented as a completed business workflow.


## DairyOS frontend module progress — 31 December 2026

**Implemented on `feature/dairyos-frontend-foundation` (PR #13):** Orders and Subscriptions placeholders have been replaced with API-backed list/detail/action workflows. Orders: list, search/status filter, detail, history, valid next-status actions and cancellation. Subscriptions: list, generation job-run history and owner/admin-triggered order generation. These screens have not yet been locally built or verified against a running backend.

**Still remaining:**
1. Run `npm install` and `npm run build`; fix any TypeScript or bundler issues.
2. Verify actual login and API permissions/CORS, then exercise Orders list/detail/history/status/cancel and Subscriptions list/job-runs/generate-orders against local backend data.
3. Implement remaining admin modules: inventory/products, customers, deliveries, branches, staff, delivery partners, procurement, finance/billing and settings.
4. Add pagination and server-side filters if required by real dataset size; validate role/permission combinations with test accounts.


## DairyOS frontend API integration — progress and remaining work

**Implemented on `feature/dairyos-frontend-foundation`:**
- Central admin API client maps the controller endpoints for dashboard, orders, subscriptions, catalogue, customers, branch configuration, inventory, delivery runs, staff, delivery partners, suppliers, procurement and finance.
- Live admin list/create/detail workflows are wired for the primary management screens. The former placeholders for Products, Inventory, Customers, Deliveries, Branches, Settings, Staff, Delivery Partners, Suppliers, Purchases and Finance have been replaced with API-backed screens.

**Still required before calling frontend API integration complete:**
1. Run `npm install` and `npm run build`; fix every TypeScript/lint/build failure.
2. Verify auth refresh, CORS, and each module using real OWNER, ADMIN and BRANCH_MANAGER accounts against the running backend.
3. Complete the dedicated UI actions/forms for product variants and price history, customer address management/status, branch delivery areas/slots/failure reasons, stock opening/adjustment/wastage/transfers/reservations/expiry alerts, delivery run assign/dispatch/close/pick-list, staff role/status/branch changes, delivery partner areas/status/activation resend, purchase receive/cancel and supplier settlement, manual payments/refunds/ledger adjustments/invoice generation.
4. Add server-side pagination/search/filter controls where the controller supports `PageResponse` (staff and delivery partners), rather than relying only on client-side search.
5. Add role/permission-aware action visibility for each mutation; backend authorization and branch scoping remain the security boundary.
6. Exercise success, validation, 401 refresh, 403 forbidden, conflict, empty and network-failure paths. Add automated component/API tests.
7. Customer self-service and delivery-partner operational endpoints are intended for their respective mobile applications, not this Owner/Admin/Branch Manager web frontend.


## Frontend refinement follow-up — 31 December 2026

The login now includes a lightweight emerald particle-ray background, and the admin shell has a functional navigation search with Ctrl/Cmd+K and Escape behavior. The fake notification control and hardcoded service-health claim were removed.

Still required:
1. Run `npm run build` and lint on `feature/dairyos-frontend-foundation`; fix every reported issue.
2. Check the login animation on a WebGL2-capable and lower-powered device, plus reduced-motion and mobile viewport behavior.
3. Verify navigation filtering, Ctrl/Cmd+K focus, and Escape clearing.
4. Continue dedicated API-backed module actions, role/permission visibility, and end-to-end testing listed above. Visual polish does not mean those workflows are complete.


## Frontend audit follow-up — 31 December 2026

**Fixed in the feature branch:** CI cache setup against the missing lockfile, duplicate TypeScript config properties, role-inaccessible Categories/Suppliers navigation and routes, branch-manager job-run refresh, Orders permission visibility, refresh-token concurrency/stale-401 handling, query-cache clearing on session expiry/sign-out, false zero dashboard metric, local delivery-date calculation, numeric form validation, and login reduced-motion/WebGL fallback behavior. Added ESLint and a CI lint step.

**Still to verify / implement:**
1. Frontend CI run #45 passed ESLint and the production build for the latest frontend source commit (`ac0d00a`). Live backend and browser verification remains outstanding.
2. Run the frontend locally against the running backend and verify login, expired-token refresh, simultaneous 401 responses, logout during network failure, and OWNER/ADMIN/BRANCH_MANAGER route access.
3. Verify mobile navigation search, reduced-motion behavior, and the login fallback on a device/browser without WebGL.
4. Complete dedicated workflows that the generic admin screen does not yet expose: product variants/pricing/availability, customer addresses/status, branch areas/slots/failure reasons, stock opening/wastage/transfers/reservations/alerts, delivery pick-list/assign/dispatch/close, staff/partner updates and pagination, purchase receive/cancel/supplier settlements, refunds/ledger adjustments/invoice generation.
5. Add automated component/API tests and a committed npm lockfile for reproducible installs. CI currently uses `npm install` without caching because no lockfile exists.
6. Perform live API verification for each role and each mutation. GitHub CI builds the frontend but does not validate live backend authorization, CORS, or response payloads.

- Latest UI status indicators now reflect actual query loading/errors; the login no longer advertises an unverified encryption strength. Confirm these final refinements in the latest CI run.


Frontend authentication follow-up — 31 December 2026

- [ ] Pull and locally build the latest `feature/dairyos-frontend-foundation` commit.
- [ ] Verify logout clears both sessionStorage tokens, React user state and React Query cache, then displays the login screen without a redirect loop.
- [ ] Verify successful login returns to the workspace and `GET /api/v1/auth/me` restores the session after a page reload.
- [ ] Verify access-token expiry triggers one refresh rotation and retries protected requests; verify refresh failure ends the session cleanly.
- [ ] Re-test `GET /api/v1/admin/delivery-partners` after login and distinguish 401 authentication failure from 403 role/permission denial.
- [ ] Add automated tests for logout, unauthorized-event handling and login-route redirects.


## Frontend polish remaining — 31 December 2026

- Dedicated Delivery Partners management screen is implemented on `feature/dairyos-frontend-foundation`; verify list filters/pagination, creation + activation OTP, profile edits, branch transfer, area assignment and status transitions against a running backend.
- Run frontend lint/typecheck/build and manually verify login/logout, 401 handling, responsive navigation and all admin workflows. Do not mark frontend production-ready until these checks pass.


## Delivery-partner roster regression follow-up — 31 December 2026

- Verify `GET /api/v1/admin/delivery-partners?page=0&size=10&sort=user.fullName,asc` returns HTTP 200 for an ADMIN and an empty page when no partners exist.
- Verify search, branch/status filters and pagination still work with the nested `user.fullName` sort path.
- Run `.\mvnw.cmd test` and the frontend lint/build; add a repository/service integration test for sorting delivery partners by the associated user's full name if test infrastructure permits.
- Confirm the frontend no longer interprets this server-side query exception as a session-expiry event. The exception was a query failure after successful authentication, not an invalid JWT.


## Delivery-partner search query regression — verification pending

- [ ] Verify the roster endpoint with no search term; the search parameter must be sent as an empty string and the query must not produce PostgreSQL `lower(bytea)`.
- [ ] Verify name, phone, email, vehicle-number and license-number searches with a non-empty term.
- [ ] Verify branch/status/area filters and pagination together with both empty and non-empty search terms.
- [ ] Run `.\mvnw.cmd test` and confirm the result before closing this item.


## Frontend audit follow-up — delivery-partner branch transfer

- [ ] Manually test transferring a partner from Branch A to Branch B and verify the drawer loads only Branch B's delivery areas. Frontend CI lint/build and Maven tests passed on commit `e77e7d5f18266a0afbc615cf276c0ed3ae5b9ca0`.
- [ ] Assign a Branch B area and confirm the backend accepts it; verify old Branch A area assignments are cleared.
- [ ] Verify status cards are understood as current-page counts, while the registered partner count is the server total.


## Frontend authorization regression checks

- [ ] Verify OWNER, ADMIN and BRANCH_MANAGER accounts can enter the admin workspace.
- [ ] Verify CUSTOMER and DELIVERY_PARTNER accounts cannot enter the admin workspace and can sign out from the restricted screen.
- [ ] Verify a signed-out user visiting a protected route is redirected to login without a redirect loop.


## Staff admin list — PostgreSQL blank-search regression

The staff list must normalize an absent or blank search query to an empty String, not Java `null`. Its JPQL no-search condition must use `:search = ''`, matching the delivery-partner search fix. Using `:search is null` alongside `lower(concat(..., :search, ...))` can trigger PostgreSQL parameter inference as `bytea` under Hibernate, producing a query failure. The fix is committed on the DairyOS frontend feature branch; Maven/PostgreSQL verification and a live authenticated request remain required.


## Staff search PostgreSQL parameter typing — follow-up fix

The first blank-string change did not eliminate PostgreSQL's `lower(bytea)` error because Hibernate still generated a concatenation expression around the bound search parameter. The staff search now lowercases the search text in Java and passes a complete `%term%` pattern as one non-null String parameter. JPQL compares each lowercased database field directly with `:searchPattern`; it no longer applies SQL `lower()` or concatenation to the bound parameter. Empty search uses an empty string and bypasses text matching. Rebuild/restart the backend after pulling this commit, then verify the staff list against PostgreSQL.


## Delivery-partner search PostgreSQL regression — follow-up fix — 31 December 2026

The initial `:search = ''` change did not eliminate the PostgreSQL `lower(bytea)` failure because Hibernate still built `concat('%', :search, '%')` around the parameter. The repository now accepts a non-null `searchPattern` prepared in Java (lowercase, with surrounding wildcards) and compares it directly against lowercased user/profile fields. This applies to name, phone, email, vehicle number and license number. Verify the fix with Maven tests and an authenticated request with no search term, then repeat with a non-empty search term.


- [ ] Verify the delivery-partner list query after replacing the collection join/`DISTINCT` with an `EXISTS` area filter. Test pagination and `user.fullName` ascending/descending sorting, both with and without an area filter, against PostgreSQL; run the full Maven test suite.

## Delivery-partner mobile number input normalization — 31 December 2026

The Delivery Partners create form accepts a 10-digit Indian mobile number and common pasted variants with a `+91` country prefix or leading `0`. It strips formatting, normalizes the value to the backend's 10-digit representation, and validates that the normalized number begins with 6–9. The frontend submits only the normalized 10-digit value. Verify plain 10-digit, `+91`-prefixed and `0`-prefixed inputs against the backend, including rejection of invalid lengths and prefixes.

## Delivery partner area assignment collection fix — 31 December 2026

`DeliveryPartnerService.updateAreas` now mutates the managed Hibernate areas collection in place (`clear` then `addAll`) instead of replacing it with a potentially immutable `Set.of()` result. Empty area resolution returns a mutable set. This avoids Hibernate merge attempting to clear an immutable Java collection during repository save. Verify assigning one or more areas and clearing all assigned areas; confirm the join table and response are correct.

## Essential remaining work — prioritized release checklist

**Current baseline:** PR #13 is merged into `master` (merge commit `ef3414d3da9dd03f88e818c9cf7d90b4162c0cb7`). The React admin frontend exists and has API-backed screens, but end-to-end verification and several dedicated workflows remain. This list is the active prioritized backlog and supersedes older statements in this file that say PR #13 is still open or that all admin routes are placeholders.

### P0 — Authentication and OTP completion
1. Decide and document which user journeys require OTP: customer sign-in, staff/delivery-partner account activation, or both. Keep the admin portal's password login unless OTP for admins is explicitly required.
2. Build the customer-facing OTP UI: enter phone → request OTP → show expiry/resend state → enter OTP → verify → persist session → load customer profile → redirect to customer experience. Backend endpoints already exist at `/api/v1/auth/customer/otp/request` and `/api/v1/auth/customer/otp/verify`; do not recreate them.
3. Complete staff/delivery-partner activation UI: request/resend activation OTP, verify it, set credentials where required, and handle expired/locked/invalid OTP states. Confirm the exact existing backend activation contract before implementation.
4. Integrate a real SMS provider (MSG91 or another selected provider) through configuration/secrets. Keep console OTP logging development-only; never log OTPs, tokens or provider secrets in production.
5. Test login, `/auth/me`, access-token refresh/rotation, logout, expired/invalid tokens, 401 vs 403, role redirects and session cleanup. Verify CORS and token storage policy.

### P1 — Finish and verify the admin web workflows
1. Run frontend install, lint, TypeScript check and production build on current `master`.
2. Test with real OWNER, ADMIN and BRANCH_MANAGER accounts; verify backend role, permission and branch enforcement.
3. Complete dedicated mutation workflows not fully exposed by the generic admin pages:
   - Products: variants, availability, pricing and price history.
   - Customers: address create/edit/delete and customer status.
   - Branch settings: delivery areas, slots, cut-off and failure reasons.
   - Inventory: opening stock, adjustments, wastage, reservations, transfers, returns and expiry/shortage alerts.
   - Delivery: pick lists, assign partner, dispatch, proof, close run and cash reconciliation.
   - Staff/partners: role/status/branch updates, activation resend, pagination and filters.
   - Procurement: receive/cancel purchases and supplier settlement.
   - Finance: manual payments, refunds, ledger adjustments and invoice generation.
4. Verify every list/create/edit/status/financial mutation with loading, empty, validation, conflict, 401, 403 and network-error handling. Add component/API tests.

### P2 — Close backend business-logic and reliability gaps
1. Orders: test idempotency (including concurrent retries and mismatched payloads), valid serviceability, customer ownership, branch authorization, cancellation and stock rollback.
2. Inventory: PostgreSQL concurrency tests for reservations, transfers, returns and stock adjustments; verify no overselling and correct ledger/batch balances.
3. Subscriptions: test effective-dated item changes, pause/skip/cut-off behavior, scheduler duplicate protection across instances, failed-job visibility and retry/recovery.
4. Delivery: add item-level partial delivery/returns, define route sequencing and partner capacity rules, and test run/stop/inventory/cash reconciliation under retries and concurrency.
5. Finance: select a payment gateway, implement payment initiation, signed webhook verification, idempotent webhook processing, refund limits, ledger consistency and settlement reconciliation.
6. Reports: add required sales/customer/inventory/delivery/finance filters and exports; verify calculations and branch scoping.

### P3 — Production readiness and release
1. Replace mock SMS with production SMS; configure real object storage for delivery photos/signatures.
2. Verify Flyway V15/V16 against representative PostgreSQL data; resolve existing-data conflicts before applying unique indexes.
3. Run full Maven tests (` .\\mvnw.cmd test ` on Windows), frontend lint/typecheck/build, PostgreSQL integration tests and concurrency tests; confirm GitHub Actions is green on current `master`.
4. Add security review, secret/environment configuration, rate limits, audit coverage, backups, monitoring, alerting and error tracking.
5. Deploy backend, database and admin frontend; verify health checks, migrations, CORS, HTTPS, logs and rollback procedure.
6. Run end-to-end acceptance tests for owner/admin/branch manager, customer OTP, staff activation, delivery partner activation, order-to-delivery, subscriptions and payment/refund.

### Recommended execution order
**OTP/authentication integration → admin workflow verification/completion → backend PostgreSQL and concurrency hardening → SMS/payment/media integrations → deployment and end-to-end acceptance.**

### Explicitly not required right now
- Do not rebuild modules that already exist.
- Do not create a second copy of customer OTP or activation APIs; integrate with the existing contracts.
- Do not build optional POS, crate/bottle tracking, advanced forecasting or multi-tenant SaaS until the core release is stable and those features are approved.
- Do not call the product production-ready while OTP is console-only, payment/media integrations are missing, or end-to-end tests remain unverified.

