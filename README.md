# 🥛 DairyOS — Dairy Management System

### A Multi-Branch Dairy Operations, Subscription, Inventory & Delivery Platform

DairyOS is a full-stack platform for managing the day-to-day operations of a dairy business. It brings branch administration, staff and delivery-partner management, customers, products, recurring subscriptions, orders, procurement, inventory, billing, and delivery execution into one connected system.

The repository contains a **Java 17 / Spring Boot backend**, a **React + TypeScript web dashboard**, and separate **Expo / React Native customer and delivery applications**.

> **Project status:** This repository is under active development. Backend modules have substantial implementations, while some mobile application directories are still foundations/scaffolds. Production integrations and end-to-end acceptance testing must be verified before deployment. See [Project Documentation](#-project-documentation) for the detailed implementation status.

---

## 📚 Table of Contents

- [Overview](#-overview)
- [Applications](#-applications)
- [Roles and Access Control](#-roles-and-access-control)
- [Features and Business Modules](#-features-and-business-modules)
- [Architecture](#-architecture)
- [Technology Stack](#-technology-stack)
- [Repository Structure](#-repository-structure)
- [Core Workflows](#-core-workflows)
- [Security](#-security)
- [Database and Migrations](#-database-and-migrations)
- [Getting Started](#-getting-started)
- [Environment Variables](#-environment-variables)
- [Running the Applications](#-running-the-applications)
- [API Documentation](#-api-documentation)
- [Testing and Quality](#-testing-and-quality)
- [Project Documentation](#-project-documentation)
- [Development Workflow](#-development-workflow)
- [Roadmap](#-roadmap)
- [Contributing](#-contributing)
- [Author](#-author)

---

## 🚀 Overview

Traditional dairy operations often depend on disconnected tools or manual processes for customer records, recurring orders, stock, procurement, billing, and delivery coordination. These processes become harder to control as the business expands across multiple branches.

DairyOS is designed to provide a centralized operational platform with branch-aware workflows and role-specific access.

### Main goals

- Manage multiple dairy branches from a centralized system.
- Control access according to user roles and branch assignments.
- Manage customers, staff, suppliers, products, and delivery partners.
- Support recurring dairy subscriptions and scheduled order generation.
- Track inventory batches, reservations, transfers, returns, and wastage.
- Coordinate delivery slots, delivery runs, dispatch, and delivery completion.
- Maintain billing, payments, refunds, invoices, and customer ledger records.
- Provide web and mobile interfaces backed by a common REST API.

---

## 📱 Applications

| Application | Directory | Purpose |
|---|---|---|
| Spring Boot API | Repository root | Central business logic, persistence, security, and REST APIs |
| Web Dashboard | `frontend/` | Owner, admin, and branch operations |
| Customer App | `customer-app/` | Customer-facing mobile experience |
| Delivery App | `delivery-app/` | Delivery partner mobile experience |

The web and mobile clients communicate with the backend through HTTP APIs. Business rules and authorization are enforced on the server.

---

## 👥 Roles and Access Control

The backend uses role- and branch-aware authorization. The exact permissions are enforced by backend security and service-level access checks.

| Role / User Type | Main responsibility |
|---|---|
| OWNER | Business-wide oversight and management |
| ADMIN | Administrative and operational management |
| BRANCH_MANAGER | Operations for the manager's assigned branch |
| STAFF | Assigned staff operations |
| CUSTOMER | Customer profile, catalogue, subscriptions, and orders |
| DELIVERY_PARTNER | Assigned delivery runs, stops, and delivery operations |
| SUPPLIER | Supplier and procurement-related records, as permitted |

**Branch isolation:** Branch managers must be restricted to their assigned branch for branch-scoped resources. Owner/admin access is governed by the configured permissions. Do not rely on frontend route visibility as an authorization boundary.

---

## ✨ Features and Business Modules

The backend is organized as a modular monolith. The following describes the main implemented domain areas; individual production integrations and completion status are tracked in the project documentation.

### 1. Authentication and Account Activation

- Customer OTP authentication.
- Staff and delivery-partner account activation workflows.
- JWT access-token authentication.
- Refresh-token lifecycle management.
- Role-aware protected endpoints.
- OTP expiry, attempt limits, and rate-limit handling.
- Standardized JSON responses for unauthorized and forbidden requests.

**Development limitation:** The documented activation flow uses a mock SMS sender/logging implementation. A real SMS provider and secure production delivery configuration are still required.

### 2. Multi-Branch and Business Configuration

- Branch administration.
- Branch manager assignment and branch-scoped access.
- Business settings.
- Delivery areas and pincode-based serviceability.
- Branch-specific delivery slots.
- Delivery slot start/end times and order cutoffs.

### 3. Staff Management

- Create and list staff accounts.
- Search, filter, and paginate staff.
- Retrieve and update staff information.
- Change branch assignment and staff role.
- Deactivate staff accounts.
- Staff account activation workflow.

### 4. Delivery Partner Management

- Create and manage delivery partner profiles.
- Search, filter, and paginate delivery partners.
- Update partner status and branch assignment.
- Manage delivery areas.
- Validate partner eligibility before allocation.
- Activate delivery partner accounts through OTP workflow.

### 5. Supplier and Procurement

- Supplier profile management.
- Purchase drafts with multiple line items.
- Server-side purchase totals and tax calculation.
- Purchase receipt integration with inventory batches and stock ledger transactions.
- Purchase cancellation.
- Supplier payments and purchase payment allocation.

### 6. Product Catalogue

- Product and category management.
- Product variants and units.
- Product pricing and price history.
- Product image metadata.
- Customer-facing catalogue endpoints.

### 7. Inventory Management

- Branch-level stock balances.
- Batch-aware inventory.
- Inventory transaction ledger.
- Stock reservations and reservation lifecycle.
- Inter-branch stock transfers.
- Transfer dispatch, receipt, and cancellation.
- FEFO (First Expiry, First Out) allocation for expiry-tracked stock.
- Returned-stock inspection.
- Sellable and damaged return separation.
- Wastage recording and stock adjustments.
- Pessimistic locking for critical stock operations.

### 8. Customer and Order Management

- Customer administration and self-service endpoints.
- Customer address and account status management.
- Customer delivery options and serviceability checks.
- Order creation and order-item management.
- Order status lifecycle and status history.
- Customer eligibility checks before placing orders.
- Delivery-slot, delivery-area, branch, and pincode validation.
- Idempotent customer order creation using an `Idempotency-Key` and request fingerprint.

### 9. Subscription Management

- Customer subscription creation and management.
- Recurring schedule configuration.
- Subscription item management.
- Effective-dated subscription item changes.
- Pause and skip-date workflows.
- Delivery slot and serviceability validation.
- Scheduled subscription order generation.
- Protection against duplicate delivery-run generation.

### 10. Delivery Operations

- Delivery run generation and management.
- Delivery stops and delivery partner allocation.
- Partner attendance check-in/check-out.
- Delivery proof metadata (photo/signature proof types).
- Delivery status lifecycle.
- COD collection records.
- Delivery completion and failed-delivery reconciliation with inventory.
- Run closure validation and cash reconciliation.

**Integration limitation:** The documented delivery proof work handles proof metadata; production object-storage upload integration and end-to-end mobile proof capture need separate verification.

### 11. Billing, Payments, and Customer Ledger

- Customer invoices and invoice items.
- Payment records and payment status tracking.
- Customer ledger entries.
- Payment allocation.
- Refund handling.
- Idempotency safeguards for payment operations.
- Refund amount validation and payment locking.
- COD collection reconciliation.

### 12. Dashboard and Reports

- Dashboard summary endpoint.
- Operational alerts endpoint.
- Branch-scoped reporting access for authorized management roles.
- Date- and status-scoped reporting queries.

---

## 🏗️ Architecture

DairyOS uses a modular monolith backend with separate client applications.

~~~text
                 DAIRYOS CLIENT APPLICATIONS
       +----------------+----------------+----------------+
       |                |                |                |
   Web Dashboard    Customer App    Delivery App          |
       |                |                |                |
       +----------------+----------------+----------------+
                        |
                     HTTPS / REST
                        |
              SPRING BOOT APPLICATION
                        |
       +----------------+-------------------------+
       |                |                         |
   Controllers       Security                 Validation
       |                |                         |
       +----------------+-------------------------+
                        |
                  Service Layer
                        |
       +----------------+-------------------------+
       |                |                         |
  Domain Modules   Transaction Management   Access Checks
       |                |                         |
       +----------------+-------------------------+
                        |
                 Repository Layer
                        |
                    PostgreSQL
                        |
                 Flyway Migrations
~~~

### Backend module organization

The backend follows domain-oriented packages. Each module generally groups its controllers, DTOs, entities, repositories, and services.

- `auth`
- `billing`
- `branch`
- `customer`
- `delivery`
- `inventory`
- `order`
- `product`
- `purchase`
- `report`
- `staff`
- `subscription`
- `supplier`
- `user`

### Request lifecycle

1. A web or mobile client sends an HTTP request.
2. Spring Security authenticates the request where required.
3. The controller validates and maps the request.
4. The service applies business rules, authorization, and transaction boundaries.
5. The repository reads or writes PostgreSQL data.
6. The API returns a structured response.

---

## 🧰 Technology Stack

### Backend

| Technology | Usage |
|---|---|
| Java 17 | Backend language |
| Spring Boot 3.3.5 | Application framework |
| Spring Web / MVC | REST APIs |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Persistence |
| Hibernate | ORM |
| PostgreSQL | Relational database |
| Flyway | Database schema migrations |
| JJWT 0.12.6 | JWT implementation |
| MapStruct | DTO/entity mapping |
| Lombok | Boilerplate reduction |
| Springdoc OpenAPI 2.6.0 | API documentation |
| Spring Boot Actuator | Application health and operations |
| Maven | Build and dependency management |

### Web frontend

| Technology | Usage |
|---|---|
| React 18 | UI |
| TypeScript | Type safety |
| Vite 6 | Development server and build |
| Tailwind CSS 4 | Styling |
| React Router 7 | Routing |
| Axios | HTTP client |
| TanStack Query 5 | Server-state management |
| Framer Motion | UI animation |
| GSAP | Animation |
| Three.js / React Three Fiber / Drei | 3D interface elements |
| Recharts | Charts |
| Zod | Schema validation |
| Lucide React | Icons |

### Mobile applications

| Technology | Usage |
|---|---|
| React Native | Mobile UI |
| Expo | Mobile development platform |
| Expo Router | File-based navigation |
| TypeScript | Type safety |
| Axios | API communication |
| TanStack Query | Server-state management |
| Expo SecureStore | Secure token storage |

### Infrastructure and development tools

- Docker Compose
- PostgreSQL 15 (local Compose configuration)
- Git and GitHub
- Postman
- IntelliJ IDEA
- Visual Studio Code

---

## 📂 Repository Structure

~~~text
Dairy-Backend/
│
├── src/
│   └── main/
│       ├── java/com/example/dairy_backend/
│       │   ├── auth/
│       │   ├── billing/
│       │   ├── branch/
│       │   ├── customer/
│       │   ├── delivery/
│       │   ├── inventory/
│       │   ├── order/
│       │   ├── product/
│       │   ├── purchase/
│       │   ├── report/
│       │   ├── staff/
│       │   ├── subscription/
│       │   ├── supplier/
│       │   └── user/
│       │
│       └── resources/
│           ├── application.yml
│           └── db/migration/
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── .env.example
│
├── customer-app/
│   ├── app/
│   ├── package.json
│   └── .env.example
│
├── delivery-app/
│   ├── app/
│   ├── package.json
│   └── .env.example
│
├── docs/
│   ├── 01_completed_so_far.md
│   ├── 02_remaining_modules.md
│   └── 03_full_project_workflow.md
│
├── scripts/
├── docker-compose.yml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
~~~

---

## 🔄 Core Workflows

### Customer order workflow

~~~text
Customer
   |
   v
Browse Catalogue
   |
   v
Select Products and Quantities
   |
   v
Choose Available Delivery Option
   |
   v
Place Order
   |
   v
Backend Validates Customer and Serviceability
   |
   v
Order Created
   |
   v
Branch Processes Order
   |
   v
Inventory / Delivery Preparation
   |
   v
Delivery Run and Stop Assignment
   |
   v
Dispatch
   |
   v
Delivery Partner Executes Delivery
   |
   v
Delivery Status and Reconciliation
~~~

### Subscription workflow

~~~text
Customer Creates Subscription
          |
          v
Select Products, Quantities and Schedule
          |
          v
Validate Branch, Slot and Serviceability
          |
          v
Subscription Becomes Active
          |
          v
Scheduled Order Generation
          |
          v
Order Processing
          |
          v
Delivery Workflow
~~~

### Procurement and inventory workflow

~~~text
Supplier / Purchase Draft
          |
          v
Add Purchase Items
          |
          v
Calculate Totals and Tax
          |
          v
Receive Purchase
          |
          v
Create Inventory Batches
          |
          v
Update Stock Balance and Ledger
          |
          v
Reserve / Allocate Stock
          |
          v
Dispatch, Sale, Transfer or Return
          |
          v
Reconcile Inventory Transactions
~~~

### Delivery workflow

~~~text
Branch Configures Delivery Slots
             |
             v
Generate Delivery Run
             |
             v
Create / Organize Delivery Stops
             |
             v
Assign Eligible Delivery Partner
             |
             v
Partner Views Assigned Run
             |
             v
Partner Executes Stops
             |
             v
Record Delivery Status and Required Proof
             |
             v
Record COD Collection Where Applicable
             |
             v
Close Run After Validation
             |
             v
Reconcile Inventory and Cash
~~~

---

## 🔐 Security

Security is enforced in the backend using Spring Security and JWT.

### Implemented security areas

- JWT-based access authentication.
- Refresh-token management.
- Separate customer and staff/delivery account activation flows.
- Role-based access control.
- Branch-scoped authorization.
- OTP expiry and attempt-limit handling.
- Customer account eligibility checks.
- JSON `401 Unauthorized` and `403 Forbidden` API responses.
- Request validation.
- Transactional protection for sensitive operations.

### Token configuration

The application configuration supports:

| Setting | Default |
|---|---:|
| Access token lifetime | 15 minutes |
| Web refresh token lifetime | 7 days |
| Mobile refresh token lifetime | 30 days |
| Application timezone | Asia/Kolkata |

Use environment overrides and secure secrets for deployment. Never commit real credentials or production signing keys.

---

## 🗄️ Database and Migrations

DairyOS uses **PostgreSQL** with **Spring Data JPA / Hibernate** for persistence and **Flyway** for version-controlled schema migrations.

### Main domain data

| Domain | Representative data |
|---|---|
| Identity | Users, roles, permissions, OTP requests, refresh tokens |
| Branch | Branches, business settings, delivery areas, delivery slots |
| Customer | Customer profiles, addresses, account status |
| Catalogue | Products, categories, variants, price history, images |
| Orders | Orders, order items, status history, idempotency data |
| Subscriptions | Subscriptions, items, skips, scheduled job runs |
| Inventory | Stock balances, batches, reservations, transfers, returns, transactions |
| Procurement | Suppliers, purchases, purchase items, supplier payments |
| Delivery | Partners, attendance, runs, stops, delivery proof |
| Billing | Invoices, payments, refunds, customer ledger entries |

### Migration strategy

- Flyway migrations are stored under `src/main/resources/db/migration`.
- Hibernate schema mode is configured as `validate`.
- Flyway is enabled at application startup.
- Schema changes should be added as new migrations rather than relying on automatic Hibernate schema creation.

---

## ⚙️ Getting Started

### Prerequisites

Install:

- JDK 17
- Git
- Docker Desktop (recommended for local PostgreSQL)
- Node.js and npm
- Android Studio for Android emulator testing (optional)

### 1. Clone the repository

~~~bash
git clone https://github.com/shetty141106/Dairy-Backend.git
cd Dairy-Backend
~~~

### 2. Start PostgreSQL

The repository includes a Docker Compose PostgreSQL service.

~~~bash
docker compose up -d postgres
~~~

The current local Compose configuration creates:

| Setting | Local value |
|---|---|
| Database | `dairy_db` |
| Username | `dairy_user` |
| Password | `dairy_password` |
| Host port | `5432` |
| Image | `postgres:15` |

These credentials are for local development only. Change them before using any shared or production environment.

### 3. Configure backend environment

The backend uses Spring configuration and environment-variable overrides.

At minimum, configure the database connection and a secure JWT secret. The exact datasource variable names depend on the active Spring profile/configuration.

The JWT settings read:

~~~env
JWT_SECRET=replace-with-a-secure-random-secret-of-at-least-32-characters
JWT_ACCESS_MINUTES=15
SPRING_PROFILES_ACTIVE=local
~~~

Do not use the development fallback JWT secret in production.

### 4. Build and test the backend

Windows PowerShell:

~~~powershell
.mvnw.cmd clean test
~~~

macOS / Linux:

~~~bash
./mvnw clean test
~~~

Build the application:

~~~bash
./mvnw clean package
~~~

### 5. Run the backend

Windows:

~~~powershell
.mvnw.cmd spring-boot:run
~~~

macOS / Linux:

~~~bash
./mvnw spring-boot:run
~~~

The frontend and mobile environment examples use backend port **8081**.

Backend base URL:

~~~text
http://localhost:8081
~~~

---

## 🔧 Environment Variables

### Backend

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile |
| `JWT_SECRET` | JWT signing secret |
| `JWT_ACCESS_MINUTES` | Access token lifetime in minutes |
| Database configuration | PostgreSQL connection settings for the active profile |

The checked-in `application.yml` defines the JWT defaults and Flyway/JPA behavior. Configure datasource properties through the selected profile or deployment environment.

### Web frontend

Create/use `frontend/.env`:

~~~env
VITE_API_BASE_URL=http://localhost:8081
~~~

### Customer mobile app

Create/use `customer-app/.env`:

~~~env
EXPO_PUBLIC_API_BASE_URL=http://10.0.2.2:8081/api/v1
~~~

### Delivery mobile app

Create/use `delivery-app/.env`:

~~~env
EXPO_PUBLIC_API_BASE_URL=http://10.0.2.2:8081/api/v1
~~~

**Mobile networking notes:**

- Android emulator: use `10.0.2.2` to reach the development computer's localhost.
- Physical device: use the computer's LAN IPv4 address, for example `http://192.168.1.20:8081/api/v1`.
- Ensure the phone and computer are on a network that permits communication.
- Use HTTPS and appropriate environment configuration outside local development.

---

## ▶️ Running the Applications

Open separate terminals from the repository root.

### Web dashboard

~~~bash
cd frontend
npm install
npm run dev
~~~

Other available scripts:

~~~bash
npm run build
npm run preview
npm run lint
~~~

### Customer app

~~~bash
cd customer-app
npm install
npm run start
~~~

Or:

~~~bash
npm run android
npm run ios
npm run typecheck
~~~

### Delivery partner app

~~~bash
cd delivery-app
npm install
npm run start
~~~

Or:

~~~bash
npm run android
npm run ios
npm run typecheck
~~~

> The mobile directories currently include application foundations. Do not assume every customer or delivery workflow is fully integrated or production-tested merely because the app starts.

---

## 🌐 API Documentation

The backend exposes versioned REST endpoints under the `/api/v1` namespace.

Known API areas include:

| API area | Example route / purpose |
|---|---|
| Authentication | `/api/v1/auth` |
| Staff administration | `/api/v1/admin/staff` |
| Delivery partner administration | `/api/v1/admin/delivery-partners` |
| Admin reports | `/api/v1/admin/reports/summary`, `/api/v1/admin/reports/alerts` |
| Customer orders | Customer order endpoints |
| Subscriptions | Customer and admin subscription endpoints |
| Inventory | Admin and inventory operations endpoints |
| Delivery | Admin, partner, attendance, run and stop operations |
| Billing | Admin and customer billing endpoints |

The routes above are representative entry points, not a complete endpoint catalogue. Refer to the controller mappings in the source code for exact methods, request bodies, permissions, and response schemas.

### OpenAPI / Swagger UI

Springdoc OpenAPI is included in the backend dependencies. When the application is running and the documentation endpoint is enabled, try:

~~~text
http://localhost:8081/swagger-ui/index.html
~~~

---

## 🧪 Testing and Quality

Run the backend test suite:

Windows:

~~~powershell
.mvnw.cmd test
~~~

macOS / Linux:

~~~bash
./mvnw test
~~~

Run frontend checks:

~~~bash
cd frontend
npm run lint
npm run build
~~~

Run mobile TypeScript checks:

~~~bash
cd customer-app
npm run typecheck
~~~

~~~bash
cd delivery-app
npm run typecheck
~~~

Important areas for automated and integration testing:

- Authentication and token refresh.
- Role and branch authorization.
- OTP expiry and attempt limits.
- Customer eligibility and delivery serviceability.
- Order idempotency and concurrent submissions.
- Subscription scheduling and duplicate-run prevention.
- Inventory reservations, transfers, FEFO allocation and returns.
- Delivery status transitions and run closure.
- COD collection and cash reconciliation.
- Billing, payment idempotency and refund limits.
- PostgreSQL Flyway migration compatibility.

CI configuration exists in the repository; check the latest GitHub Actions run before treating CI as passing.

---

## 📖 Project Documentation

Detailed project documentation is maintained in the `docs/` directory:

| Document | Description |
|---|---|
| [01 — Completed So Far](docs/01_completed_so_far.md) | Implementation history, merged work, current status and known limitations |
| [02 — Remaining Modules](docs/02_remaining_modules.md) | Pending implementation, testing, integration and production tasks |
| [03 — Full Project Workflow](docs/03_full_project_workflow.md) | End-to-end workflows and module relationships |

These documents are the source of truth for implementation progress. Update them alongside code changes so completed work, pending work, and the overall workflow remain consistent.

---

## 🌱 Development Workflow

The project uses a feature-branch and pull-request workflow.

~~~bash
# Update local master
git switch master
git pull origin master

# Create a feature branch
git switch -c feature/your-feature-name

# Implement and test your changes
./mvnw test

# Commit
git add .
git commit -m "feat: describe your change"

# Push
git push -u origin feature/your-feature-name
~~~

Use a pull request for review. Do not merge until the changes, tests, database migrations, and documentation have been reviewed.

---

## 🗺️ Roadmap

Potential areas for continued development and production hardening:

- Complete end-to-end customer and delivery mobile workflows.
- Integrate a real SMS/OTP provider.
- Integrate object storage for delivery proof media.
- Add comprehensive PostgreSQL integration tests.
- Verify all Flyway migrations on a clean database and an upgraded database.
- Complete operational reporting and analytics.
- Add production monitoring, logging, backups, and alerting.
- Add payment gateway integration where required.
- Improve automated deployment and release workflows.

---

## 🤝 Contributing

Contributions and suggestions are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Implement the change.
4. Add or update tests.
5. Update relevant documentation.
6. Open a Pull Request with a clear description.

Please avoid committing secrets, local environment files, generated build output, or real customer data.

---

## 👨‍💻 Author

**Mokshith Shetty**

Computer Engineering | Full-Stack Developer

- GitHub: [@shetty141106](https://github.com/shetty141106)
- Repository: [Dairy-Backend](https://github.com/shetty141106/Dairy-Backend)

---

## 📄 License

No license has been specified for this repository. All rights are reserved by default unless a license is added. Contact the repository owner before redistributing or reusing the source code.

---

<p align="center">

### 🥛 DairyOS
**One Platform. Every Branch. Complete Dairy Operations.**

*Built to simplify and modernize dairy business management.*

</p>
