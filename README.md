# XRadioStream

XRadioStream is a lightweight Android app for listening to a live audio stream from your own radio
server (for example Icecast or SHOUTcast). You point it at a host, port and mount point, tap Play,
and it keeps streaming in the background with lock screen and notification controls.

The app targets Android 17 (API 37) and is written in Kotlin with Jetpack Compose and Jetpack Media3.

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Configuration](#configuration)
- [Permissions](#permissions)
- [Project structure](#project-structure)
- [Architecture](#architecture)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Live streaming** with Jetpack Media3 ExoPlayer.
- **Background playback** through a `MediaSessionService` running as a media-playback foreground
  service, so audio keeps going with the screen off.
- **System media controls** on the lock screen and in the notification shade.
- **Configurable server**: host, port, mount point and protocol (HTTP or HTTPS), with input
  validation and a live preview of the final stream URL.
- **Now-playing metadata**: title and artist from the stream's ICY metadata, when the server
  sends it.
- **Persistent settings** stored with Jetpack DataStore (Preferences). Settings saved by older
  versions in EncryptedSharedPreferences are migrated automatically.
- **Local network support** for servers on `localhost` or your LAN, using the Android 17
  loopback and local-network permissions.
- **Material 3 UI** built with Jetpack Compose and Navigation 3, with an animated logo and
  equalizer while playing.

## Tech stack

Versions come from [`gradle/libs.versions.toml`](gradle/libs.versions.toml), which is the single
source of truth.

| Area | Library | Version |
| --- | --- | --- |
| Language | Kotlin | 2.4.21 |
| Build | Android Gradle Plugin | 9.5.3 |
| Build | Gradle wrapper | 9.9.4 |
| UI | Jetpack Compose BOM (Material 3) | 2026.12.00 |
| Navigation | Navigation 3 | 1.2.2 |
| Media | Media3 (ExoPlayer, Session) | 1.11.2 |
| Storage | DataStore Preferences | 1.3.0 |
| Security | AndroidX Security Crypto (legacy migration only) | 1.1.0 |
| Core / Activity | AndroidX Core / Activity Compose | 1.20.0 / 1.13.1 |
| Lifecycle | AndroidX Lifecycle | 2.11.1 |

| SDK setting | Value |
| --- | --- |
| `minSdk` | 24 (Android 7.0) |
| `targetSdk` | 37 (Android 17) |
| `compileSdk` | 37, minor API level 2 (needed by the Compose BOM) |
| Java / JVM toolchain | 17 |

## Requirements

- **Android Studio** with support for AGP 9.5.
- **Android SDK Platform 37.2** (API 37, minor level 2) installed through the SDK Manager.
  The Compose BOM needs it to compile.
- **JDK 17**. Gradle can download one automatically through the Foojay toolchain resolver
  configured in `settings.gradle.kts`.
- An Android 7.0+ device or emulator. Android 17 is needed to exercise the local-network
  permission flow.
- A reachable audio stream (Icecast, SHOUTcast, or any HTTP/HTTPS audio URL).

## Getting started

1. **Clone the repository.**

   ```bash
   git clone https://github.com/ShaneWWatson/XRadioStream.git
   cd XRadioStream
   ```

2. **Point Gradle at your Android SDK.** Android Studio creates `local.properties` for you. From
   the command line, create it yourself (it is git-ignored and must stay out of version control):

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

3. **Open the project** in Android Studio and let Gradle sync finish.

4. **Run it.** Pick the `app` run configuration and a device, then press Run. From the command
   line:

   ```bash
   ./gradlew assembleDebug        # build a debug APK
   ./gradlew installDebug         # build and install on a connected device
   ```

   On Windows use `gradlew.bat` instead of `./gradlew`.

### Release builds

`./gradlew assembleRelease` produces a minified, resource-shrunk APK (R8 is enabled for the
`release` build type). No signing config is checked in, so you need to add your own signing key
in Android Studio (**Build > Generate Signed App Bundle / APK**) or through a local Gradle
signing config that is not committed.

## Usage

1. Launch the app. On first run it shows the **Stream Setup** screen. Enter your server details
   (see [Configuration](#configuration)) and tap **Start Listening**.
2. Grant the notification permission (Android 13+) so playback controls can appear on the lock
   screen and in the notification shade.
3. On Android 17+, grant the local network permission if your server is on your LAN or on the
   device itself.
4. Tap the round **Play** button. Tap it again to pause. The status line shows the current
   state:

   | Status | Meaning |
   | --- | --- |
   | Disconnected | The app is not connected to the playback service (the Play button is disabled) |
   | Ready to Play | Connected, but the stream is not loaded yet |
   | Buffering stream… | Connecting to the server or refilling the buffer |
   | Playing Live | Audio is playing |
   | Paused | The stream is loaded but not playing |
   | Stream Ended | The server closed the stream |
   | Stream Error — Tap Play to Retry | Playback failed; tap Play to reconnect |

5. Leave the app or lock the screen. Playback continues, and you can pause or resume from the
   notification or lock screen. Swiping the app away from recents keeps the stream playing; if
   it was paused, the service stops.
6. To change servers, tap the **gear icon** (Change Server) at the top of the main screen. Saving
   stops the current stream and loads the new one.

## Configuration

The stream URL is built from four values you enter in the app:

| Field | Example | Rules |
| --- | --- | --- |
| Protocol | HTTPS | HTTPS (the default) or HTTP. A warning is shown while HTTP is selected. |
| Stream address | `radio.example.com`, `192.168.1.50` | A domain name with a letter TLD, a valid IPv4 address (`0..255`), or `localhost` (max 253 chars). |
| Port | `8000` | A number from 1 to 65535. Icecast's default is 8000. |
| Mount point / path | `stream` | Required and non-empty after stripping leading `/`. Valid RFC 3986 path/query characters only; no whitespace, control characters, `#`, `\`, or `..` segments. Defaults to `stream`. |

Those combine to a URL such as `https://radio.example.com:8000/stream`, which the setup screen
previews once every field is valid. The values are saved with DataStore in a file named
`stream_config`, so you only enter them once.

> [!NOTE]
> Host validation does not accept single-word LAN names (such as `myserver`) or IPv6 addresses.
> Use the server's IPv4 address or a dotted name such as `nas.local` instead.

### Cleartext (HTTP) traffic

[`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml) currently sets
`cleartextTrafficPermitted="true"` for **all** hosts, so plain-HTTP streams work anywhere. Many
home and hobby servers only speak HTTP, which is why this is on. If you only use HTTPS servers,
consider restricting cleartext to specific domains:

```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">192.168.1.50</domain>
    </domain-config>
</network-security-config>
```

### Backups

`android:allowBackup` is `false`, and both [`data_extraction_rules.xml`](app/src/main/res/xml/data_extraction_rules.xml)
and [`backup_rules.xml`](app/src/main/res/xml/backup_rules.xml) explicitly exclude all app data from
cloud backups and device-to-device transfers.

### Security

- **Exported `MediaSessionService` hardening:** `PlaybackService` restricts external controllers
  (controllers with a different UID than the app) from calling `setMediaItem` or modifying the
  playlist, preventing confused-deputy SSRF against LAN or loopback targets.
- **HTTP/HTTPS-only transport & redirect protection:** `ExoPlayer` uses `DefaultHttpDataSource`
  directly (blocking `file://` and `content://` schemes) with cross-protocol redirects disabled
  to prevent HTTPS-to-HTTP downgrade redirects.
- **Input validation:** `StreamConfigValidator` validates hostnames, strict IPv4 octets, port
  ranges, and mount paths (rejecting whitespace, control characters, and `..` traversal).
- **Legacy migration cleanup:** Legacy `EncryptedSharedPreferences` files are migrated once and
  deleted afterward; fresh installs do not create unused Keystore keys.
- **Transitive dependency pins:** `settings.gradle.kts` pins vulnerable transitive Netty
  (`4.1.142.Final`), Bouncy Castle (`1.87`), and Guava (`33.8.0`) versions across build and app
  configurations.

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
check, Android Lint (warnings as errors), debug and androidTest compilation, unit tests, and
release R8 build. The [CodeQL workflow](.github/workflows/codeql.yml) scans GitHub Actions and
Kotlin/Java code for security issues, and [Dependabot](.github/dependabot.yml) opens weekly pull
requests for outdated Gradle dependencies and GitHub Actions.

Kotlin is held below 2.4.30 because CodeQL cannot analyze newer versions yet. The hold is set in
`gradle/libs.versions.toml` and `.github/dependabot.yml`; lift both once CodeQL supports Kotlin 2.5.

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `INTERNET` | Stream audio from the server. |
| `FOREGROUND_SERVICE` | Keep the playback service alive in the background. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Declares the foreground service type (required on Android 14+). |
| `POST_NOTIFICATIONS` | Show the media notification (runtime permission on Android 13+). |
| `USE_LOOPBACK_INTERFACE` | Connect to a server on `127.0.0.1` / `localhost` (Android 17+). |
| `ACCESS_LOCAL_NETWORK` | Connect to a server on your LAN (runtime permission on Android 17+). |

## Project structure

```text
XRadioStream/
├── app/
│   ├── build.gradle.kts                 App module build script
│   ├── proguard-rules.pro               R8 rules for release builds
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          Permissions, activity and playback service
│       │   ├── java/com/xradiostream/app/
│       │   │   ├── MainActivity.kt          Entry point, permissions, service lifecycle
│       │   │   ├── MainViewModel.kt         Connects the UI to PlaybackService
│       │   │   ├── PlaybackService.kt       Media3 session service with ExoPlayer
│       │   │   ├── Navigation.kt            Navigation 3 graph (Setup and Main screens)
│       │   │   ├── NavigationKeys.kt        Navigation destinations
│       │   │   ├── data/
│       │   │   │   ├── StreamConfig.kt      StreamConfig model and DataStore persistence
│       │   │   │   └── StreamConfigValidator.kt  Host, port, and mount path validation
│       │   │   ├── theme/                   Material 3 colors, typography and theme
│       │   │   └── ui/
│       │   │       ├── main/
│       │   │       │   ├── MainScreen.kt    Playback screen
│       │   │       │   └── StreamStatus.kt     StreamStatus mapping
│       │   │       └── setup/SetupScreen.kt Server setup screen
│       │   └── res/
│       │       ├── values/strings.xml       UI and status strings
│       │       └── xml/                     Network security, backup and data rules
│       ├── test/                            Local JVM unit tests
│       └── androidTest/                     Instrumented Compose UI tests
├── gradle/
│   ├── libs.versions.toml               Version catalog (all dependency versions)
│   └── wrapper/                         Gradle wrapper
├── build.gradle.kts                     Root build script
├── settings.gradle.kts                  Repositories and module list
├── CONTRIBUTING.md
├── LICENSE
└── README.md
```

## Architecture

```text
 MainActivity ──▶ MainNavigation ──▶ SetupScreen / MainScreen
      │                 │
      │                 └── reads/writes ──▶ StreamConfigStore (DataStore)
      ▼                                             ▲
 MainViewModel ── MediaController ──▶ PlaybackService ┘ (reads saved URL on start)
                  (async connect)          │
                                           ▼
                                   ExoPlayer ──▶ HTTP/HTTPS stream
```

- **`PlaybackService`** owns the `ExoPlayer` and the `MediaSession`. Because it is a
  `MediaSessionService`, Media3 handles the foreground notification and system media controls.
- **`MainViewModel`** builds a `MediaController` for the service asynchronously and exposes it as
  Compose state. It is `null` until the connection completes, and it is released when the activity
  stops or the ViewModel is cleared.
- **`MainActivity`** hosts the Compose UI, asks for runtime permissions, connects to the service
  in `onStart` (only when a stream is configured) and releases the controller in `onStop`.
- **`MainNavigation`** waits for the saved settings to load, then opens `MainScreen` if a stream
  is configured or `SetupScreen` if not. After the first setup it triggers the service
  connection; after later edits it swaps the media item on the existing controller.
- **`StreamConfigStore`** reads and writes `StreamConfig` (protocol, host, port, mount path) in
  DataStore, and migrates settings from the legacy EncryptedSharedPreferences file once.

## Testing

Local JVM unit tests live under `app/src/test` (`StreamConfigTest`, `PlaybackUiStateTest`) and
instrumented Compose UI tests live under `app/src/androidTest` (`MainScreenTest`).

```bash
./gradlew testDebugUnitTest      # local unit tests (app/src/test)
./gradlew connectedAndroidTest   # instrumented tests on a device (app/src/androidTest)
./gradlew lintDebug              # Android Lint
./gradlew spotlessCheck          # formatting and style check
```

## Troubleshooting

- **`SDK location not found`.** Create `local.properties` with `sdk.dir=...` (see
  [Getting started](#getting-started)).
- **Gradle cannot find AGP 9.5.3.** Update Android Studio to a version that supports it, or
  check that the Google Maven repository is reachable.
- **"Enter a valid host or IP address" for a LAN server.** Use its IPv4 address; single-word
  host names and IPv6 are not accepted (see [Configuration](#configuration)).
- **A LAN or localhost server will not connect on Android 17.** Check that the local network
  permission was granted in **Settings > Apps > XRadioStream > Permissions**.
- **No lock screen controls.** Grant the notification permission (Android 13+).
- **HTTP stream fails.** Confirm the server URL in a desktop browser or VLC first, then check the
  cleartext settings described under [Configuration](#configuration).

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow, code
style and pull request checklist.

## License

XRadioStream is released under the [MIT License](LICENSE). Copyright (c) 2026 Shane W Watson.
