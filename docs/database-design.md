# Cho Restaurant — Database Design & Schema Specification

This document defines the complete, independently designed **PostgreSQL** database schema for the **Cho Restaurant Mobile Ordering System**.

---

## 1. Design Goals & Principles

1. **19 Core Entities**: Covers every domain requirement across `CUSTOMER`, `STAFF`, `RIDER`, and `ADMIN` workflows.
2. **Historical Integrity (Snapshots)**:
   - When a customer places an order, `orders` and `order_items` store **immutable snapshots** of `food_name_snapshot`, `unit_price_snapshot`, `delivery_fee_snapshot`, `promo_code_snapshot`, and `delivery_address_snapshot`.
   - Future changes to menu prices, delivery fees, or customer addresses never corrupt past order records or financial reports.
3. **Safe Deletion Rules (`ON DELETE`)**:
   - `RESTRICT` is used on financial and historical records (`orders.customer_id`, `payments.order_id`, `deliveries.order_id`, `food_items.category_id`) so critical records cannot be accidentally wiped out.
   - `CASCADE` is used for dependent owned data (`customer_profiles`, `rider_profiles`, `cart_items`, `order_items`, `order_status_history`).
   - `SET NULL` is used for optional references where history must outlive the referenced entity (`order_items.food_item_id`, `orders.promo_code_id`, `deliveries.rider_id`).
4. **Privacy-By-Design Rider Location Tracking**:
   - `rider_locations` requires a non-null `delivery_id` foreign key, ensuring location points are only recorded in the context of an active delivery assignment.
5. **Audit Trail & Timestamps**:
   - Every table includes `created_at` (and `updated_at` for mutable entities), plus `order_status_history` and `payments` provide complete audit trails.

---

## 2. Entity-Relationship Overview (Mermaid ER Diagram)

```mermaid
erDiagram
    users ||--o| customer_profiles : "has profile"
    users ||--o| rider_profiles : "has rider profile"
    users ||--o{ addresses : "owns"
    users ||--o| carts : "has active cart"
    users ||--o{ orders : "places"
    users ||--o{ payments : "initiates"
    users ||--o{ notifications : "receives"
    users ||--o{ reviews : "writes"

    categories ||--o{ food_items : "contains"
    campaigns ||--o{ campaign_items : "includes"
    food_items ||--o{ campaign_items : "featured in"
    campaigns ||--o{ promo_codes : "linked to"

    carts ||--o{ cart_items : "contains"
    food_items ||--o{ cart_items : "added as"
    promo_codes ||--o{ carts : "applied to"

    orders ||--o{ order_items : "contains"
    orders ||--o{ order_status_history : "tracks status"
    orders ||--o{ payments : "paid via"
    orders ||--o| deliveries : "fulfilled by"
    orders ||--o{ reviews : "reviewed in"
    food_items ||--o{ order_items : "referenced by"

    deliveries ||--o{ rider_locations : "tracks active route"
```

---

## 3. Roles & Status Enumerations

### 3.1 User Roles (`users.role`)
- `CUSTOMER` — Standard customer ordering food.
- `STAFF` — Kitchen and restaurant counter staff managing order preparation and menu availability.
- `RIDER` — Delivery personnel fulfilling assigned orders.
- `ADMIN` — Full system administrator.

### 3.2 Order Status Lifecycle (`orders.status` & `order_status_history.new_status`)
| Status | Meaning | Who Triggers It |
| :--- | :--- | :--- |
| `PENDING` | Order created; awaiting payment verification (Paystack) or staff confirmation | Customer (Checkout) |
| `CONFIRMED` | Payment verified (or COD accepted) and order accepted by restaurant | Staff / Backend Payment Webhook |
| `PREPARING` | Kitchen has started preparing the order | Staff |
| `READY` | Food is cooked, packaged, and ready for rider pickup | Staff |
| `ASSIGNED` | A delivery rider has been assigned to the order | Admin / Staff / Rider |
| `PICKED_UP` | Rider has collected the food package from the restaurant | Rider |
| `DELIVERED` | Rider has handed the order to the customer | Rider |
| `CANCELLED` | Order cancelled before completion (with `cancellation_reason`) | Customer (while `PENDING`) / Staff / Admin |

### 3.3 Payment Methods & Statuses
- **Payment Methods**: `PAYSTACK`, `CASH_ON_DELIVERY`
- **Order Payment Status (`orders.payment_status`)**: `PENDING`, `PAID`, `FAILED`, `REFUNDED`
- **Transaction Status (`payments.status`)**: `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED`

### 3.4 Delivery Statuses (`deliveries.status`)
- `PENDING_ASSIGNMENT` -> `ASSIGNED` -> `ACCEPTED` -> `PICKED_UP` -> `IN_TRANSIT` -> `DELIVERED` (or `CANCELLED`)

### 3.5 Rider Availability (`rider_profiles.availability_status`)
- `OFFLINE`, `AVAILABLE`, `BUSY`

### 3.6 Discount Types (`campaigns.discount_type`, `promo_codes.discount_type`)
- `PERCENTAGE` (e.g., 15% off)
- `FIXED_AMOUNT` (e.g., 1000.00 off)

---

## 4. Detailed Specification of All 19 Entities

### 1. `users`
Stores authentication credentials and role assignments for all 4 user types.
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `email`, `phone`
- **Check Constraints**: `role IN ('CUSTOMER', 'STAFF', 'RIDER', 'ADMIN')`
- **Indexes**: `idx_users_role`, `idx_users_email`

### 2. `customer_profiles`
One-to-one extension of `users` for customer-specific preferences.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE`
  - `default_address_id BIGINT REFERENCES addresses(id) ON DELETE SET NULL`
- **Columns**: `avatar_url`, `dietary_preferences`, `loyalty_points (DEFAULT 0)`

### 3. `addresses`
Customer saved delivery addresses.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**: `user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE`
- **Columns**: `label`, `recipient_name`, `recipient_phone`, `street_address`, `city`, `state`, `postal_code`, `landmark`, `delivery_instructions`, `latitude`, `longitude`, `is_default`, `is_archived`
- **Indexes**: `idx_addresses_user_id`

### 4. `rider_profiles`
One-to-one extension of `users` for delivery riders.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**: `user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE`
- **Columns**: `vehicle_type`, `vehicle_plate_number`, `license_number`, `availability_status`, `is_verified`, `total_deliveries`
- **Check Constraints**: `availability_status IN ('OFFLINE', 'AVAILABLE', 'BUSY')`

### 5. `categories`
Menu categories (e.g., "Signature Grills", "Burgers & Wraps", "Chilled Drinks", "Desserts").
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `name`, `slug`
- **Columns**: `description`, `image_url`, `display_order`, `is_active`

### 6. `food_items`
Individual meals and drinks available on the menu.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**: `category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT`
- **Unique Constraints**: `slug`
- **Columns**: `name`, `description`, `image_url`, `price`, `estimated_prep_minutes`, `is_available`, `is_featured`, `calories`, `spicy_level (0..3)`, `average_rating (0..5)`, `review_count`
- **Indexes**: `idx_food_items_category_id`, `idx_food_items_available`

### 7. `campaigns`
Time-bounded promotional campaigns (e.g., "Weekend Chill Feast").
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**: `created_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
- **Columns**: `title`, `description`, `banner_image_url`, `discount_type`, `discount_value`, `start_at`, `end_at`, `is_active`
- **Check Constraints**: `end_at > start_at`, `discount_value > 0`

### 8. `campaign_items`
Many-to-many join linking eligible `food_items` to a `campaign`.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `campaign_id BIGINT NOT NULL REFERENCES campaigns(id) ON DELETE CASCADE`
  - `food_item_id BIGINT NOT NULL REFERENCES food_items(id) ON DELETE CASCADE`
- **Unique Constraints**: `UNIQUE (campaign_id, food_item_id)`

### 9. `promo_codes`
Redeemable discount codes validated by the backend at cart/checkout.
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `code`
- **Foreign Keys**: `campaign_id BIGINT REFERENCES campaigns(id) ON DELETE SET NULL`
- **Columns**: `description`, `discount_type`, `discount_value`, `min_order_amount`, `max_discount_amount`, `usage_limit`, `per_user_limit`, `used_count`, `start_at`, `end_at`, `is_active`

### 10. `carts`
Active shopping cart per customer.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE`
  - `promo_code_id BIGINT REFERENCES promo_codes(id) ON DELETE SET NULL`

### 11. `cart_items`
Line items currently in a customer's shopping cart.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `cart_id BIGINT NOT NULL REFERENCES carts(id) ON DELETE CASCADE`
  - `food_item_id BIGINT NOT NULL REFERENCES food_items(id) ON DELETE CASCADE`
- **Columns**: `quantity (CHECK > 0)`, `special_instructions`
- **Unique Constraints**: `UNIQUE (cart_id, food_item_id)`

### 12. `orders`
Master order record with financial and delivery snapshots.
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `order_number`
- **Foreign Keys**:
  - `customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT`
  - `delivery_address_id BIGINT REFERENCES addresses(id) ON DELETE SET NULL`
  - `promo_code_id BIGINT REFERENCES promo_codes(id) ON DELETE SET NULL`
  - `confirmed_by_staff_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
- **Snapshot Columns**:
  - `delivery_address_snapshot TEXT NOT NULL`
  - `recipient_name_snapshot VARCHAR(150) NOT NULL`
  - `recipient_phone_snapshot VARCHAR(30) NOT NULL`
  - `subtotal_amount NUMERIC(12, 2) NOT NULL`
  - `discount_amount NUMERIC(12, 2) NOT NULL`
  - `delivery_fee_snapshot NUMERIC(12, 2) NOT NULL`
  - `total_amount NUMERIC(12, 2) NOT NULL`
  - `promo_code_snapshot VARCHAR(50)`
- **Indexes**: `idx_orders_customer_id`, `idx_orders_status`, `idx_orders_created_at`

### 13. `order_items`
Purchased meals within an order, preserving historical name and unit price.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE`
  - `food_item_id BIGINT REFERENCES food_items(id) ON DELETE SET NULL`
- **Snapshot Columns**: `food_name_snapshot`, `unit_price_snapshot`, `quantity`, `line_total`, `special_instructions`

### 14. `order_status_history`
Immutable log of every status transition for an order.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE`
  - `changed_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
- **Columns**: `previous_status`, `new_status`, `note`, `created_at`

### 15. `payments`
Records payment attempts and backend Paystack verification results.
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `transaction_reference`
- **Foreign Keys**:
  - `order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE RESTRICT`
  - `user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT`
- **Columns**: `payment_method`, `status`, `amount`, `currency`, `provider_reference`, `provider_response_json`, `verified_at`

### 16. `deliveries`
Tracks rider assignment and fulfillment timing for an order.
- **Primary Key**: `id BIGSERIAL`
- **Unique Constraints**: `order_id`
- **Foreign Keys**:
  - `order_id BIGINT NOT NULL UNIQUE REFERENCES orders(id) ON DELETE RESTRICT`
  - `rider_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
  - `assigned_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
- **Columns**: `status`, `pickup_address`, `destination_address`, `destination_latitude`, `destination_longitude`, `delivery_fee`, `assigned_at`, `accepted_at`, `picked_up_at`, `delivered_at`, `delivery_notes`

### 17. `rider_locations`
GPS breadcrumbs captured **only** during an active delivery.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `rider_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE`
  - `delivery_id BIGINT NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE`
- **Columns**: `latitude`, `longitude`, `heading`, `speed_kmh`, `recorded_at`
- **Indexes**: `idx_rider_locations_delivery_recorded (delivery_id, recorded_at DESC)`

### 18. `notifications`
In-app and push notification records for customers, staff, and riders.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE`
  - `order_id BIGINT REFERENCES orders(id) ON DELETE SET NULL`
- **Columns**: `type`, `title`, `message`, `is_read`, `read_at`, `created_at`

### 19. `reviews`
Customer ratings and reviews for eligible `DELIVERED` orders.
- **Primary Key**: `id BIGSERIAL`
- **Foreign Keys**:
  - `order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE`
  - `customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE`
  - `food_item_id BIGINT REFERENCES food_items(id) ON DELETE SET NULL`
  - `moderated_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL`
- **Columns**: `rating (1..5)`, `comment`, `moderation_status`, `moderation_note`
- **Unique Constraints**: `UNIQUE NULLS NOT DISTINCT (order_id, customer_id, food_item_id)` so a customer cannot submit duplicate reviews for the same order/item.
