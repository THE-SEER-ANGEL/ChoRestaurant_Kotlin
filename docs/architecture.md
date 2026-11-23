# Chill Restaurant — System Architecture

This document explains how the **Chill Restaurant Mobile Ordering System** is structured, how data flows between the Android app and the Ktor backend, and how we keep the code clean and understandable.

---

## 1. High-Level System Overview

The system consists of three strictly separated tiers:

1. **Android Mobile Client (`android-app/`)**:
   - Built with **Kotlin**, **Jetpack Compose**, and **Material 3**.
   - Renders the user interface for Customers, Staff, Riders, and Admins based on the authenticated user's role.
   - Stores only local UI state and session preferences (such as the JWT access token in **Jetpack DataStore**).
   - Communicates with the backend via **Retrofit** over HTTP/JSON.

2. **Ktor Backend API (`backend/`)**:
   - Built with **Kotlin** and **Ktor Server (Netty)**.
   - Exposes RESTful JSON endpoints (`/api/v1/...`).
   - Enforces authentication (JWT verification) and role-based access control (`CUSTOMER`, `STAFF`, `RIDER`, `ADMIN`).
   - Executes all business logic: price lookups, cart/order total calculation, promo code validation, order status transitions, and **Paystack** payment verification.
   - Communicates with PostgreSQL using **HikariCP** connection pooling and **JetBrains Exposed** SQL DSL inside atomic database transactions.

3. **PostgreSQL Database (`database/`)**:
   - Relational database storing the 19 core entities.
   - Schema changes are managed through versioned SQL migration files (`database/migrations/V1__...sql`) applied by **Flyway**.

```mermaid
flowchart TB
    subgraph Client["1. Android Application (Kotlin + Jetpack Compose)"]
        Screens["Compose UI Screens & Reusable Components"]
        VM["Screen ViewModels (StateFlow<UiState>)"]
        Net["Retrofit ApiService + OkHttp AuthInterceptor"]
        Store["Jetpack DataStore (JWT & User Session)"]

        Screens --> VM
        VM --> Net
        VM --> Store
        Store -.->|"Reads JWT Token"| Net
    end

    subgraph Server["2. Ktor Backend Server (Kotlin)"]
        Router["Ktor Routing & Role Guards"]
        Service["Services (Auth, Menu, Cart, Order, Payment, Delivery)"]
        DBAccess["Exposed SQL DSL + Transactions"]
        Flyway["Flyway Migration Runner"]

        Router --> Service
        Service --> DBAccess
    end

    subgraph Infra["3. Database & External Gateways"]
        Postgres[("PostgreSQL Database (19 Tables)")]
        Paystack["Paystack API (Payment Verification)"]
    end

    Net <-->|"REST JSON over HTTP/HTTPS"| Router
    DBAccess <-->|"JDBC (HikariCP)"| Postgres
    Flyway -->|"Applies database/migrations/*.sql"| Postgres
    Service <-->|"HTTPS + PAYSTACK_SECRET_KEY"| Paystack
```

---

## 2. Backend Architecture (`backend/`)

We organize the backend by clear responsibilities without unnecessary abstraction layers:

- **`Application.kt`**: Starts the Ktor Netty server, loads configuration, initializes the database pool if configured, and registers plugins and routes.
- **`config/`**:
  - `AppConfig.kt`: Reads environment variables (with sensible local development defaults for non-secret settings) into a strongly typed Kotlin data class.
  - `DatabaseFactory.kt`: Configures the **HikariCP** connection pool, runs **Flyway** migrations from `../database/migrations`, and provides a helper `dbQuery { ... }` function to run database queries on an I/O coroutine dispatcher inside a SQL transaction.
- **`models/`**: `@Serializable` Kotlin data classes for API requests, responses, and enums (`UserRole`, `OrderStatus`, `PaymentStatus`, `DeliveryStatus`).
- **`database/`**: JetBrains Exposed `Table` objects matching the SQL migration tables so queries are compile-time checked.
- **`services/`**: Plain Kotlin classes containing business rules (e.g., `OrderService` calculating subtotal + delivery fee - promo discount inside a single database transaction).
- **`routes/`**: Ktor `Route` extension functions grouped by feature (`authRoutes`, `menuRoutes`, `cartRoutes`, `orderRoutes`, `paymentRoutes`, `deliveryRoutes`, `adminRoutes`).

---

## 3. Android App Architecture (`android-app/`)

To keep the Android code straightforward for learning and debugging:

1. **Unidirectional Data Flow (Screen <-> ViewModel)**:
   - Each screen has a Kotlin `data class` representing its state (for example, `MenuUiState(isLoading, categories, items, errorMessage)`).
   - The `ViewModel` exposes `val uiState: StateFlow<MenuUiState>` and simple functions like `loadMenu()` or `onSearchQueryChange(query)`.
   - The `@Composable` screen observes `uiState.collectAsStateWithLifecycle()` and renders the UI.
2. **Simple Manual Dependency Container (`AppContainer`)**:
   - Instead of code-generating frameworks like Dagger/Hilt that hide how objects are created, `ChillApplication` holds an `AppContainer` instance that explicitly creates `SessionDataStore`, `OkHttpClient`, `Retrofit`, and `ChillApiService`.
3. **Android Emulator to Localhost Networking**:
   - When running on the Android Emulator, `http://10.0.2.2:8080/` maps directly to `http://localhost:8080/` on your Windows development PC.

---

## 4. Security Architecture

| Security Concern | How It Is Handled |
| :--- | :--- |
| **Password Storage** | Never stored in plain text. Hashed with **BCrypt** (`at.favre.lib:bcrypt`) before inserting into `Users`. |
| **API Authentication** | Stateless **JWT** signed with `HMAC256` using `JWT_SECRET`. Sent by Android in the `Authorization: Bearer <token>` header. |
| **Role Authorization** | Custom Ktor helper checks the `role` claim in the verified JWT (`CUSTOMER`, `STAFF`, `RIDER`, `ADMIN`) against the route's required roles. |
| **Order Pricing Integrity** | Checkout requests only submit item IDs, quantities, address ID, and an optional promo code. The backend queries `FoodItems`, `PromoCodes`, and delivery fees inside a database transaction and writes immutable snapshots to `Orders` and `OrderItems`. |
| **Paystack Verification** | The backend uses `PAYSTACK_SECRET_KEY` to call Paystack's transaction verification endpoint (`GET https://api.paystack.co/transaction/verify/:reference`) before marking any payment as `SUCCESS` or order as paid. |
| **Rider Location Privacy** | The Android app only requests and transmits rider location updates while the rider has an active delivery (`PICKED_UP` / `IN_TRANSIT`) and stops immediately upon delivery completion. |
