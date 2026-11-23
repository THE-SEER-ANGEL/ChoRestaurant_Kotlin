# Chill Restaurant — System Requirements

This document captures the functional and security requirements for the **Chill Restaurant Mobile Ordering System**, built independently with Kotlin, Jetpack Compose, Ktor, and PostgreSQL.

---

## 1. User Roles & Security Rules

The system supports four distinct roles:
1. `CUSTOMER`
2. `STAFF`
3. `RIDER`
4. `ADMIN`

### Core Security Rules
- **Backend Enforcement**: Authentication (JWT) and role-based authorization are enforced on every protected Ktor endpoint. The Android application never enforces security on its own.
- **No Direct Database Access**: The Android application communicates exclusively with the Ktor REST API over HTTP/HTTPS and never connects directly to PostgreSQL.
- **Server-Side Price & Total Authority**: The backend calculates and validates subtotals, promo discounts, delivery fees, and total amounts. Prices submitted by the client are never trusted.
- **Historical Snapshots**: Orders and OrderItems store snapshots of food item names, unit prices, delivery fees, and applied promotion discounts at the time of purchase so future menu changes do not alter past orders.
- **Secret Key Isolation**: The Paystack secret key (`PAYSTACK_SECRET_KEY`), database credentials, and `JWT_SECRET` live only in backend environment variables.

---

## 2. Functional Requirements by Role

### 2.1 Customer (`CUSTOMER`)
- Register, log in, log out, and manage customer profile.
- Browse food categories and available menu items.
- Search for meals and filter menu items (by category, availability, price, etc.).
- View food details, high-quality food images, prices, and estimated preparation times.
- Add meals to cart, update item quantities, remove items, and view cart totals.
- Apply and validate promotional discount codes.
- Create, edit, and select delivery addresses.
- Place an order and choose an enabled payment method (Paystack or Cash on Delivery).
- View order confirmation, order history, and detailed order receipts.
- Track real-time order progress (`PENDING` through `DELIVERED`) and active rider delivery status/location.
- Receive notifications for order, payment, delivery, and promotion events.
- Submit ratings and text reviews for eligible completed orders.

### 2.2 Restaurant Staff (`STAFF`)
- Log in securely with a staff account.
- View incoming orders and full order line-item details.
- Accept or reject incoming orders (when authorized).
- Update kitchen preparation status (`CONFIRMED` -> `PREPARING` -> `READY`).
- View historical orders.
- Toggle food item availability where permitted.

### 2.3 Delivery Rider (`RIDER`)
- Log in securely and view rider profile.
- View assigned deliveries with restaurant pickup and customer destination details.
- Accept delivery assignments when permitted.
- Update delivery status (`ASSIGNED` -> `PICKED_UP` -> `DELIVERED`).
- Share live GPS coordinates **only** during active deliveries (privacy-conscious location tracking).
- View completed delivery history.

### 2.4 Administrator (`ADMIN`)
- Manage user accounts across all roles (`CUSTOMER`, `STAFF`, `RIDER`, `ADMIN`).
- Create, update, and toggle food categories, food items, menu prices, and availability.
- Monitor and manage orders, payments, deliveries, and delivery fee rules.
- Create and manage promotional campaigns (`Campaigns`, `CampaignItems`) and discount codes (`PromoCodes`) with date ranges, min order amounts, max discounts, and usage limits.
- Moderate customer reviews and manage notifications.
- View sales reports, order volume reports, and food performance analytics.

---

## 3. Required Database Entities (19 Tables)

The PostgreSQL database (designed in detail in Phase 2) must model:
1. `Users`
2. `CustomerProfiles`
3. `Addresses`
4. `RiderProfiles`
5. `Categories`
6. `FoodItems`
7. `Campaigns`
8. `CampaignItems`
9. `PromoCodes`
10. `Carts`
11. `CartItems`
12. `Orders`
13. `OrderItems`
14. `OrderStatusHistory`
15. `Payments`
16. `Deliveries`
17. `RiderLocations`
18. `Notifications`
19. `Reviews`

---

## 4. Order Lifecycle Statuses

Orders progress through well-defined lifecycle states recorded in `OrderStatusHistory`:
- `PENDING` — Order created; awaiting payment verification (for Paystack) or staff confirmation.
- `CONFIRMED` — Order accepted by restaurant staff.
- `PREPARING` — Kitchen is actively preparing the meal.
- `READY` — Meal is packaged and ready for rider pickup.
- `ASSIGNED` — Delivery rider is assigned to the order.
- `PICKED_UP` — Rider has collected the order from the restaurant.
- `DELIVERED` — Rider has delivered the order to the customer.
- `CANCELLED` — Order cancelled (by customer before preparation, or rejected by staff/admin with reason).
