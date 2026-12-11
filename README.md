# NUST Health

**A step-tracking and activity-competition app for the NUST community.**

NUST Health turns everyday walking into a shared campus activity. It reads step-count data through Android Health Connect, keeps a personal activity record, and lets students compare progress through leaderboards, weekly leagues, challenges, and achievements.

> **Project status:** Beta — `0.1.0-beta`  
> **Android application ID:** `pk.edu.nust.nusthealth`

---

## Contents

- [Overview](#overview)
- [Features](#features)
- [Technology stack](#technology-stack)
- [How it works](#how-it-works)
- [Project structure](#project-structure)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Firebase configuration](#firebase-configuration)
- [Health Connect and permissions](#health-connect-and-permissions)
- [Building the app](#building-the-app)
- [Privacy and data handling](#privacy-and-data-handling)
- [Known limitations](#known-limitations)
- [Contributing](#contributing)

---

## Overview

NUST Health is an Android application built for students who want to track their daily activity and make walking more engaging through friendly competition. The app uses **Health Connect** as its source of step-count data and **Firebase** for authentication and cloud-backed student features.

It combines personal activity tracking with a campus-oriented social layer: students can view leaderboards, connect with friends, take part in challenges, follow weekly league results, and work towards achievements.

The project is built with Kotlin and Jetpack Compose, with a repository-based data layer and ViewModels for screen state and application logic.

## Features

### Activity tracking

- Read daily step totals from Android Health Connect.
- Browse historical step data.
- View activity trends using charts and a calendar-style heatmap.
- Set and update a personal daily step goal.
- View derived activity statistics, including estimated distance and calories.
- Track daily activity streaks.

### Campus competition

- View step leaderboards, including daily and weekly standings.
- Connect with other students using friend codes.
- View friends' activity statistics and student profiles.
- Participate in individual and department-level challenges.
- Compete in weekly leagues and view completed league results.
- Earn achievements for league placements, wins, and consecutive finishes.
- View a weekly activity report.

### Account and profile

- Sign in with Google through Android Credential Manager and Firebase Authentication.
- Create and edit a student profile.
- Maintain profile information used by the campus features.
- View other students' public profiles.

### Background synchronization

- Optionally grant Health Connect background-read permission.
- Schedule periodic step synchronization using WorkManager.
- Sync recent daily totals to Firestore so leaderboard data can remain current without opening the app.
- Trigger a manual sync from the app.
- Use Firestore's offline capabilities to make saved data available when connectivity is interrupted.

### Notifications

- Receive motivational notifications and reminders related to daily activity goals.
- Notification permission is requested on Android versions that require it.

---

## Technology stack

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3 |
| Navigation | Navigation Compose |
| Architecture | Repository-based data layer, ViewModels |
| Step data | Android Health Connect |
| Authentication | Firebase Authentication, Google sign-in |
| Cloud database | Cloud Firestore |
| Background work | AndroidX WorkManager |
| Asynchronous operations | Kotlin Coroutines |
| Build system | Gradle Kotlin DSL |
| Android build tools | Android Gradle Plugin |

### Main libraries

The project currently includes, among others:

- AndroidX Core KTX
- AndroidX Activity Compose
- Jetpack Compose UI and Material 3
- Navigation Compose `2.9.7`
- Firebase BoM `34.12.0`
- Firebase Authentication
- Firebase Firestore
- AndroidX Credentials `1.3.0`
- Google Identity Services `1.1.1`
- Health Connect Client `1.1.0`
- WorkManager `2.10.0`

See `app/build.gradle.kts` and `gradle/libs.versions.toml` for the complete dependency configuration.

---

## How it works

At a high level, the application follows this data flow:

1. A student signs in using Google.
2. Firebase Authentication establishes the student's account.
3. The student completes their profile if one does not already exist.
4. The app checks Health Connect availability and requests permission to read step records.
5. `HealthConnectRepository` reads and aggregates step counts for the selected date.
6. The app presents personal activity and retrieves cloud-backed competition data through its repositories.
7. When background access is enabled, WorkManager schedules synchronization. The sync process reads recent daily totals and writes them to Firestore.
8. Leaderboards, challenges, friend statistics, and league results use the relevant Firestore data.

The background sync repository writes recent daily records in a batch and waits for the server to confirm the write. This helps avoid a background worker finishing before queued Firestore writes have actually reached the server.

### Main Firestore data areas

The source code references collections including:

- `users` — private user-specific information, including friend relationships.
- `profiles` — profile information used by student-facing features and friend-code lookup.
- `daily_steps` — daily step totals associated with a student and date.
- `challenges` — individual and department challenge definitions.
- `weekly_results` — finalized weekly league standings.

The exact fields and access rules should be taken from the application's repository implementations and the Firebase project's Firestore Security Rules.

---

## Project structure

The Android application is located in the `app/` module.

```text
saabk-nust-health/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/pk/edu/nust/nusthealth/
│   │   │   │   ├── data/
│   │   │   │   │   ├── health/       # Health Connect integration
│   │   │   │   │   └── remote/       # Firebase and remote repositories
│   │   │   │   ├── model/            # Application data models
│   │   │   │   ├── ui/
│   │   │   │   │   ├── components/   # Reusable Compose components
│   │   │   │   │   ├── screens/      # Application screens
│   │   │   │   │   └── theme/        # Compose theme and typography
│   │   │   │   ├── util/             # Calculators and utility classes
│   │   │   │   ├── viewmodel/        # Screen state and logic
│   │   │   │   ├── work/             # Background workers and schedulers
│   │   │   │   └── MainActivity.kt
│   │   │   └── res/                  # Android resources
│   │   ├── test/                     # Local unit tests
│   │   └── androidTest/              # Instrumented tests
│   └── build.gradle.kts
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

---

## Requirements

To build and run the project, you will need:

- Android Studio with a compatible Android SDK.
- JDK 11 or a compatible JDK supported by the configured Android Gradle Plugin and Gradle versions.
- Android SDK Platform 36 (the project's compile SDK).
- An Android device or emulator running **Android 9 (API 28) or newer**.
- A configured Firebase project.
- Health Connect support on the device for step tracking.

The project currently declares:

- `minSdk = 28`
- `compileSdk = 36`
- `targetSdk = 36`
- `versionName = 0.1.0-beta`
- Gradle wrapper: `8.13`
- Android Gradle Plugin: `8.13.2`
- Kotlin: `2.0.21`

A device must also have a compatible Health Connect provider installed and available. Health Connect availability varies by Android version and device.

---

## Getting started

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/saabk-nust-health.git
cd saabk-nust-health
```

Replace `YOUR_USERNAME` with the GitHub account or organization hosting the repository.

### 2. Open the project

Open the cloned directory in Android Studio and allow Gradle to sync. Android Studio may prompt you to install the required Android SDK components.

### 3. Configure Firebase

Create or select a Firebase project and register an Android app with this package name:

```text
pk.edu.nust.nusthealth
```

Download the Firebase configuration file and place it at:

```text
app/google-services.json
```

Complete the remaining Firebase setup described below before running the app.

### 4. Run the application

Connect a compatible Android device or start an emulator, then select the `app` run configuration in Android Studio.

On first launch, the app will guide the student through sign-in, profile setup, and the required Health Connect permission flow.

---

## Firebase configuration

This project uses Firebase Authentication and Cloud Firestore.

For a working development environment:

1. Create a Firebase project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android application using `pk.edu.nust.nusthealth`.
3. Add the SHA-1 fingerprint(s) for your development signing configuration in Firebase. Add the appropriate release fingerprint when configuring a release build.
4. Download `google-services.json` and put it inside the `app/` directory.
5. Enable **Google** as a sign-in provider in Firebase Authentication.
6. Create a Cloud Firestore database.
7. Configure Firestore Security Rules for the application's data model before allowing real users to access the database.

Google sign-in also depends on the correct OAuth configuration and the Web client ID associated with the Firebase project.

**Important:** `google-services.json` contains project configuration and identifiers. Do not commit private service-account credentials, Admin SDK keys, private signing keys, or other secrets. Never use open Firestore rules as a production security configuration. Review the rules against every repository operation before deploying.

This repository does not include another developer's Firebase project or its backend configuration. You must use a Firebase project that you own or are authorized to access.

---

## Health Connect and permissions

NUST Health reads step-count records through Android Health Connect. It does not directly implement its own step sensor pipeline.

The manifest declares these permissions:

| Permission | Purpose |
|---|---|
| `android.permission.health.READ_STEPS` | Read step records |
| `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` | Allow optional background step reads |
| `android.permission.POST_NOTIFICATIONS` | Display notifications on supported Android versions |
| `android.permission.ACCESS_NETWORK_STATE` | Check network connectivity |

The app requires step-reading permission for its core tracking functionality. Background health-data access is optional and is used by the automatic synchronization feature.

To enable automatic synchronization, grant the background-read permission through the app's profile/settings interface where available. You can also use the app's manual **Sync now** action.

Android may restrict background execution on some devices. Battery optimization settings can affect how reliably scheduled work runs.

---

## Building the app

### Build a debug APK

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

On macOS or Linux:

```bash
./gradlew assembleDebug
```

The APK is normally generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Build a release APK

On Windows:

```powershell
.\gradlew.bat assembleRelease
```

On macOS or Linux:

```bash
./gradlew assembleRelease
```

The release APK is normally generated at:

```text
app/build/outputs/apk/release/app-release.apk
```

A release build still needs appropriate signing and deployment configuration before distribution. Configure signing credentials securely; do not commit keystores or passwords to Git.

### Run tests

```bash
./gradlew test
```

For Windows:

```powershell
.\gradlew.bat test
```

Instrumented tests can be run from Android Studio or with the appropriate connected-device Gradle task.

---

## Privacy and data handling

Health and activity information should be treated as personal data.

- Step counts are read through Health Connect after the student grants permission.
- Firebase Authentication is used to identify signed-in users.
- Daily step totals and profile-related information are stored in Firestore for the app's social and competition features.
- The app's Health Connect rationale states that step data is used to display activity in the app and is not shared with third parties.

Before distributing the app publicly, maintain an accurate privacy policy and verify that Firebase Security Rules, data retention, account deletion, and any applicable platform or legal requirements are properly addressed. Do not assume that a client-side permission prompt alone covers every privacy obligation.

---

## Known limitations

- The project is currently marked as a beta release (`0.1.0-beta`).
- Step tracking depends on Health Connect being available and containing step data from a compatible source.
- Leaderboards and other shared competition features depend on successful synchronization with Firestore.
- Background synchronization is subject to Android scheduling, permission, connectivity, and device battery-management behavior.
- Distance and calorie values are estimates derived from activity data and profile information; they are not medical measurements.
- A separately configured Firebase project and appropriate Firestore Security Rules are required. The repository alone is not a complete hosted backend.

---

## Contributing

Contributions, bug reports, and suggestions are welcome.

1. Fork the repository.
2. Create a branch for your change.
3. Keep changes focused and consistent with the existing Kotlin and Compose structure.
4. Test the application on a device or emulator where possible.
5. Open a pull request describing the change and how it was tested.

For bugs involving step counts or synchronization, include the Android version, device model, Health Connect availability, permission state, and relevant logs. Do not include personal health data, account credentials, or private Firebase configuration in issue reports.

---

## License

No license has been specified for this repository yet. Unless a license is added, the default copyright rules apply; do not assume that the code is available for unrestricted reuse.
