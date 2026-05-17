# WeatherSnap

A polished Android app for creating live weather reports with camera evidence. Search weather by city, capture photos using a custom CameraX screen, compress images, add notes, and save reports locally.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM |
| DI | Hilt |
| Navigation | Navigation Compose |
| Network | Retrofit + Gson + OkHttp Logging |
| Database | Room |
| Camera | CameraX |
| State | StateFlow + Coroutines |
| Image Loading | Coil |

## Setup & Run

1. **Clone the repository**
   ```bash
   git clone <repo-url>
   cd WeatherSnap
   ```

2. **Open in Android Studio** (Hedgehog 2023.1.1 or newer recommended)

3. **Sync Gradle** — Android Studio will download all dependencies automatically

4. **Run on device/emulator**
   - Min SDK: 24 (Android 7.0)
   - Target SDK: 34
   - Camera permission required for photo capture

5. **No API key needed** — Uses [Open-Meteo](https://open-meteo.com/) free API

## App Flow

1. **Weather Screen** → Search city → View live weather
2. **Create Report** → Review weather snapshot → Capture photo → Add notes
3. **Custom Camera** → CameraX live preview → Capture & compress
4. **Saved Reports** → Browse all saved reports with images, sizes, and timestamps

## Architecture

```
com.weathersnap/
├── data/
│   ├── remote/          # Retrofit API services & DTOs
│   ├── local/           # Room database, DAOs, entities
│   └── repository/      # Repository implementations
├── domain/
│   ├── model/           # Domain models
│   └── repository/      # Repository interfaces
├── di/                  # Hilt dependency injection modules
├── ui/
│   ├── theme/           # Material 3 color, typography, theme
│   ├── navigation/      # NavGraph and screen routes
│   ├── weather/         # Weather search screen + ViewModel
│   ├── createreport/    # Report creation screen + ViewModel
│   ├── camera/          # Custom CameraX screen
│   ├── savedreports/    # Saved reports list screen + ViewModel
│   └── components/      # Shared UI components
└── util/                # Image compressor, weather code mapper
```

## Developer Judgment Challenge: Draft Recovery

### Problem
If a user selects weather, opens the create report screen, captures a photo, enters notes, and then **rotates the device** or **backgrounds and reopens the app** before saving, the in-progress report must still be recoverable without creating duplicate saved reports.

### Approach
I use **`SavedStateHandle`** in `CreateReportViewModel` to persist all in-progress report data across configuration changes and process death:

- **Weather snapshot**: The exact weather data selected at report creation time is serialized as JSON and stored in `SavedStateHandle`. It is never re-fetched — the original snapshot is always preserved.
- **Image paths**: Both original and compressed image file paths are persisted.
- **Notes**: User-entered text is persisted on every keystroke.
- **Compression metadata**: Original and compressed file sizes are persisted.

On successful save:
- The draft keys are cleared from `SavedStateHandle`
- The original (uncompressed) temp image file is deleted
- Navigation proceeds to saved reports

On discard (back navigation without saving):
- Both temp image files (original + compressed) are cleaned up
- Draft state is cleared

### Tradeoffs
- **SavedStateHandle vs Room draft table**: SavedStateHandle is simpler and sufficient since the draft only needs to survive the current navigation session. A Room-based draft would survive app force-kills but adds complexity (draft cleanup, migration, etc.) for a rare edge case.
- **No duplicate risk**: Since drafts live in the ViewModel's SavedStateHandle (scoped to the nav back stack entry), there is no possibility of creating duplicate reports — saving always creates exactly one report and clears the draft.
- **Temp file cleanup**: Files are cleaned up both on save (original removed) and discard (both removed), preventing indefinite leaks.

## API Details

- **Geocoding**: `https://geocoding-api.open-meteo.com/v1/search`
- **Weather**: `https://api.open-meteo.com/v1/forecast`
- City suggestions are cached in-memory to avoid repeated API calls for the same query
- Network logging is enabled via OkHttp interceptor for debugging

## Key Features

- Debounced city search with animated suggestion dropdown
- In-memory caching of city suggestions
- WMO weather code to human-readable condition mapping
- Custom CameraX camera (no device camera intent)
- Image compression with original/compressed size display
- Room database for persistent report storage
- Animated transitions between all screens
- Loading, error, empty, and success state handling
- Edge-to-edge display with proper insets
- Draft recovery across rotation and process death
