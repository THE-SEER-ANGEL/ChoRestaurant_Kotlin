# Chill Restaurant — REST API Documentation

This document specifies the HTTP endpoints exposed by the **Chill Restaurant Ktor Backend** (`backend/`).

- **Base Local URL (PC Browser / PowerShell)**: `http://localhost:8080`
- **Base Local URL (Android Emulator)**: `http://10.0.2.2:8080`
- **Authentication**: Protected endpoints require the header:
  ```http
  Authorization: Bearer <jwt_token>
  ```

---

## 1. System Health

### `GET /api/health`
Checks whether the Ktor server is running and reports the PostgreSQL database connection status.

- **Authentication**: Public
- **Response (`200 OK`)**:
  ```json
  {
    "service": "Chill Restaurant Backend API",
    "status": "UP",
    "environment": "development",
    "databaseConnected": true,
    "databaseStatus": "Connected to PostgreSQL"
  }
  ```

---

## 2. Authentication & Profile (`/api/v1/auth`)

### 2.1 `POST /api/v1/auth/register`
Registers a new customer account (`role = CUSTOMER`). Automatically creates the user's `CustomerProfile` and empty `Cart` inside a database transaction.

- **Authentication**: Public
- **Request Body**:
  ```json
  {
    "fullName": "Ada Okafor",
    "email": "ada@example.com",
    "phone": "+2348012345678",
    "password": "StrongPassword123"
  }
  ```
- **Success Response (`201 Created`)**:
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresInSeconds": 86400,
    "user": {
      "id": 1,
      "email": "ada@example.com",
      "phone": "+2348012345678",
      "fullName": "Ada Okafor",
      "role": "CUSTOMER",
      "isActive": true,
      "avatarUrl": null,
      "dietaryPreferences": null,
      "loyaltyPoints": 0,
      "vehicleType": null,
      "vehiclePlateNumber": null,
      "availabilityStatus": null
    }
  }
  ```
- **Error Responses**:
  - `400 Bad Request`: Validation error (e.g., invalid email or password < 6 characters).
  - `409 Conflict`: Email or phone number is already registered.

---

### 2.2 `POST /api/v1/auth/login`
Authenticates an existing account across any of the 4 roles (`CUSTOMER`, `STAFF`, `RIDER`, `ADMIN`).

- **Authentication**: Public
- **Request Body**:
  ```json
  {
    "email": "ada@example.com",
    "password": "StrongPassword123"
  }
  ```
- **Success Response (`200 OK`)**: Returns the same `AuthResponse` object (`token`, `expiresInSeconds`, `user`).
- **Error Responses**:
  - `401 Unauthorized`: Invalid email or password.
  - `403 Forbidden`: Account is deactivated (`is_active = false`).

---

### 2.3 `GET /api/v1/auth/me`
Fetches the latest profile and role metadata for the currently authenticated user.

- **Authentication**: Required (`Bearer JWT`)
- **Success Response (`200 OK`)**: Returns `UserDto`.

---

### 2.4 `PUT /api/v1/auth/profile`
Updates the current user's profile fields (and role-specific fields such as `dietaryPreferences` for customers or `vehicleType` / `availabilityStatus` for riders).

- **Authentication**: Required (`Bearer JWT`)
- **Request Body**:
  ```json
  {
    "fullName": "Ada Okafor",
    "phone": "+2348012345678",
    "dietaryPreferences": "Spicy, No Peanuts"
  }
  ```
- **Success Response (`200 OK`)**: Returns updated `UserDto`.

---

### 2.5 `POST /api/v1/auth/logout`
Validates the token and acknowledges logout while the Android client clears its local Jetpack DataStore session.

- **Authentication**: Required (`Bearer JWT`)
- **Success Response (`200 OK`)**:
  ```json
  {
    "message": "Logged out successfully. Client should discard local JWT token."
  }
  ```

---

## 3. Menu & Food Catalog (`/api/v1/menu`)

### 3.1 `GET /api/v1/menu/home`
Returns the consolidated Customer Home feed in a single request: active categories, featured chef specials, popular items, and any active promotional campaign banner.

- **Authentication**: Public
- **Success Response (`200 OK`)**: Returns `MenuHomeFeedDto` (`categories`, `featuredItems`, `popularItems`, `activeCampaign`).

### 3.2 `GET /api/v1/menu/categories`
Lists all active food categories ordered by `displayOrder`, including `availableItemCount`.

- **Authentication**: Public
- **Success Response (`200 OK`)**: Array of `CategoryDto`.

### 3.3 `GET /api/v1/menu/items`
Searches and filters menu food items.

- **Authentication**: Public
- **Optional Query Parameters**:
  - `categoryId` (`Long`) — Filter by category primary key
  - `categorySlug` (`String`) — Filter by category slug (e.g., `signature-grills`)
  - `search` (`String`) — Case-insensitive keyword search across meal name, description, and category
  - `availableOnly` (`Boolean`) — Return only currently available meals
  - `featuredOnly` (`Boolean`) — Return only featured meals
  - `maxPrice` (`Double`) — Maximum price filter
  - `maxPrepMinutes` (`Int`) — Maximum estimated preparation time in minutes
- **Success Response (`200 OK`)**: Array of `FoodItemDto`.

### 3.4 `GET /api/v1/menu/items/{id}`
Returns full details for a single food item by ID.

- **Authentication**: Public
- **Success Response (`200 OK`)**: `FoodItemDto`
- **Error Response (`404 Not Found`)**: When the food item ID does not exist.

### 3.5 `PATCH /api/v1/menu/items/{id}/availability`
Toggles whether a food item is available (`true`) or sold out (`false`).

- **Authentication**: Required (`Bearer JWT` with role `STAFF` or `ADMIN`)
- **Request Body**:
  ```json
  {
    "isAvailable": false
  }
  ```
- **Success Response (`200 OK`)**: Updated `FoodItemDto`
- **Error Responses**:
  - `401 Unauthorized`: Missing or invalid token.
  - `403 Forbidden`: Authenticated user is not `STAFF` or `ADMIN`.

---

## 4. Shopping Cart & Promo Validation (`/api/v1/cart`)

All cart endpoints require `Authorization: Bearer <jwt_token>` and return the full server-calculated `CartDto`.

### 4.1 `GET /api/v1/cart`
Fetches the customer's active shopping cart with line items, subtotal, promo discount, delivery fee, and final total.

### 4.2 `POST /api/v1/cart/items`
Adds a food item to the cart (or increments its quantity if already present).

- **Request Body**:
  ```json
  {
    "foodItemId": 1,
    "quantity": 2,
    "specialInstructions": "Extra peri-peri glaze on the side"
  }
  ```

### 4.3 `PUT /api/v1/cart/items/{foodItemId}`
Updates the quantity or special instructions for an item in the cart. Setting `quantity <= 0` removes the item.

- **Request Body**:
  ```json
  {
    "quantity": 3,
    "specialInstructions": "Extra crispy wedges"
  }
  ```

### 4.4 `DELETE /api/v1/cart/items/{foodItemId}`
Removes a specific food item from the cart.

### 4.5 `DELETE /api/v1/cart`
Clears all items and any applied promo code from the cart.

### 4.6 `POST /api/v1/cart/promo`
Validates and applies a promotional discount code (such as `CHILL20`) to the cart.

- **Request Body**:
  ```json
  {
    "code": "CHILL20"
  }
  ```

### 4.7 `DELETE /api/v1/cart/promo`
Removes the currently applied promotional code from the cart.

---

## 5. Delivery Addresses & Checkout (`/api/v1/addresses` & `/api/v1/checkout`)

All address and checkout endpoints require `Authorization: Bearer <jwt_token>`.

### 5.1 `GET /api/v1/addresses`
Lists the authenticated customer's active delivery addresses along with the calculated zone `estimatedDeliveryFee` (`1200.0`, `1500.0`, or `2000.0`).

### 5.2 `POST /api/v1/addresses`
Creates a new delivery address and updates `customer_profiles.default_address_id` if `isDefault` is `true` (or if it is the customer's first address).

- **Request Body**:
  ```json
  {
    "label": "Home",
    "recipientName": "Ada Okafor",
    "recipientPhone": "+2348031112233",
    "streetAddress": "14 Adeola Odeku Street",
    "city": "Victoria Island",
    "state": "Lagos",
    "landmark": "Opposite Mega Plaza",
    "deliveryInstructions": "Ring the gate bell",
    "isDefault": true
  }
  ```

### 5.3 `PUT /api/v1/addresses/{id}` & `DELETE /api/v1/addresses/{id}`
Updates or soft-archives (`is_archived = true`) a delivery address so historical orders referencing it are never broken.

### 5.4 `POST /api/v1/checkout/orders`
Atomically places an order inside a single database transaction:
1. Verifies delivery address ownership and snapshots `delivery_address_snapshot`, `recipient_name_snapshot`, `recipient_phone_snapshot`, and `delivery_fee_snapshot`.
2. Queries `food_items` for current prices and snapshots `food_name_snapshot`, `unit_price_snapshot`, and `line_total` into `order_items`.
3. Validates any applied `promoCode`, calculates `discount_amount`, and increments `promo_codes.used_count`.
4. Creates initial records in `orders`, `order_items`, `order_status_history`, `payments`, `deliveries`, and `notifications`, and clears the customer's shopping cart.

- **Request Body**:
  ```json
  {
    "deliveryAddressId": 1,
    "paymentMethod": "PAYSTACK",
    "promoCode": "CHILL20",
    "customerNotes": "Please pack extra napkins"
  }
  ```
- **Success Response (`201 Created`)**: Returns the complete `OrderDto` with `orderNumber`, snapshots, `items`, `statusHistory`, and `paymentReference`.

---

## 6. Payments & Paystack Verification (`/api/v1/payments`)

All payment endpoints require `Authorization: Bearer <jwt_token>`.
**Security Policy**: `PAYSTACK_SECRET_KEY` is stored exclusively on the backend. An order is never marked `PAID` until the backend verifies the transaction reference.

### 6.1 `POST /api/v1/payments/initialize`
Initializes a Paystack payment transaction for an unpaid order, converting the server-verified order total from NGN to Kobo (`1 NGN = 100 Kobo`).

- **Request Body**:
  ```json
  {
    "orderId": 1001
  }
  ```
- **Success Response (`200 OK`)**:
  ```json
  {
    "paymentId": 1,
    "orderId": 1001,
    "orderNumber": "CHL-20261124-A1B2C3",
    "transactionReference": "PAY-CHL-20261124-A1B2C3",
    "amountNgn": 17500.0,
    "amountKobo": 1750000,
    "currency": "NGN",
    "authorizationUrl": "https://checkout.paystack.com/...",
    "accessCode": "ACCESS_...",
    "isSimulatedTestMode": false
  }
  ```

### 6.2 `POST /api/v1/payments/verify`
Triggers backend-to-Paystack secret-key verification (`GET https://api.paystack.co/transaction/verify/:reference`). Upon verification, atomically updates `payments.status = SUCCESS`, `orders.payment_status = PAID`, transitions `orders.status` from `PENDING` to `CONFIRMED`, records an entry in `order_status_history`, and sends a `PAYMENT_CONFIRMATION` notification.

- **Request Body**:
  ```json
  {
    "transactionReference": "PAY-CHL-20261124-A1B2C3"
  }
  ```
- **Success Response (`200 OK`)**: Returns verified `PaymentDto`.

### 6.3 `POST /api/v1/payments/cod/{orderId}/collect`
Confirms Cash or POS on Delivery collection for an order.

- **Authentication**: Required (`Bearer JWT` with role `STAFF`, `RIDER`, or `ADMIN`)
- **Success Response (`200 OK`)**: Returns verified `PaymentDto`.

### 6.4 `GET /api/v1/payments/order/{orderId}` & `GET /api/v1/payments/my`
Lists payment audit records for a specific order or for the authenticated customer.
