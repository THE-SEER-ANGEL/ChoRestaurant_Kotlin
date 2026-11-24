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
