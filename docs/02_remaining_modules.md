# Dairy Management System — Remaining Modules and Roadmap

**Status snapshot:** 31 December 2026 — updated with Module 3 implementation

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

1. Audit and complete existing baseline modules; PR #4 and PR #5 are already merged.
2. Review PR #8 and verify existing platform foundation, catalogue and settings gaps.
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

## Repository audit — existing baseline and gap-first roadmap (31 December 2026)

The prior roadmap incorrectly implied that most baseline modules were absent. The Module 4 branch already contains code for branch/settings, catalogue, customers, inventory, suppliers, orders, subscriptions, delivery, billing and dashboard services. Treat them as **existing but not fully verified**, not new modules to build from scratch.

| Existing area | Confirmed code | Remaining work to verify/complete |
|---|---|---|
| Business setup | Branch CRUD/status, settings, areas, slots, failure reasons | Default branch, settings inheritance, cutoffs, permissions and tests |
| Products | Category/product/variant CRUD, price history, customer catalogue | Product images/upload, tax/price policy, filtering/pagination and tests |
| Customers | Admin CRUD, addresses and self-service controller | New-customer OTP registration (guide says new number auto-creates account), serviceability, ownership and tests |
| Inventory | Stock, transactions, opening, adjustments, wastage, reservations, alerts | PR #8 tests, transfer/return integration, expiry, idempotency and concurrency |
| Suppliers | Supplier and purchase CRUD/receipt/cancel/payment | Partial receipt policy, supplier balances, attachments and integration tests |
| Orders | Admin/customer order creation, cancellation, history, state machine | Idempotency, cutoff, stock shortage, price snapshots, delivery/billing integration and tests |
| Subscriptions | Customer lifecycle and skips; admin list/manual generation/job history; scheduled job | Effective item modification, configured generation time, ShedLock, job idempotency and shortage alerts |
| Delivery | Planning, runs, pick lists, partner assignment, dispatch, stop success/failure and close | OTP/photo/signature validation, failure reasons, stock/cash reconciliation and integration tests |
| Billing | Manual payments/refunds/adjustments, ledger, wallet, invoices, charge service | Gateway interface and signed webhook, payment reconciliation, idempotency, refund rules and partial-delivery billing |
| Dashboard | Summary and alerts service | Verify controller, access control, detailed reports and exports |
| Security/common | JWT, branch access, DTOs, exceptions, Swagger configuration | Audit trail, idempotency infrastructure, rate limiting, test coverage, configuration and secret hygiene |
| Staff | Management APIs | Attendance, permissions/roles administration, audit and tests |
| Frontend | No frontend source tree found in this backend repository | Verify separate repositories; build/integrate React admin and mobile clients |

Recommended next order (supersedes stale section 10):
1. Review/test PR #8, fix concurrency and delivery integration before any merge.
2. Establish PostgreSQL integration tests and verify migrations V1–V13.
3. Audit branch/settings, catalogue and customer onboarding against guide API section.
4. Complete order and inventory integration, idempotency and audit.
5. Complete subscription scheduler and delivery proof/reconciliation.
6. Complete payment gateway/webhooks and ledger correctness.
7. Add reports, notifications, attendance, support if in guide scope, and frontend integration.
8. Verify cross-module security, OpenAPI, CI and production configuration.

Guide references: sections 5–8 (security, conventions, database and business engines), section 9 (API contract), sections 10–13 (admin UI, testing, deployment). Supplier portal and support are optional per guide. Do not mark any baseline module complete solely because its controller/service exists.


## Verified gap-first priorities — 31 December 2026

This section supersedes any earlier roadmap wording that implies the baseline modules must be recreated. Existing branch, catalogue, customer, order, subscription, delivery and billing code should be extended only where a guide requirement is confirmed missing.

1. Inventory PR #8: rerun tests; add PostgreSQL concurrent delivery/return tests; verify transfer lock ordering and connect stock reconciliation to delivery lifecycle.
2. Customer OTP onboarding: verify automatic creation for a new phone number and address serviceability.
3. Orders: verify idempotency, cutoff, shortage handling and delivery/billing integration.
4. Subscriptions: verify effective item modification, configurable scheduler and duplicate generation prevention.
5. Delivery: verify OTP proof, uploads, collections, attendance and run reconciliation.
6. Finance: verify online payment initiation, signature verification, webhooks, receipts and retry safety.
7. Reporting: verify dashboard APIs and required sales, purchases, stock, wastage, receivables, delivery and collection reports/exports.
8. Notifications: verify real SMS/push integration, device tokens and notification history.
9. Common safeguards: verify audit logs, idempotency, pagination, rate limiting and secret hygiene.
10. Frontends: inspect separate repositories before declaring screens missing.

Inventory reservation locking and sequential duplicate tests have been added on the feature branch; actual test execution and database concurrency remain pending. Optional POS, bottle tracking, forecasting and supplier portal are not current implementation priorities.
