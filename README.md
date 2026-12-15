# Afya Bora Patient Register (`ClinicPatientRegistration`)

An Android clinic intake and ward-tracking application (`com.afyabora.register`) built in Java and backed by **Cloud Firestore** for real-time patient CRUD operations.

---

## What It Does

All registration, lookup, and ward-management actions happen on a single screen ([`MainActivity`](app/src/main/java/com/afyabora/register/MainActivity.java)) connected to the Firestore `patients` collection:

- **Register Patient (`Create`)**: Verifies that `patients/{patientId}` does not already exist (preventing accidental overwrites of duplicate IDs) before saving a new [`Patient`](app/src/main/java/com/afyabora/register/Patient.java) document.
- **Lookup by ID (`Search`)**: Fetches `patients/{patientId}` and populates the form fields for viewing or editing.
- **Live Patient List**: Attaches a Firestore `SnapshotListener` in `onStart()` (and detaches it in `onStop()`) to stream changes in real time into a `RecyclerView` via [`PatientAdapter`](app/src/main/java/com/afyabora/register/PatientAdapter.java). Tapping any patient card loads its record back into the form.
- **Update Record (`Update`)**: Performs a targeted field update (`phone`, `ward`, and `admitted`) on `patients/{patientId}`.
- **Delete Record (`Delete`)**: Prompts an `AlertDialog` confirmation before removing `patients/{patientId}` from Firestore.
- **Clear Form (`Clear`)**: Resets all inputs, selections, and validation error states.

---

## Validation Rules

Before writing to Firestore, [`MainActivity`](app/src/main/java/com/afyabora/register/MainActivity.java) enforces:

| Field | Rule |
| :--- | :--- |
| **Patient ID** | Must match `^P\d{4}$` (e.g., `P0001`), max 5 characters, auto-capitalized |
| **Full Name** | Required, at least 3 characters |
| **Gender** | `Female` or `Male` (`RadioGroup` selection required) |
| **Age** | Integer between `0` and `120` |
| **Phone** | 10 digits matching `^(07\|01)\d{8}$` |
| **Ward** | Selected from `Outpatient`, `Maternity`, `Paediatrics`, or `Surgical` ([`arrays.xml`](app/src/main/res/values/arrays.xml)) |
| **Admitted** | Boolean toggle via `SwitchMaterial` (`Currently Admitted`) |

---

## Firestore Data Model

- **Collection**: `patients`
- **Document ID**: `patientId` (e.g., `P0001`)

```json
{
  "patientId": "P0001",
  "fullName": "Jane Doe",
  "gender": "Female",
  "age": 28,
  "phone": "0712345678",
  "ward": "Maternity",
  "admitted": true
}
```

Mapped directly to [`Patient.java`](app/src/main/java/com/afyabora/register/Patient.java), which includes the required public no-argument constructor for Firestore deserialization.

---

## Tech Stack & Configuration

- **Language**: Java (Java 11 source & target compatibility)
- **Android Gradle Plugin**: `9.5.3` (managed in [`gradle/libs.versions.toml`](gradle/libs.versions.toml))
- **SDK Levels**: `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`
- **UI & AndroidX**:
  - `androidx.appcompat:appcompat:1.8.0`
  - `com.google.android.material:material:1.14.0` (`MaterialCardView`, `SwitchMaterial`)
  - `androidx.constraintlayout:constraintlayout:2.2.2`
  - `androidx.recyclerview:recyclerview:1.4.0`
  - ViewBinding enabled (`buildFeatures.viewBinding = true`)
- **Firebase**:
  - `com.google.gms.google-services` (`4.6.0`)
  - `com.google.firebase:firebase-bom:35.3.0`
  - `firebase-firestore` and `firebase-analytics`

---

## Project Structure

```text
app/
├── google-services.json                          # Firebase config for project "clinicpatientregistration"
├── build.gradle.kts                              # App module config & dependencies
└── src/main/
    ├── AndroidManifest.xml                       # MainActivity launcher & adjustResize keyboard mode
    ├── java/com/afyabora/register/
    │   ├── MainActivity.java                     # Form validation & Firestore CRUD + realtime listener
    │   ├── Patient.java                          # Firestore POJO model
    │   └── PatientAdapter.java                   # RecyclerView adapter & click-to-populate callback
    └── res/
        ├── layout/
        │   ├── activity_main.xml                 # Scrollable intake form & live patient RecyclerView
        │   └── item_patient.xml                  # MaterialCardView row layout
        └── values/
            └── arrays.xml                        # ward_options string-array
```

---

## Getting Started

### Prerequisites

1. **Android Studio** with Android SDK Platform 37 installed.
2. **Firebase Project**:
   - [`app/google-services.json`](app/google-services.json) is configured for application ID `com.afyabora.register` under Firebase project `clinicpatientregistration`.
   - Ensure the **(default)** Cloud Firestore database is provisioned in the Firebase Console and that your Firestore Security Rules permit the client's reads/writes to `patients` (note: the app does not currently implement Firebase Authentication).

### Build & Run

```bash
# Build the debug APK
./gradlew :app:assembleDebug
```

Or open the root folder in Android Studio, wait for Gradle sync to finish, and run the `app` configuration on an emulator or physical device (API 24+).
