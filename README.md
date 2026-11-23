# Cho Restaurant Mobile Ordering System

A full-stack mobile ordering and delivery system built from scratch using **Kotlin** for both the Android mobile application (**Jetpack Compose + Material 3**) and the REST API backend (**Ktor + PostgreSQL**).

---

## Project Overview

Chill Restaurant provides a modern, role-aware restaurant ordering and delivery experience across four primary user roles:

- **CUSTOMER**: Browse categories and meals, search/filter, view prep times & details, manage cart, apply promo codes, select delivery addresses, pay via Paystack (or Cash on Delivery), track orders and live rider delivery, receive notifications, and submit order reviews.
- **STAFF**: View incoming orders, accept/reject orders, update kitchen preparation statuses (`CONFIRMED` -> `PREPARING` -> `READY`), view order history, and manage food availability.
- **RIDER**: View assigned deliveries with pickup/destination details, accept assignments, update delivery status (`PICKED_UP` -> `DELIVERED`), share privacy-conscious live location only during active delivery, and view delivery history.
- **ADMIN**: Manage users (customers, staff, riders), categories, food items, prices, orders, payments, deliveries, delivery fees, promotions, promo codes, reviews, notifications, and sales/performance reports.

---

## Technology Stack

| Component | Technologies |
| :--- | :--- |
| **Android App (`android-app/`)** | Kotlin, Android SDK, Jetpack Compose, Material 3, Navigation Compose, ViewModel + StateFlow, Kotlin Coroutines, Retrofit + OkHttp, Kotlinx Serialization, Coil (images), Jetpack DataStore |
| **Backend API (`backend/`)** | Kotlin, Ktor Server (Netty), REST API, Kotlinx Serialization, JetBrains Exposed (SQL DSL), HikariCP, Flyway Migrations, JWT Authentication, BCrypt Password Hashing |
| **Database (`database/`)** | PostgreSQL, version-controlled SQL migrations (`V1__...sql`), foreign keys, constraints, indexes, transactions, and historical price/fee snapshots |

---

## Project Structure

```text
ChoRestaurant_Kotlin/
├── android-app/       # Android Studio application (Kotlin + Jetpack Compose)
├── backend/           # Ktor REST API server (Kotlin + Exposed + PostgreSQL)
├── database/          # Versioned SQL migrations and seed scripts
├── docs/              # Architecture, requirements, database design, setup, and API docs
├── .gitignore         # Git ignore rules (excludes build folders and .env secrets)
└── README.md          # Project overview and navigation
```

---

## Documentation Index

- [System Requirements](docs/requirements.md) — Functional and non-functional requirements by role.
- [System Architecture](docs/architecture.md) — Component boundaries, security principles, and data flow.
- [Setup Instructions](docs/setup.md) — How to install PostgreSQL, Android Studio, and run the project on Windows.
- [Database Design](docs/database-design.md) — Complete 19-table PostgreSQL schema, relationships, constraints, and snapshots.
- `docs/api-docs.md` — *(Updated incrementally)* REST API endpoints, request payloads, and response formats.

---

## Development Status

- [x] **Phase 1**: Project planning, folder structure, initial documentation, backend & Android scaffolding
- [x] **Phase 2**: Database design (19 entities, relationships, constraints, migrations)
- [x] **Phase 3**: Android design foundation (Chill Restaurant branding, colors, typography, reusable components)
- [ ] **Phase 4**: Authentication (Registration, Login, Logout, JWT persistence, Role handling)
- [ ] **Phase 5**: Menu (Categories, Food listings, Search, Food details, Images)
- [ ] **Phase 6**: Cart (Add/remove items, Quantity changes, Cart calculations)
- [ ] **Phase 7**: Checkout (Addresses, Delivery fees, Promotions, Order creation)
- [ ] **Phase 8**: Payments (Paystack integration, Backend verification, Payment records)
- [ ] **Phase 9**: Orders (Order history, Order details, Status updates)
- [ ] **Phase 10**: Delivery (Rider assignments, Delivery status, Location tracking)
- [ ] **Phase 11**: Notifications
- [ ] **Phase 12**: Reviews and promotions
- [ ] **Phase 13**: Admin and staff functionality
- [ ] **Phase 14**: Testing and improvements
