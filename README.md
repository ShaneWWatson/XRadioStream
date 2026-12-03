# XRadioStream

XRadioStream is a lightweight Android application designed for high-quality audio streaming from
custom radio servers. Built with modern Android technologies, it provides a seamless background
listening experience and is fully optimized for the latest Android 17 (API 37) features.

## Features

- **High-Quality Streaming**: Uses Jetpack Media3 and ExoPlayer for robust audio playback.
- **Background Playback**: Continuous streaming even when the app is in the background or the screen is off, managed via a Foreground Service.
- **Media Controls**: Integrated with the Android System Media Controls and Lock Screen for easy
  access to playback functionality.
- **Custom Configuration**: Easily configure your radio server details (Host, Port, Mount Point, and
  Protocol).
- **Metadata Support**: Displays real-time Artist and Song information (ICY metadata) from the
  stream.
- **Modern Security**: Uses Jetpack DataStore for robust configuration storage and enforces host
  validation.
- **Android 17 Optimized**: Fully compliant with API 37 security standards, including Localhost and
  Local Network protections.
- **Modern UI**: Built entirely with Jetpack Compose and Material 3 for a sleek, responsive user interface.

## Architecture & Technologies

- **Language**: 100% Kotlin (Version 2.5.0)
- **Target SDK**: Android 17 (API 37)
- **UI Framework**: Jetpack Compose (Material 3)
- **Media Engine**: [Jetpack Media3](https://developer.android.com/guide/topics/media/media3) (ExoPlayer & MediaSession)
- **Navigation**: Navigation3 for Compose
- **Storage**: [Jetpack DataStore](https://developer.android.com/topic/libraries/architecture/datastore) (Preferences)
- **Service**: `MediaSessionService` for managing background audio sessions.

## Getting Started

### Prerequisites

- Android Studio (Latest Preview or Stable)
- Android SDK 24+ (Min SDK)
- Target SDK 37 (Android 17)

### Setup

1. **Clone the repository**:
   ```bash
   git clone https://github.com/ShaneWWatson/XRadioStream.git
   ```
2. **Open in Android Studio**:
   Import the project and wait for Gradle sync to complete.
3. **Configure the Stream**:
   Upon first launch, the app will prompt you for your radio server's configuration:
    - **Host**: The IP or domain of your stream server (validated for security).
   - **Port**: The port number (e.g., 8000).
    - **Mount Point**: The specific path for your stream (e.g., /stream).
    - **Protocol**: Choose between HTTP or HTTPS (with security warnings for insecure connections).
4. **Play**: Once configured, tap the Play button on the main screen to start the live stream.

## Development

### Code style

Kotlin code follows the [Android Kotlin style guide](https://developer.android.com/kotlin/style-guide),
checked by [ktlint](https://pinterest.github.io/ktlint/) through
[Spotless](https://github.com/diffplug/spotless). Editor settings live in `.editorconfig`, which
Android Studio picks up automatically.

```bash
./gradlew spotlessApply   # fix formatting
./gradlew spotlessCheck   # check formatting without changing files
```

### Lint, build and test

```bash
./gradlew lintDebug          # Android Lint (report: app/build/reports/lint-results-debug.html)
./gradlew assembleDebug      # build the debug APK
./gradlew testDebugUnitTest  # run unit tests
```

### Continuous integration

Every pull request and every push to `main` runs the [CI workflow](.github/workflows/ci.yml): formatting
check, Android Lint, debug build and unit tests. [Dependabot](.github/dependabot.yml) opens weekly pull
requests for outdated Gradle dependencies and GitHub Actions.

## Permissions

The app requires the following permissions to function correctly:
- `INTERNET`: To stream audio from remote servers.
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PLAYBACK`: To keep the audio playing in the background.
- `POST_NOTIFICATIONS`: To show playback controls in the notification drawer (Android 13+).
- `USE_LOOPBACK_INTERFACE`: Required for connecting to local services on `127.0.0.1` (Android 17+).
- `ACCESS_LOCAL_NETWORK`: Required for connecting to servers on your Local Area Network (Android
  17+).

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
