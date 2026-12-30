# Dairy Management System — Full Project Workflow

**Status:** Functional architecture and business workflow reference  
**Status snapshot:** 31 December 2026 — updated with Module 4 Inventory Completion branch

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
6. The invited person completes OTP-based activation and sets a password.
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
6. A return is intended to be recorded once per order item. Exactly-once behavior must be verified under concurrent requests.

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

## 14. Actual repository implementation map (31 December 2026)

The workflow above is the target business flow from the Sparknity guide. The Module 4 feature branch already has a broad baseline implementation:

- Authentication: password login, customer OTP, refresh rotation/logout, current user and staff activation.
- Setup: branch CRUD/status, operations settings, delivery areas, slots and failure reasons.
- Catalogue: categories, products, variants, price updates/history and customer catalogue.
- Customers: admin management, addresses and customer self-service.
- Procurement/inventory: suppliers, purchases, receipts, stock balances, batches, reservations, adjustments, wastage and alerts. PR #8 adds transfers and returns.
- Orders: customer/admin creation, list/detail/cancel, status and history with an order state machine.
- Subscriptions: customer create/list/pause/resume/cancel/skip; admin list and generation/job history; scheduled generator currently uses a fixed 22:30 Asia/Kolkata cron.
- Delivery: run generation, assignment, pick lists, dispatch, partner run/stop actions and run close.
- Billing: customer wallet/transactions/invoices; admin manual payments, refunds, adjustments and invoice generation; delivery charge service.
- Reporting: dashboard summary and alerts service; verify controller and authorization before claiming public APIs.
- Staff/delivery partner administration and activation are implemented through the merged PRs.

Known target-versus-current gaps to validate: new-customer OTP registration; subscription item effective-date changes and configurable scheduler with ShedLock; idempotency infrastructure for stock/money/order effects; signed gateway webhooks; full delivery proof and reconciliation integration; audit log, attendance, notification/support and report APIs; production tests and frontend repositories.

Actual migrations V1–V12 already exist for the baseline; V13 is on the inventory completion branch. Existing source uses com.example.dairy_backend, while the guide illustrates com.sparknity.dairy. Existing controllers sometimes return lists rather than the guide's page contract; align during module audits rather than silently declaring compliance.

Inventory delivery completion and return methods in PR #8 are not yet proven wired into delivery stop/run lifecycle. Before enabling that flow, verify exactly-once reconciliation, deterministic lock ordering, reservation locks, branch access and PostgreSQL integration tests. Keep PR #8 draft until reviewed and explicitly approved.


## Implementation priority and inventory safety update — 31 December 2026

The target workflow above is not evidence that a feature is missing. Extend the existing implementation rather than recreate it.

Current priority: verify the inventory branch before moving to customer onboarding, order integration, subscription scheduling, delivery proof, payments and reporting.

Delivery completion and returns now acquire pessimistic locks on all existing order-item reservation rows in ID order before checking DISPATCHED status. Dispatch and release use the same reservation locking convention. Repeated terminal transitions are rejected before stock updates. This protects these existing reservation transitions; it does not guarantee that newly inserted reservations or external delivery callers are serialized unless they follow compatible transaction rules.

Pending: PostgreSQL concurrent tests, transfer lock ordering review, actual delivery-stop integration and full end-to-end stock/payment reconciliation. Run the Maven suite and keep PR #8 draft until reviewed and explicitly approved.
