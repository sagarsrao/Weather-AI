# Weather AI 🌦️

A modern, high-performance Android application designed to showcase real-time weather forecasts and historical climate insights across all Indian States and Union Territories. Built using **Jetpack Compose**, **Kotlin Coroutines/Flows**, and **Retrofit**, the app retrieves high-accuracy, real-time meteorological data from the **Open-Meteo API**.

---

## 🚀 Key Features

- **State-Wise Weather Dashboard**: An interactive, visually rich grid displaying card views of Indian States and Union Territories with curated imagery.
- **Real-Time Weather Metrics**: Accurate current temperature, relative humidity, wind speeds, and descriptive weather conditions (e.g., Clear sky, Drizzle, Snowy).
- **24-Hour Hourly Forecast**: A horizontal scroll view detailing temperature variations and expected conditions hour-by-hour.
- **7-Day Daily Forecast**: Extended daily maximum/minimum temperature ranges and weather summaries.
- **In-App Voice Assistant**: A friendly, ChatGPT-style guide for all 31 states and union territories. Ask about weather, forecasts, state facts, food, festivals, packing advice, comparisons, or holiday ideas, with spoken replies, matching navigation, follow-up questions, and a typed fallback.
- **Android AppFunctions**: Exposes weather queries to on-device agents and assistants through the platform AppFunctions API.
- **Automated CI/CD & Code Quality**: Multi-layered quality gates featuring SonarCloud, KtLint, Detekt, JaCoCo coverage validation, Docker CI, and GitHub release automation.
- **Clean Architecture & MVVM**: Built with strict separation of concerns utilizing the Model-View-ViewModel design pattern.

---

## 🛠️ Tech Stack & Libraries

- **Language**: 100% [Kotlin](https://kotlinlang.org/)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Material Design 3)
- **Asynchronous Programming**: Kotlin Coroutines & `StateFlow`
- **Networking**: [Retrofit 2](https://square.github.io/retrofit/) for REST API consumption
- **JSON Serialization**: [Moshi](https://github.com/square/moshi) with Kotlin codegen adapters
- **Image Loading**: [Coil](https://coil-kt.github.io/coil/) for modern, asynchronous image rendering
- **Navigation**: Jetpack Compose Navigation Graph
- **Agent Integration**: [Android AppFunctions](https://developer.android.com/ai/appfunctions) (AppFunctions + KSP compiler)
- **Voice**: Android `SpeechRecognizer` and `TextToSpeech` (`en-IN`)
- **Code Quality & Analysis**:
  - [SonarCloud](https://sonarcloud.io/) for cloud-based static analysis and maintainability metrics
  - [KtLint](https://pinterest.github.io/ktlint/) for Kotlin code formatting rules
  - [Detekt](https://detekt.dev/) for static code analysis and code smell detection
  - [JaCoCo](https://www.eclemma.org/jacoco/) for code coverage verification (quality gate: 80% instruction / 50% branch minimums)

---

## 📂 Project Structure

```directory
app/src/main/java/com/example/myapplication/
│
├── api/             # Network API Interfaces (OpenWeatherApiService.kt)
├── appfunctions/    # AppFunctions service, shared query layer, state/city resolver
├── data/            # Data Layer Repositories (WeatherRepository.kt)
├── di/              # Dependency Injection / Service Locator (NetworkModule.kt)
├── model/           # Data Transfer Objects (DTOs) & Data Models (Weather.kt)
├── voice/           # Voice intent parser, conversation context, reply composer, TTS/ASR ViewModel
└── ui/              # Presentation Layer
    ├── theme/       # Design System Tokens (Colors, Typography, Themes)
    └── weather/     # UI Components & State Management (WeatherScreen, WeatherViewModel, VoiceSheet)
```

---

## ⚙️ CI/CD & Automation Pipelines

This repository incorporates automated GitHub Actions workflows to maintain high code quality and streamline delivery:

- **Android CI (`.github/workflows/android_ci.yml`)**:
  - Triggers on push and pull requests to `master`.
  - Runs Android Lint, Detekt code smells analysis, and Kotlin unit tests.
  - Spawns an Android Emulator (API 36) to execute instrumented tests and validate JaCoCo test coverage against quality gates (`verifyCoverage`).
  - Performs SonarCloud static analysis.
  - Generates and uploads debug APKs and test reports as build artifacts.

- **Android Release Automation (`.github/workflows/android_release.yml`)**:
  - Triggers on release tags (`v*`) or manual `workflow_dispatch`.
  - Runs full quality checks, compiles release-ready APKs, generates SHA-256 checksums, and automatically creates GitHub Releases.

- **Containerized Docker CI (`.github/workflows/docker_ci.yml` & `Dockerfile.ci`)**:
  - Provides a reproducible, isolated Linux container environment (`weather-ai-android-ci`) for running Gradle builds and static analysis checks.

- **AI Pull Request Review (`.github/workflows/pr-agent.yml`)**:
  - Integrates **CodiumAI PR-Agent** for automated PR descriptions, code reviews, and interactive slash commands.

---

## 🤖 AI Pull Request Review (PR-Agent Integration)

### Automatically Triggered Actions
- **PR Description**: Generates a clear summary, changelog, and labels for all new PRs.
- **PR Review**: Performs an automatic code analysis upon PR opening and suggests improvements.

### Interactive Slash Commands
You can interact with the PR-Agent by typing the following commands directly as **comments on any GitHub Pull Request page**:

| Slash Command | Description |
| :--- | :--- |
| `/review` | Re-runs the full AI code review and posts feedback. |
| `/describe` | Updates the PR title and description based on the code changes. |
| `/improve` | Recommends specific code quality and performance enhancements. |
| `/ask "question"` | Asks the AI a specific question about the PR's codebase. |

---

## 🛠️ Building & Running Locally

### Prerequisites
- Android Studio Ladybug (or newer)
- JDK 17
- Android SDK 37 (Min SDK: 24, Target SDK: 36)

### Gradle Commands
To build and test the application from the command line:

- **Build Debug APK**:
  ```bash
  ./gradlew assembleDebug
  ```
- **Run Unit Tests**:
  ```bash
  ./gradlew test
  ```
- **Run Android Lint**:
  ```bash
  ./gradlew lint
  ```
- **Run Detekt**:
  ```bash
  ./gradlew :app:detekt
  ```
- **Run KtLint Formatting Check**:
  ```bash
  ./gradlew ktlintCheck
  ```
- **Verify Coverage Quality Gate**:
  ```bash
  ./gradlew verifyCoverage
  ```
- **Run SonarCloud Analysis**:
  ```bash
  ./gradlew sonar -Dsonar.token=YOUR_SONAR_TOKEN
  ```

---

## 🤖 Android AppFunctions

The app registers five agent-callable functions through `BaseWeatherAppFunctions`:

| Function | Purpose |
| :--- | :--- |
| `listSupportedStates()` | Returns every supported Indian state and union territory. |
| `getCurrentWeather(state)` | Returns temperature, condition, humidity, wind, and observation time. |
| `getForecast(state, days?)` | Returns 1–7 daily forecasts; omitted `days` defaults to 7. |
| `compareWeather(firstState, secondState)` | Returns both current readings, the warmer state, and their temperature difference. |
| `getStateGuide(state)` | Returns capital, region, highlights, food, languages, festivals, best season, places, and a fun fact. |

State names accept canonical names, legacy names, and well-known cities (for example `Orissa`, `Kochi`, `Mumbai`) with small typo tolerance. The generated schema and metadata are packaged as `assets/weather_app_functions.xml` and `assets/app_functions_schema.xsd`.

### Testing on a device or emulator

AppFunctions requires Android 16 (API 36) or newer. The `cmd app_function` ADB commands are available on API 37 images; on API 36 the functions still work for system agents, but the shell command is not implemented.

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.myapplication/.MainActivity

# List functions (launch the app once after installing)
adb shell cmd app_function list-app-functions --package com.example.myapplication

# Execute a function
adb shell cmd app_function execute-app-function \
  --package com.example.myapplication \
  --function 'com.example.myapplication.appfunctions.BaseWeatherAppFunctions#getCurrentWeather' \
  --parameters '{"state":"Kerala"}' \
  --brief-yaml
```

To test with an assistant during development, use the open-source [AppFunctions Testing Agent](https://github.com/android/appfunctions). Gemini and other system assistants require registration through the Connected Apps Platform developer preview.

---

## 🎙️ In-App Voice Assistant

Tap the microphone button on either screen, or type into the sheet if the microphone is unavailable.

- Recognition uses `SpeechRecognizer`, preferring on-device recognition on Android 12+.
- Parsing is deterministic (regex + state/city aliases + small typo tolerance), so no LLM call is needed.
- Every state and union territory has an offline profile: capital, region, highlights, food, languages, festivals, best season, must-see places, and a fun fact.
- Follow-ups such as “what about tomorrow?”, “and in Mumbai?”, “tell me more”, or “what about its food?” reuse the last state and topic.
- Replies are spoken with `TextToSpeech` using English (India), falling back to `en-GB`/`en-US`.
- Commands: current weather, forecast (up to 7 days), comparisons, packing and umbrella advice, travel-season advice, destination recommendations by style and month, state guides, small talk, “repeat that”, “start over”, and “which states do you support?”.
- Voice answers that name a state navigate to that state’s detail screen, where the matching weather and travel-guide card are shown.
