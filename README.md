# PG Booking

A native Android marketplace for **Paying Guest (PG) accommodation**. Tenants discover and book beds, owners list and manage their properties and earnings, and admins verify owners and listings. Built with Kotlin, Jetpack Compose and Firebase.

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Booking Flow](#booking-flow)
- [Data Model](#data-model)
- [Getting Started](#getting-started)
- [Firestore Security Rules and Tests](#firestore-security-rules-and-tests)
- [Configuration](#configuration)
- [Known Limitations](#known-limitations)
- [Contributing](#contributing)

## Features

### Tenant
- Sign in with Google (Firebase Authentication with Credential Manager)
- Explore approved PGs with filters such as city and gender type (Boys, Girls, Co-living)
- View property details: photos, amenities, house rules, rooms, beds and reviews
- Save favourite properties
- Book a bed by **instant booking** or **owner approval**, with a time-limited reservation
- Checkout and payment, booking history and cancellation
- Rate and review a property
- In-app notifications

### Owner
- Create an owner profile (business name, phone, city, UPI ID) and go through verification
- Add and manage properties
- Manage inventory: add rooms (Single, Twin or Triple sharing) with beds generated automatically, and set bed status (Available, Reserved, Occupied, Maintenance)
- Approve or reject booking requests
- Track earnings and commissions, and request payouts

### Admin
- Admin console for verifying owners and approving, rejecting or suspending properties
- Review bookings, payments and payout requests, and settle payouts
- Configure the platform commission percentage and the reservation hold time
- Seed a demo catalogue for testing

Users can switch between the Tenant and Owner roles from their profile. The UI adapts to the screen size, using a bottom navigation bar on phones and a navigation rail on wider screens.

## Tech Stack

| Area | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM with repositories, `ViewModel` and `StateFlow` |
| Backend | Firebase Authentication, Cloud Firestore |
| Sign-in | AndroidX Credential Manager, Google ID |
| Images | Coil |
| Async | Kotlin Coroutines |
| Build | Gradle (Kotlin DSL), version catalog, KSP, Secrets Gradle Plugin |
| Testing | JUnit, Robolectric, Compose UI tests, Espresso, Firebase rules unit testing |

Android configuration: `minSdk 24`, `targetSdk 36`, `compileSdk 36`, Java 11.

## Project Structure

```
PG_booking/
├── app/src/main/java/com/example/
│   ├── MainActivity.kt              # App entry, auth gate, role-based navigation
│   ├── data/
│   │   ├── model/PgModels.kt        # Entities, enums, catalogue and formatters
│   │   └── repository/              # TenantRepository, OwnerAndAdminRepository, error handling
│   └── ui/
│       ├── auth/                    # Sign-in screen and helpers
│       ├── tenant/                  # Explore, property detail, saved, bookings, checkout
│       ├── owner/                   # Dashboard, properties, inventory, bookings, earnings
│       ├── admin/                   # Admin console
│       ├── shared/                  # Reusable components, profile screen
│       ├── theme/                   # Colour, typography, theme
│       └── viewmodel/               # MarketplaceViewModel, OwnerAdminViewModel, UiState
├── app/src/test/                    # Unit and Robolectric tests
├── app/src/androidTest/             # Instrumented tests
├── firestore.rules                  # Firestore security rules
├── firestore.test.js                # Security rules tests (Firebase emulator)
├── firebase.json                    # Firebase and emulator configuration
├── firebase-blueprint.json          # Firebase data blueprint
├── public/assets/aistudio/          # 21-day development plan (PDF)
└── gradle/libs.versions.toml        # Dependency version catalog
```

## Booking Flow

A booking moves through these statuses:

| Status | Meaning |
| --- | --- |
| `PENDING_APPROVAL` | Approval-type booking waiting for the owner |
| `APPROVED_AWAITING_PAYMENT` | Owner approved; the tenant must pay to confirm |
| `AWAITING_PAYMENT` | Instant booking; the bed is held while payment is completed |
| `CONFIRMED` | Payment completed; the bed becomes occupied |
| `REJECTED` | Owner declined the request |
| `CANCELLED` | Cancelled by the tenant |
| `EXPIRED` | The reservation window ran out |

The reservation hold time defaults to **15 minutes** and the platform commission to **10%**. Both can be changed by an admin.

## Data Model

Firestore collections:

- `users` (with a `favorites` subcollection), `ownerProfiles`, `admins`
- `properties` (with `rooms`, `beds` and `reviews` subcollections)
- `bookings`, `payments`, `commissionRecords`, `payoutRecords`
- `notifications`
- `platformConfig`

## Getting Started

### Prerequisites

- Android Studio (recent stable release) with Android SDK 36
- JDK 11 or later
- A Firebase project with **Authentication** (Google provider) and **Cloud Firestore** enabled
- Node.js, only if you want to run the Firestore rules tests

### 1. Clone the repository

```bash
git clone https://github.com/areenphadtare/PG_booking.git
cd PG_booking
```

### 2. Connect your Firebase project

1. In the Firebase console, add an Android app with the package name `com.aistudio.pgbooking.vktmrx`, or change `applicationId` in `app/build.gradle.kts` to your own.
2. Download `google-services.json` and place it in the `app/` directory.
3. Add your SHA-1 and SHA-256 signing fingerprints to the Firebase Android app so Google sign-in works.
4. Create a Firestore database and set its ID in `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id`). Use the same ID in `firebase.json`.
5. Deploy the security rules:

   ```bash
   firebase deploy --only firestore:rules
   ```

### 3. Configure environment values

The build reads optional secrets from a `.env` file through the Secrets Gradle Plugin. Defaults come from `.env.example`.

```bash
cp .env.example .env
```

`GEMINI_API_KEY` is commented out in the example file. Uncomment it and add a key only if you use Gemini features.

### 4. Build and run

Open the project in Android Studio and run the `app` configuration on an emulator or device. From the command line:

```bash
./gradlew assembleDebug
./gradlew installDebug
```

### 5. Run the tests

```bash
./gradlew test                    # Unit and Robolectric tests
./gradlew connectedAndroidTest    # Instrumented tests (device or emulator required)
```

## Firestore Security Rules and Tests

`firestore.rules` is default-deny and applies:

- Role-based access for tenants, owners and admins
- Field-level validation on every entity (types, ranges, allowed keys)
- Restricted state transitions, so an owner can approve or reject only pending bookings and a tenant can only pay or cancel their own booking
- Protection for terminal booking states and for admin-only fields

To run the rules tests against the Firestore emulator:

```bash
npm install --save-dev @firebase/rules-unit-testing firebase-tools
npx firebase emulators:exec --only firestore "node --test firestore.test.js"
```

The emulator is configured on `127.0.0.1:8085` in `firebase.json`.

## Configuration

| Setting | Where | Notes |
| --- | --- | --- |
| Firebase config | `app/google-services.json` | Not committed; add your own |
| Firestore database ID | `app/src/main/res/values/firebase_applet_config.xml` | Must match `firebase.json` |
| Optional API keys | `.env` | Loaded by the Secrets Gradle Plugin |
| Release signing | `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` env vars | Needed only for release builds |
| Commission and hold time | Admin console | Defaults: 10% and 15 minutes |
| Admin accounts | `admins/{uid}` documents in Firestore | Admin access is also granted by a verified email check in `firestore.rules`; replace it with your own admin account before deploying |

## Known Limitations

- **Payments are simulated.** The checkout sheet is labelled "Test Mode Checkout". Payment records use Razorpay-style fields, but no live payment gateway is connected, so real payments should be verified server-side before production use.
- Property images use bundled preset drawables rather than user uploads.
- Several dependencies (Room, Retrofit, CameraX, location) are declared in the version catalog but not enabled in the app module.

## Contributing

1. Fork the repository and create a feature branch.
2. Make your changes and run the tests.
3. Open a pull request describing what changed and why.

## License

No license file is included yet. Add one (for example MIT) before sharing or accepting contributions.
