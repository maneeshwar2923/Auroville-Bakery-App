# Auroville Bakery

A native Android (Kotlin) ordering and pre-booking app for **Auroville Bakery** (Auroville, Tamil Nadu), backed by **Supabase** for authentication, live menu inventory, cloud cart sync, atomic order placement, and the **Crumbs** loyalty program.

---

## Features

- **Authentication & Session Persistence**
  - Email/password sign-up and sign-in via Supabase Auth (`SplashActivity`, `LoginActivity`, `SignupActivity`).
  - Automatic session restoration across launches via `SessionHelper` (`SharedPreferences`).
- **Menu Browsing, Search & Filtering**
  - Live product catalog fetched from Supabase (`products` where `is_available = true`), mapped to local product drawables.
  - Auto-scrolling promotional banner carousel (`ViewPager2`), featured item quick-cards, and category filter chips (`All`, `Breads`, `Pastries`, `Cakes`, `Cookies`, `Pies`, `Pizza`).
  - Focus-mode live product search overlay with instant add-to-cart or bottom-sheet details (`ProductDetailBottomSheet`), plus a full `ProductDetailActivity` via context menu.
- **Cloud Cart, Promo Codes & Crumbs Loyalty**
  - Cart items synced with Supabase (`cart_items`) via `CartManager`, with a sticky cart bar on the Home screen.
  - Promo code support in checkout: `BAKE50` (50% off first order) and `ORGANIC20` (20% off).
  - **Crumbs Loyalty Program**: Earn Crumbs on orders (1 Crumb per ₹10 spent) and redeem available Crumbs in the cart for order discounts.
- **Pickup Pre-Booking & Payments**
  - Select a pickup time with `TimePickerDialog` (`PreBookingFragment`).
  - Pay via **UPI** (deep-link `upi://pay` intent) or **Cash on Pickup**.
  - Atomic server-side order processing via Supabase RPC (`place_order`), which validates stock, creates the order, deducts inventory, awards Crumbs, and clears the cart.
  - Optional SMS order confirmation sent via `SmsManager` to the user's profile phone number.
- **Custom Cake Pre-Booking**
  - Dedicated custom cake builder (`CustomCakeFragment`) supporting flavor selection, weight (`0.5 kg`–`3.0 kg`), eggless option, custom cake message, pickup date (minimum 1-day advance notice) & time, and UPI/Cash payment.
- **Order History & Cancellation**
  - View past orders sorted by date (`OrderHistoryFragment`) and inspect itemized order details (`OrderDetailActivity`).
  - Cancel orders still in `placed` status (updates status to `cancelled` and adjusts Crumbs).
- **Profile & About (SDG 12)**
  - Manage user profile details and track Crumbs balance (`ProfileFragment`).
  - Learn about Auroville Bakery's history (since 1972) and **UN SDG 12: Responsible Consumption & Production** practices, with one-tap Call, Email, and Instagram actions (`AboutFragment`).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Kotlin `2.1.10` |
| **Android SDK** | `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`, AGP `9.0.1` |
| **UI** | Android Views (XML), Material Components `1.13.0`, `ConstraintLayout`, `RecyclerView`, `CardView`, `ViewPager2` |
| **Backend** | Supabase (`supabase-kt 3.1.1`: `postgrest-kt`, `auth-kt`, `realtime-kt`) |
| **Networking & Serialization** | Ktor Android Client `3.1.1`, `kotlinx-serialization-json 1.8.0` |
| **Concurrency** | Kotlin Coroutines + `androidx.lifecycle:lifecycle-runtime-ktx 2.9.0` |

---

## Project Structure

```text
AurovilleBakeryFinal/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/example/aurovillebakeryfinal/
│   │   ├── SplashActivity.kt             # Launch screen & session restore
│   │   ├── LoginActivity.kt              # Email/password login
│   │   ├── SignupActivity.kt             # Registration & pending profile cache
│   │   ├── MainActivity.kt               # Bottom navigation host & options menu
│   │   ├── HomeFragment.kt               # Banners, search, filters, menu list
│   │   ├── ProductDetailBottomSheet.kt   # Quick product details modal
│   │   ├── ProductDetailActivity.kt      # Full product detail screen
│   │   ├── CartFragment.kt               # Cart review, promo codes, Crumbs redeem
│   │   ├── PreBookingFragment.kt         # Pickup time, UPI/Cash checkout, RPC + SMS
│   │   ├── CustomCakeFragment.kt         # Custom cake pre-booking flow
│   │   ├── OrderHistoryFragment.kt       # Past orders list
│   │   ├── OrderDetailActivity.kt        # Order breakdown & cancellation
│   │   ├── OrderSuccessFragment.kt       # Confirmation view
│   │   ├── ProfileFragment.kt            # Profile editing & Crumbs tracker
│   │   ├── AboutFragment.kt              # Bakery story, SDG 12 & contact links
│   │   ├── SupabaseManager.kt            # Supabase client, RPC & AppConstants
│   │   ├── CartManager.kt                # Cloud cart CRUD & local cache
│   │   ├── SessionHelper.kt              # Auth token persistence helper
│   │   └── Product.kt / Order.kt / CartItem.kt / UserProfile.kt
│   └── res/                              # Layouts, drawables, menus, values
├── gradle/libs.versions.toml             # Version catalog
├── supabase_migration_v2.sql             # Database migrations (v2)
├── supabase_migration_v3.sql             # Database migrations (v3)
├── supabase_migration_v4.sql             # Roles, POS/plans, pg_cron & place_order RPC
└── v4_atomic_orders_and_rls.sql          # Atomic order RPC & Row Level Security policies
```

---

## Getting Started

### Prerequisites

- **Android Studio** (compatible with AGP `9.0.1` and JDK 11+)
- **Android SDK 36** (minimum device API level 24)
- A **Supabase** project (or use the configured project schema)

### Setup & Run

1. **Clone the repository**
   ```bash
   git clone https://github.com/maneeshwar2923/Auroville-Bakery-App.git
   cd Auroville-Bakery-App
   ```

2. **Database setup (if using your own Supabase instance)**
   - Run the SQL migration scripts in order (`supabase_migration_v2.sql` → `supabase_migration_v3.sql` → `supabase_migration_v4.sql` → `v4_atomic_orders_and_rls.sql`) in the Supabase SQL Editor.
   - Update `SUPABASE_URL`, `SUPABASE_KEY`, and `AppConstants` (such as `UPI_VPA` and `UPI_NAME`) in `app/src/main/java/com/example/aurovillebakeryfinal/SupabaseManager.kt`.

3. **Build and run**
   - Open the project in Android Studio, allow Gradle sync to complete, and run the `app` configuration on an emulator or physical Android device.
   - Or build from the command line:
     ```bash
     ./gradlew assembleDebug
     ```

---

## Permissions

- `android.permission.INTERNET` — Required for Supabase Auth, PostgREST, and Realtime requests.
- `android.permission.SEND_SMS` — Used to send local SMS order confirmations after pickup pre-booking.
