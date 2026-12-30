# Dairy Management System — Remaining Modules and Roadmap

**Status snapshot:** 31 December 2026 — updated with Module 3 implementation

This is the implementation roadmap for the complete dairy-management product. It separates already merged work from work that remains to be designed, implemented, tested and integrated. The detailed scope of optional features should be confirmed before implementation.

## 1. First: close the current authentication work

1. Verify PR #4 (Module 2.3 Account Activation): run tests, inspect migration and review OTP expiry, attempts, rate limits, hashing and activation transitions.
2. Merge PR #4 only after review and explicit approval.
3. Rebase or retarget PR #5 (Module 2.4 Customer OTP Authentication Security) onto the correct base after PR #4 merges.
4. Verify PR #5 tests for customer success, non-customer rejection, inactive customer rejection and failed-attempt persistence.
5. Merge PR #5 only after review and explicit approval.

Until this is complete, Module 2 should not be marked fully complete.

## 3. Phase 1 — Complete the platform foundation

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

## 4. Phase 2 — Core operations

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

## 5. Phase 3 — Subscription management

- Create subscriptions and subscription items.
- Daily, alternate-day and selected-weekday schedules.
- Pause, resume, skip, modify and cancel subscriptions.
- Effective dates and cut-off enforcement.
- Scheduled order generation for each delivery date.
- Stock reservation and shortage handling for generated orders.
- Job execution history, retries and failure visibility.
- Idempotency so a scheduler retry cannot create duplicate orders.

## 6. Phase 4 — Delivery management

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

## 7. Phase 5 — Finance and payments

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

## 8. Phase 6 — Insights, dashboards and reporting

- Owner dashboard across the business.
- Branch Manager dashboard restricted to the assigned branch.
- Sales, order and delivery-progress summaries.
- Inventory, expiry, shortage and wastage reports.
- Failed-delivery and overdue-payment alerts.
- Customer/subscription growth and retention reports.
- Exportable reports where required.
- Query/index performance review and operational monitoring.

## 9. Frontend applications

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

## 10. Optional enhancements — confirm before adding

These are possible later enhancements, not assumed MVP requirements:

- POS/counter sales.
- Reusable bottle/crate tracking and deposits.
- Advanced route optimization.
- Demand forecasting.
- Milk quality/testing records.
- Customer support tickets.
- Supplier self-service portal.
- Multi-dairy SaaS tenancy.

## 11. Recommended implementation order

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

## 12. Definition of done for every feature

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