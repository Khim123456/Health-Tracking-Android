# Sức Khỏe AI — Health Tracking Android App

An Android application built with Kotlin for tracking daily steps, GPS outdoor workouts, nutrition, and health trends, backed by Room local storage and Gemini / Open-Meteo API integrations.

## Tech Stack

- **Language & Core:** Kotlin, Coroutines (`Dispatchers.IO` / `Main`), Java 17
- **UI & Navigation:** XML Layouts, ViewBinding, Material Components, Jetpack Navigation Component, `MPAndroidChart`
- **Local Storage:** Room Database (`v10`, 13 entities/DAOs with migrations), `SharedPreferences`
- **Background & Maps:** Foreground Service (`location`), `WorkManager`, Google Play Services Location, `OSMDroid`
- **Auth & APIs:** Firebase Authentication, Google Generative AI SDK (Gemini API), Open-Meteo REST API (`HttpURLConnection` + `org.json`)
- **SDK:** Min SDK 24 (Android 7.0) / Target SDK 34 (Android 14)

## Features

- **Authentication & Health Profile:** Email/password sign-in via Firebase Auth; calculates BMI, BMR, and daily calorie targets from user body metrics.
- **Step Counter & GPS Workouts:** Tracks daily steps and records outdoor running, walking, and cycling routes in the background using a Foreground Service and OSMDroid maps.
- **Nutrition & Hydration Tracking:** Logs daily meals and water intake with 7-day nutrition and weight charts.
- **Background Reminders & Trend Checks:** Uses `WorkManager` periodic workers for hydration reminders, exercise prompts, and health trend alerts.
- **AI Assistant & Weather Suggestions:** Integrates the Gemini API for health Q&A, weekly meal/workout plans, and progress analysis, plus Open-Meteo weather data for outdoor workout suggestions.

## Project Structure

    app/src/main/java/
    ├── com/example/appsk/
    │   ├── bando/          # OSMDroid map setup
    │   ├── buocchan/       # Step sensor & periodic step sampling worker
    │   ├── canhbao/        # Health trend analyzer & alert rules
    │   ├── nhacnho/        # WorkManager workers (water, workout, trend checks)
    │   ├── taikhoan/       # Current user session helper
    │   ├── thoitiet/       # Open-Meteo HTTP client & weather models
    │   ├── thucdon/        # Meal plan & food catalog logic
    │   ├── DangNhapActivity.kt / DangKyActivity.kt
    │   ├── MainActivity.kt
    │   ├── ChayBoActivity.kt
    │   └── TheoDoiChayBoService.kt
    ├── data/
    │   └── csdl/           # Room AppDatabase (13 Entities & DAOs + Migrations)
    └── ui/                 # Fragments & Activities (Home, Activity, Nutrition, Stats, Profile, AI)

## Implementation Notes

- **Per-User Local Database:** `AppDatabase` isolates Room database files per authenticated user ID so switching accounts on the same device keeps workout and nutrition history separate.
- **Background GPS Recording:** `TheoDoiChayBoService` runs as a location Foreground Service to keep recording route coordinates (`DiemTuyenDuong`) when the screen is off or the app is in the background.
- **Lightweight Weather Client:** `OpenMeteoClient` fetches current conditions and daily forecasts asynchronously via `HttpURLConnection` on `Dispatchers.IO`.

## Setup & Run

1. Clone the repository:

    git clone https://github.com/Khim123456/Health-Tracking-Android.git

2. Configure Firebase: Create a Firebase project with **Email/Password Authentication** enabled, download `google-services.json`, and place it in `app/`.
3. Add Gemini API Key: Open or create `local.properties` in the root directory and add:

    GEMINI_API_KEY=your_gemini_api_key_here

4. Open the project in Android Studio (JDK 17), sync Gradle, and run on an emulator or physical device (Android 7.0+).
