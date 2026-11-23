# Chill Restaurant — Development Environment Setup Guide (Windows)

Because PostgreSQL and Android Studio are not yet installed on your machine, this guide walks you through setting up your Windows development environment step by step.

---

## 1. Current Environment Status

- **Operating System**: Windows
- **Java / JDK**: Oracle Java 25.0.2 LTS is currently installed on your `PATH`.
  - *Tip for Gradle & Android*: Kotlin and the Android Gradle Plugin work best with **JDK 21 LTS** (or the JetBrains Runtime JDK 21 bundled automatically with Android Studio). Once you install Android Studio, you can point `JAVA_HOME` to Android Studio's bundled JDK (`C:\Program Files\Android\Android Studio\jbr`).
- **Git**: Installed and working.

---

## 2. Installing PostgreSQL (Local Database)

1. **Download PostgreSQL 16 or 17 for Windows**:
   - Visit [https://www.postgresql.org/download/windows/](https://www.postgresql.org/download/windows/) and download the official EnterpriseDB installer.
2. **Run the Installer**:
   - Keep the default components checked (**PostgreSQL Server**, **pgAdmin 4**, **Command Line Tools**).
   - Set a superuser password for the `postgres` user (for example, `postgres` for local development — remember what you choose!).
   - Keep the default port: `5432`.
3. **Add `psql` to your Windows PATH (Optional but Recommended)**:
   - Add `C:\Program Files\PostgreSQL\17\bin` (or `16\bin`) to your user `PATH` environment variable so you can run `psql` from PowerShell.
4. **Create the Chill Restaurant Database**:
   - Open **SQL Shell (psql)** or **pgAdmin 4** and run:
     ```sql
     CREATE DATABASE chill_restaurant;
     ```

---

## 3. Installing Android Studio (Android SDK & Emulator)

1. **Download Android Studio**:
   - Visit [https://developer.android.com/studio](https://developer.android.com/studio) and download the latest Windows installer.
2. **Run the Setup Wizard**:
   - Select **Standard Installation**. This installs:
     - **Android SDK** (usually at `C:\Users\<YourUsername>\AppData\Local\Android\Sdk`)
     - **Android SDK Platform-Tools** (`adb`)
     - **Android Emulator** and a virtual device (Pixel Phone with Android 14 / API 34+)
     - **Bundled JDK 21 (JBR)** at `C:\Program Files\Android\Android Studio\jbr`
3. **Use Android Studio's Bundled JDK 21 in PowerShell (If Needed)**:
   - Once Android Studio is installed, you can set `JAVA_HOME` in PowerShell before running Gradle commands:
     ```powershell
     $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
     $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
     ```

---

## 4. Configuring and Running the Backend (`backend/`)

1. **Environment Variables**:
   - Copy `backend/.env.example` to `backend/.env` (or set environment variables in IntelliJ / Android Studio Run Configuration).
   - Default local values in `AppConfig.kt`:
     - `SERVER_PORT=8080`
     - `DB_URL=jdbc:postgresql://localhost:5432/chill_restaurant`
     - `DB_USER=postgres`
     - `DB_PASSWORD=postgres`
     - `JWT_SECRET=chill-restaurant-local-dev-secret-change-in-prod`
     - `PAYSTACK_SECRET_KEY=sk_test_your_paystack_test_key_here`
2. **Running the Backend**:
   - Open the `backend/` folder in IntelliJ IDEA (or Android Studio) and run `Application.kt`, or via Gradle once JDK 21 is configured:
     ```powershell
     cd backend
     ./gradlew run
     ```
3. **Testing the Health Endpoint**:
   - Open `http://localhost:8080/api/health` in your browser or run:
     ```powershell
     Invoke-RestMethod http://localhost:8080/api/health
     ```

---

## 5. Opening and Running the Android App (`android-app/`)

1. Open **Android Studio**.
2. Click **Open** and select the `c:\Users\emman\Desktop\ChoRestaurant_Kotlin\android-app` folder.
3. Wait for Android Studio to sync Gradle and download the required dependencies.
4. Select an **Android Emulator** (or physical Android device) from the toolbar and click **Run ('app')**.
   - Note: By default, the Android app connects to `http://10.0.2.2:8080/` (which points from the Android Emulator to `localhost:8080` on your PC).
