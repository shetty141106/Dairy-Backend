# Dairy Management System — Remaining Modules and Roadmap

## Mobile application backlog — 31 December 2026

Foundation scaffolds exist on `feature/dairyos-mobile-apps`; the following are NOT complete.

1. Verify actual backend DTOs/routes and role authorization; customer OTP, delivery partner self-service activation/login and secure token persistence/refresh rotation are implemented in the current feature increment but still require backend tests, mobile typecheck and device/API verification.
2. Customer: catalogue, cart, idempotent order placement, history/tracking, subscriptions (pause/resume/skip/vacation), wallet/ledger, payments, profile/address and notifications.
3. Delivery: assigned runs/stops, navigation, proof and OTP confirmation, failure reasons, attendance, cash collection and history.
4. Integrate production SMS, payment gateway and verified webhooks, maps, push notifications and proof storage. Never log raw OTP or secrets.
5. Run backend tests and mobile typecheck/device tests; add lockfiles and CI; verify Android builds and iOS where applicable.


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
3. Complete the dedicated UI actions/forms for product variants and price history, customer address management/status, branch delivery areas/failure reasons (the delivery-slot management screen is implemented; live verification remains pending), stock opening/adjustment/wastage/transfers/reservations/expiry alerts, delivery run assign/dispatch/close/pick-list, staff role/status/branch changes, delivery partner areas/status/activation resend, purchase receive/cancel and supplier settlement, manual payments/refunds/ledger adjustments/invoice generation.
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

### Mobile integration — current increment
Customer and delivery Expo apps now include SecureStore token persistence, serialized refresh-token rotation, role-aware login, customer OTP, live catalog/orders/subscriptions/profile/address/invoice reads, and delivery attendance/run/stop reads and actions. Mobile UI uses shared premium green cards, loading and retry states. Local API URL must be configured with the LAN IP. SDK 58 dependency alignment, order/subscription creation forms, address editing, wallet transaction detail, proof/cash/failure forms, delivery history and device testing remain open. Do not claim production readiness until typecheck and real-device end-to-end tests pass.


## Customer mobile catalogue and address flow — implementation added, verification pending

- [ ] Pull latest `feature/dairyos-mobile-apps` and run `npm run typecheck` in `customer-app`.
- [ ] Start Expo and verify catalogue returns active products; test both populated and empty catalogue states and API error/retry state.
- [ ] Verify variant pack size, unit, selling price, MRP and availability match the API response.
- [ ] Verify address list, create, edit, set-default and delete using a CUSTOMER account; confirm server-side validation and that changes persist after app restart.
- [ ] Test invalid pincode and required fields; confirm the backend rejects invalid input and the app displays the response.
- [ ] Confirm the new Addresses tab is visible and opens the same address-management screen.
- [ ] If the catalogue is empty with HTTP 200 and an empty list, seed/activate products in the admin portal; do not fabricate products in the mobile app.
- [ ] Run these checks on a physical Android device with the backend reachable over LAN. Typecheck/build and real-device verification remain outstanding.


### Mobile API URL configuration correction

Both mobile `.env.example` files now include the `/api/v1` context path because the Axios client appends controller-relative paths such as `/customer/catalog/products` and `/customer/addresses`. For a physical Android device, replace the emulator host with the laptop's LAN IPv4 address while retaining port 8081 and `/api/v1`. The address screen is mounted directly under the pathless customer tabs group (there is no duplicate root-level address route).

## Delivery-partner mobile OTP login — verification and production follow-up

- Run backend Maven tests and add tests for active delivery partner success, wrong/expired OTP, attempt persistence, rate limiting, inactive accounts, customer/staff rejection and no account creation.
- Run `npm run typecheck` in `delivery-app` and verify request/verify flow on a device.
- Replace development mock OTP logging with the configured production SMS provider before release; never log raw OTPs in production.
- Verify cold launch and authenticated launch routing on a physical Android device after pulling the delivery-app entry-route fix; run `npm run typecheck`.


## Delivery OTP public security routes — 31 December 2026

Confirmed and fixed the Spring Security authorization gap: `/api/v1/auth/delivery/otp/**` is now included in the existing public authentication matcher alongside customer OTP routes. This permits only the OTP request/verify HTTP routes to pass the URL authorization layer without an existing JWT; delivery account eligibility and OTP verification remain enforced by `AuthService`. All other routes continue to use the existing role rules and `.anyRequest().authenticated()`. Restart the backend and verify request + verify endpoints; run `./mvnw test` (or `mvnw.cmd test` on Windows).

## Delivery-partner activation resend role verification

- [ ] Verify activation OTP resend as OWNER and ADMIN; the action should be visible and succeed for an eligible pending account.
- [ ] Verify the action is hidden for BRANCH_MANAGER and a direct request remains forbidden by backend authorization.
- [ ] Confirm the mock activation OTP appears in the backend console; real SMS provider integration remains separate work.


## Delivery partner activation verification — 31 December 2026

The app exposes first-time activation for inactive delivery accounts: registered phone → request activation OTP → verify OTP → account becomes active → normal delivery OTP login. No password is created for a delivery partner. The public request endpoint is limited in the service layer to `UserType.DELIVERY` and the existing pending/inactive/no-password eligibility rule. STAFF activation still uses its activation-token/password-setup flow. Remaining: run Maven tests, run delivery-app TypeScript typecheck, verify invalid/unknown/active/non-delivery phone rejection, verify mock OTP from backend console, and complete the flow on a device. Replace mock console SMS with a real provider before production.


## Delivery partner activation — passwordless OTP flow — 31 December 2026

The delivery-partner first-time activation flow no longer asks the partner to create a password. Staff activation retains its existing password-setup step. Successful activation OTP verification directly marks the account ACTIVE/ACTIVATED; subsequent access uses the dedicated delivery login OTP endpoints. Remaining verification: Maven tests, delivery-app typecheck/build, and live activation → login testing. Replace the development mock SMS logger with a production SMS provider before release.


## Delivery-login OTP database constraint — 31 December 2026

Added Flyway V17 to include `DELIVERY_LOGIN` in PostgreSQL's `otp_requests_purpose_check` constraint alongside LOGIN, RESET and ACTIVATION. Remaining verification: restart backend and confirm Flyway applies V17, then request delivery login OTP and verify it succeeds. If the database is not managed by Flyway or migration execution is disabled, apply the equivalent constraint update manually in the configured database.

## Delivery app integration update — 31 December 2026

- Implemented the missing 4-digit customer OTP input and request payload for completing OTP-protected delivery stops in `delivery-app/app/run.tsx`.
- Still required: run mobile typecheck/build; verify run/stop state values against live API responses; test delivery OTP success, expiry and failed attempts; implement failure-reason selection, partial delivery/returns, proof upload for PHOTO/SIGNATURE modes, cash collection and run reconciliation.
- This update does not complete the delivery app or production readiness.


## Customer ordering workflow implementation — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`:
- Added a secure persistent customer cart keyed by product variant, with add-to-cart and quantity increment/decrement/removal.
- Connected the product catalogue variant cards to the cart and added customer home/cart navigation.
- Added authenticated `GET /api/v1/customer/delivery-options`, deriving the branch from the signed-in customer and returning only that branch's active delivery areas and delivery slots. It does not accept a client-supplied branch ID.
- Customer address create/edit now requires selecting an active delivery area whose configured pincode list contains the entered pincode.
- Added checkout for a saved address, delivery date, active slot and cart variants. It submits the backend's `PlaceOrderRequest` shape with the required `Idempotency-Key` header; prices, tax, stock reservation, cutoff and final totals remain server-authoritative.
- Reworked order history to display item lines, totals, payment state and delivery status, and to cancel SCHEDULED orders with a refresh after success.

**Verification is pending:** run `npm install` and `npm run typecheck` in `customer-app`; run `.\\mvnw.cmd test`; start PostgreSQL/backend and verify delivery options, address area/pincode validation, cart persistence, successful order creation, duplicate retry idempotency, stock-shortage rejection, cutoff rejection, order history and cancellation on an Android device. This is not yet a production-ready customer app. Online payment initiation/webhooks, subscription creation and management forms, wallet transaction UI, richer profile editing, and complete device/E2E verification remain outstanding. The checkout intentionally does not pretend to collect online payments; it uses the customer's configured billing mode.


## Customer mobile profile editing — implementation added, verification pending

Implemented on `feature/dairyos-mobile-apps`: customer profile now supports loading, editing and saving full name and optional email through the existing authenticated `GET/PUT /api/v1/customer/me` endpoints. Phone stays read-only per the backend DTO. Added validation, save/loading/error states, discard, refresh and existing account navigation.

Remaining verification: run `npm run typecheck` and Expo bundle in `customer-app`; test profile read/update, invalid email, persistence after restart and phone read-only behavior on a physical Android device.


## Customer mobile billing overview — implementation added, verification pending

The billing screen now reads the authenticated customer's wallet summary, ledger transactions and invoices from the existing customer endpoints. It displays outstanding dues, wallet credit, signed account balance, transaction descriptions/amounts/dates, invoice totals/due dates and invoice line items. The screen is read-only; no customer-initiated payment, wallet top-up or payment gateway was introduced.

Remaining: run customer-app typecheck and Expo bundle; verify all three endpoints, response rendering, empty/error states and physical-device behavior with a CUSTOMER account.


## Customer mobile subscription management — implementation added, verification pending

The customer Subscriptions tab now supports creating and managing recurring plans through the existing customer API. It loads subscriptions, addresses, delivery slots and the live catalogue; creates DAILY, ALTERNATE_DAYS or selected WEEKDAYS subscriptions with date range and initial variant quantity; and exposes pause/resume, skip-date, effective-dated item change and cancel actions. The form filters to serviceable saved addresses and available variants of products marked subscribable. Server-side eligibility and validation remain authoritative.

Remaining verification: run customer-app TypeScript and Android Expo export; test all schedule types and subscription lifecycle actions against a running PostgreSQL-backed API using a CUSTOMER account. Test invalid dates, non-serviceable addresses, unavailable/non-subscribable variants, duplicate skips, item effective dates and cancellation. Do not add SMS/payment gateway behavior to this screen.


## Delivery partner mobile run execution and history — implementation added, verification pending

The delivery app now has a run detail workflow and past-run history. A partner can view assigned run stops and pick list, start the run/stop, confirm delivery with customer OTP, mark a stop failed with configured failure reason ID and optional note, record COD cash, and attach proof metadata using an HTTPS URL. History uses a partner-scoped endpoint returning runs before today's Asia/Kolkata date.

Remaining verification: run Maven tests, delivery-app TypeScript check and Android Expo export; test partner ownership, run/stop transitions, customer OTP, configured failure reason IDs, cash ledger, proof URL validation and past-run history. Photo upload/storage is not implemented by this URL-only proof form.


## Delivery partner increment status — 31 December 2026

Implemented on `feature/dairyos-mobile-apps`: active failure-reason lookup and selection; payment-mode metadata on stop DTOs; COD collection UI after a stop is delivered; corrected run lifecycle (only LOADED can start; stops are actionable only during IN_PROGRESS); and a partner dashboard for attendance, today's runs and stop progress. Existing admin run-close endpoint performs end-of-run reconciliation and rejects unresolved stops or missing COD collection.

Outstanding: actual proof file upload/storage (the current API records a URL), partial delivery/returns, and backend/mobile integration tests plus physical Android acceptance. Keep run closing restricted to authorized branch admin. Do not add SMS gateway or online payment gateway; these are intentionally excluded from this product scope.

## Admin delivery operations screen — implementation added, verification pending

A dedicated `DeliveryRunsPage` now replaces the generic deliveries placeholder. It supports branch/date filtering, run generation, run detail and pick-list inspection, partner assignment, dispatch of LOADED runs, and close/reconciliation of IN_PROGRESS runs using actual deposited cash. It reads expected cash and variance from the backend and relies on backend authorization/state checks.

Remaining verification: run `npm install` and `npm run build` in `frontend/`; verify OWNER/ADMIN/BRANCH_MANAGER permissions, branch scoping, run generation, partner assignment, dispatch, resolved-stop guard, missing COD collection guard, cash deposit and variance on a live PostgreSQL-backed environment.

### Still open across the product
- Item-level partial delivery quantities and returned-quantity reconciliation.
- Actual photo/signature capture and secure object-storage upload (current proof API records an HTTPS URL/metadata only).
- Backend and PostgreSQL integration/concurrency test coverage for order, subscription, inventory, delivery and billing lifecycle; confirm CI.
- Additional report endpoints, date filters and CSV exports beyond current summary/alerts.
- Full frontend API/role verification and physical Android customer/delivery acceptance.
- Production deployment/security/monitoring/backups. SMS and online payment gateway integrations remain intentionally out of scope for this build.

## Admin inventory operations screen — implementation added, verification pending

The Inventory route now has live stock balances, inventory transactions, active reservations, low-stock alerts and expiry alerts, with branch and optional variant filters. Users with `STOCK_ADJUST` (or OWNER/ADMIN) can submit stock-in/stock-out adjustments with a mandatory reason.

Still to add to the admin inventory UI: opening-stock entry, wastage form with batch selection, inter-branch transfer create/dispatch/receive/cancel workflow, and product/variant pickers instead of numeric IDs. Verify all current views and permissions with a live backend after `npm run build`.


## Mobile visual polish backlog — 31 December 2026

- Shared glass design foundations, both tab bars and the customer/delivery home dashboards have been refreshed on `feature/dairyos-mobile-apps`.
- Remaining UI polish: finish the glass theme on customer cart, checkout, subscriptions, addresses, billing and profile, plus delivery profile; refine accessible status chips, skeletons, empty states and form feedback across both apps.
- Verify contrast/readability, Android safe-area and bottom-tab overlap, keyboard behavior, reduced-motion behavior, and small-screen layouts. Run `npm run typecheck` and Expo Android export for both apps, then test real API workflows on device. No device verification is claimed.


## Delivery profile and history update — 31 December 2026

Delivery profile polish implemented; Android/typecheck verification remains pending. Delivery history now includes today's runs; verify live API and device. Partial delivery, returns, actual proof upload and end-to-end testing remain open.


## Unified validation workflow — outstanding verification

A GitHub Actions workflow now covers backend Maven tests, admin build, both mobile TypeScript checks and Android Expo exports. Confirm its first run and resolve failures. Live PostgreSQL integration/concurrency tests, role/ownership checks, physical Android acceptance and production deployment remain outstanding. Mobile manifests currently declare Expo SDK 54; the user's installed Expo Go reported SDK 58, so dependency alignment must be resolved and tested before device acceptance. Do not mark the product complete based on bundle checks alone.


## Latest implementation status

Implemented delivery stop maps navigation, pull-to-refresh feedback and admin initial-stock entry through the existing audited adjustment API. Still outstanding: dedicated opening-stock semantics if required, batch-specific wastage, inter-branch transfer UI, item-level partial delivery/returns, proof file storage, expanded reporting and live acceptance. Do not mark these complete without implementation and verification.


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


## Test-data and stock verification — 1 January 2027

- Added \`scripts/seed_full_test_data.sql\` to seed sample products, delivery areas/slots and bring active variants at active branches to at least 100 available units, with expiry batches and opening inventory ledger rows where applicable.
- Still requires local execution and verification against PostgreSQL. Customer checkout must use a real authenticated customer assigned to the same branch and an address pincode covered by that branch's active delivery area (fixture pincodes: \`400001\`, \`400002\`).
- Authenticated users and transactional records (orders, subscriptions, delivery runs/stops, payments, invoices, attendance) remain to be created and tested through their application workflows; the seed intentionally does not insert fake transaction history.


## Frontend visual quality and release verification — 1 January 2027

Source-level design corrections have been applied to the admin web portal and both Expo apps. The remaining work is verification and any route-specific refinements found during real rendering:

1. Run `npm run build` and `npm run lint` in `frontend`.
2. Run `npm run typecheck` in both `customer-app` and `delivery-app`.
3. Inspect every admin route at desktop/tablet/mobile widths; check table overflow, drawers, forms, empty/error/loading states and keyboard focus.
4. Inspect every customer and delivery route on Android; verify safe areas, status-bar contrast, tab navigation, keyboard behavior, long content and touch targets.
5. Check text scaling/accessibility, contrast and reduced-motion behavior. Confirm no clipping at narrow widths and larger system font settings.
6. Only after visual and functional acceptance should the frontend be described as visually verified. The current changes are source-level refinements; no build, emulator or physical-device result is claimed.


## Delivery scheduling workflow verification — 1 January 2027

UI improvements now provide branch, date and active-slot selectors; active/activated branch partner selection; readable run details and generation feedback. Remaining verification:

1. Run admin `npm run build` and `npm run lint`.
2. With a branch containing eligible scheduled orders, generate runs for the matching date and slot; confirm generated run count and stop grouping by delivery area.
3. Verify the actual backend status of a newly generated unassigned run and confirm the assignment action is shown only for a valid status.
4. Assign an active, activated partner from the same branch and confirm area coverage/capacity rules enforced by backend.
5. Confirm the assigned run appears in the Delivery Partner app, can be loaded/dispatched, and updates order/stop status correctly.
6. Test no-orders, no-slots, no-eligible-partners, permission-denied and API-error states. UI feedback does not substitute for backend verification.

- Newly generated runs are `PLANNED`; assignment must be available for `PLANNED` and `ASSIGNED` runs with no partner. Verify this against the live backend after the frontend build.

## Verification follow-up — 1 January 2027

- Re-run `npm run build` in `frontend/` after the Delivery Runs unused-import cleanup commit. The previous attempt stopped at TS6133 errors for `useMemo`, `MapPin` and `Clock3`; the source imports have since been removed. Record any subsequent compiler or Vite errors before marking the admin build verified.


## Delivery authorization follow-up — 1 January 2027

- Remaining verification: apply Flyway V18 (`V18__grant_delivery_manage_to_branch_manager.sql`) to the development database, re-login to refresh JWT claims, and test delivery-run generation as a branch manager scoped to their assigned branch. Confirm owner/admin behavior remains unchanged. Do not consider this issue verified until the migration and API test pass.


## Delivery-run generation diagnostics follow-up — 1 January 2027

- Backend now returns an actionable validation message instead of a successful empty list when no orders qualify for the selected branch/date/slot. It reports counts for matching orders, scheduled orders, missing delivery areas and orders already in runs.
- Still required: test generation with a valid scheduled order, verify the diagnostic message for an empty schedule, and confirm repeated generation does not duplicate stops. No local verification is claimed.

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


## Delivery workspace and dispatch UI follow-up — 1 January 2027

- The admin Deliveries workspace has clearer operations styling and run detail actions. Branch Managers use the existing Deliveries navigation entry within their authorized branch scope.
- Fixed the dispatch-stage bug: the Branch Manager sees **Load & dispatch run** while the run is `ASSIGNED`. Successful backend dispatch changes it to `LOADED`; the page then confirms that the partner can start it. COD reconciliation remains available for `IN_PROGRESS` runs.
- Still required: apply Flyway V18, refresh the Branch Manager login, run the admin production build, and verify the workflow against PostgreSQL and the Delivery App. Source changes do not establish a successful runtime test.

- The Delivery workspace now includes summary counts for total, assigned/awaiting-dispatch, loaded/dispatched and in-progress runs. These are UI summaries only; live API/build verification remains pending.


## Delivery operations workspace — order register and history

- Admin Deliveries now includes a branch-scoped order register alongside delivery runs.
- Added status counts and filters for SCHEDULED, ASSIGNED, OUT_FOR_DELIVERY, DELIVERED, FAILED and RETURNED; searchable by order number/customer ID.
- Order details display the immutable charged-price snapshot per line item plus subtotal, tax, delivery fee, discount and total. Historical prices are read from the order item snapshot; current product price history remains in Product management.
- Order status changes and timestamps are shown from the existing order-history audit endpoint.
- Remaining verification: frontend typecheck/build, branch-manager authorization, empty/error states and end-to-end comparison with actual order records. This UI addition does not create a new delivery API or fabricate delivery events.


## Delivery Partner order history and price breakdown — verification pending

- Delivery Partner app source now renders individual delivered/failed order records from its assigned-run history, including amount, payment mode, delivery timestamp/failure note, and order detail navigation.
- Partner run detail response is extended with immutable order item price snapshots and subtotal/tax/delivery fee/discount/payment status; this is scoped to the logged-in partner's own run.
- Still required: run `.\\mvnw.cmd test` at repository root, `npm run typecheck` in `delivery-app`, and verify a partner cannot retrieve another partner's order data. Confirm amounts match saved order records. Do not use the admin order endpoint from the mobile partner app.


## Customer App order billing — verification pending

- Customer Orders screen now expands each order to show saved item-level charged prices, quantity, tax percentage, line totals, delivered quantity and the complete bill (subtotal, tax, delivery fee, discount and total), plus payment mode/status.
- Existing `/customer/orders` API is customer-scoped; no admin or delivery-partner API is used for customer history.
- Still required: `npm run typecheck` in `customer-app` and device verification against real customer orders, including cancellation visibility and price reconciliation.


## Customer Orders compile follow-up — 1 January 2027

- Fixed the duplicate `link` style property reported by TypeScript (`TS1117`) in `customer-app/app/(tabs)/orders.tsx` by keeping one definition.
- Remaining verification: run `npm run typecheck` in `customer-app` and exercise order expansion and cancellation in Expo Go. The compile result and device behavior are still unverified.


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

## Customer mobile UI — remaining validation

- Run `npm run typecheck` in `customer-app` and resolve any compiler issues.
- Verify Home and Shop on a physical Android device at narrow and large screen widths, including bottom-tab safe area and scrolling.
- Verify the category API returns active categories with stable IDs and that category images/product `imageUrls` are publicly reachable; add catalogue images in admin where missing.
- Validate search, category selection from Home deep links, sorting, multi-pack variant selection, unavailable products, repeated add-to-cart, cart persistence and checkout.
- Confirm the catalogue endpoint's availability semantics and that all shown variants are eligible for customer purchase.


## Customer mobile session/connectivity work — 2 January 2027

A fix branch `fix/customer-mobile-network-session` contains changes to the customer Axios client, startup session restoration and Android development network configuration. The changes preserve refresh credentials during temporary network failures, refresh and rotate tokens after an expired-access-token 401, and add development-only API diagnostics. This is committed work, not yet verified on a physical device.

Remaining verification:
1. Install dependencies and run `npx tsc --noEmit` in `customer-app`.
2. Restart Metro with cache cleared after the environment/config changes.
3. Rebuild the Android development client so `usesCleartextTraffic` is applied; Expo Go may not inherit this app setting.
4. Confirm OTP/login, app restart with a valid refresh token, expired access-token refresh, protected catalogue requests and retry after backend/network outage.
5. Use HTTPS for production; do not ship a private LAN IP or cleartext HTTP API URL in a release build.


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
